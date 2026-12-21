package ccgardens.venda

import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.Resultado
import ccecon.api.TipoErro
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * Venda das colheitas por coins. Cada passo e gravado no [diario] ANTES de agir: se o servidor cair entre tirar os itens
 * e pagar, a venda fica em REMOVIDOS e o [recuperar] da partida paga com a MESMA chave de idempotencia (nao paga duas vezes).
 * [precos] devolve o preco unitario de hoje (null = crop desconhecido). Tudo que mexe em inventario roda no [executor]
 * (thread do servidor). Padrao copiado do ccshop, no pacote do Gardens.
 */
class ServicoVenda(
    private val eco: Economia,
    private val colheita: PortaColheita,
    private val precos: (ChaveColheita) -> Long?,
    private val moeda: String,
    private val relogio: () -> Long,
    private val diario: DiarioVenda,
    private val avisarAdmin: (String) -> Unit,
    private val executor: Executor,
    private val novoId: () -> String = { UUID.randomUUID().toString() },
) {
    companion object { const val MAX_LINHAS = 64; const val MAX_QTD = 2304; private val MUT = Regex("[a-z0-9_,]*") }

    private val ocupados = ConcurrentHashMap.newKeySet<UUID>()
    private val recentes = ConcurrentHashMap<UUID, ArrayDeque<Int>>()
    private val avisos = ConcurrentHashMap<UUID, MutableList<String>>()

    /** Avisos da recuperacao, para mostrar ao jogador no login (e esquecer). */
    fun retirarAvisos(j: UUID): List<String> = avisos.remove(j).orEmpty()

    private fun recusa(motivo: MotivoVenda, msg: String, precos: List<PrecoItem> = emptyList()) =
        CompletableFuture.completedFuture(ResultadoVenda(false, motivo, msg, precosNovos = precos))

    private fun jaVisto(j: UUID, id: Int): Boolean {
        val fila = recentes.computeIfAbsent(j) { ArrayDeque() }
        synchronized(fila) {
            if (id in fila) return true
            fila.addLast(id); if (fila.size > 256) fila.removeFirst()
            return false
        }
    }

    fun vender(p: PedidoVenda): CompletableFuture<ResultadoVenda> {
        if (p.itens.isEmpty() || p.itens.size > MAX_LINHAS) return recusa(MotivoVenda.PEDIDO_INVALIDO, "Pedido inválido.")
        if (p.itens.any { it.qtd < 1 || it.qtd > MAX_QTD || it.estrelas !in 1..3 || it.preco < 0 || it.mut.length > 200 || !MUT.matches(it.mut) }) return recusa(MotivoVenda.PEDIDO_INVALIDO, "Pedido inválido.")
        if (p.itens.map { it.chave() }.toSet().size != p.itens.size) return recusa(MotivoVenda.PEDIDO_INVALIDO, "Pedido inválido (linha repetida).")
        if (jaVisto(p.jogador, p.requestId)) return recusa(MotivoVenda.DUPLICADO, "Pedido repetido.")
        if (!ocupados.add(p.jogador)) return recusa(MotivoVenda.OCUPADO, "Aguarde a venda anterior terminar.")

        val f = CompletableFuture<ResultadoVenda>()
        f.whenComplete { _, _ -> ocupados.remove(p.jogador) }
        try {
            val atuais = p.itens.map { l -> precos(l.chave())?.let { PrecoItem(l.crop, l.estrelas, l.mut, it) } ?: return fim(f, ResultadoVenda(false, MotivoVenda.PEDIDO_INVALIDO, "Planta desconhecida: ${l.crop}.")) }
            val mudou = p.itens.indices.filter { atuais[it].preco < p.itens[it].preco }
            if (mudou.isNotEmpty()) return fim(f, ResultadoVenda(false, MotivoVenda.PRECO_MUDOU, "O preço mudou.", precosNovos = atuais))
            if (p.itens.any { colheita.contar(p.jogador, it.chave()) < it.qtd }) return fim(f, ResultadoVenda(false, MotivoVenda.SEM_ITEM, "Você não tem esses itens."))
            val linhas = p.itens.indices.map { p.itens[it].copy(preco = atuais[it].preco) }
            val total = try { linhas.fold(0L) { acc, l -> Math.addExact(acc, Math.multiplyExact(l.preco, l.qtd.toLong())) } } catch (_: ArithmeticException) {
                return fim(f, ResultadoVenda(false, MotivoVenda.PEDIDO_INVALIDO, "Valor total grande demais."))
            }
            executar(p, linhas, total, f)
        } catch (t: Throwable) { f.completeExceptionally(t) }
        return f
    }

    private fun fim(f: CompletableFuture<ResultadoVenda>, r: ResultadoVenda): CompletableFuture<ResultadoVenda> { f.complete(r); return f }

    private fun gravar(tx: TxVenda, estado: EstadoVenda, detalhe: String? = null): TxVenda {
        val novo = tx.copy(estado = estado, detalhe = detalhe ?: tx.detalhe, ts = relogio())
        diario.gravar(novo)
        return novo
    }

    private fun executar(p: PedidoVenda, linhas: List<ItemVenda>, total: Long, f: CompletableFuture<ResultadoVenda>) {
        var tx = TxVenda(novoId(), EstadoVenda.RESERVADA, relogio(), p.jogador.toString(), p.nome, moeda, total, linhas)
        diario.gravar(tx)                                           // RESERVADA, antes de qualquer coisa
        tx = gravar(tx, EstadoVenda.REMOVENDO)
        if (!colheita.remover(p.jogador, linhas)) {
            tx = gravar(tx, EstadoVenda.RECUSADA, "itens sumiram")
            f.complete(ResultadoVenda(false, MotivoVenda.SEM_ITEM, "Você não tem esses itens.")); return
        }
        tx = gravar(tx, EstadoVenda.REMOVIDOS)
        val deposito = try { eco.depositar(p.jogador, moeda, total, Contexto("ccgardens", "venda ${linhas.size} linha(s)", tx.chave(), Autor.MOD)) } catch (t: Throwable) {
            semResposta(tx, t, f); return
        }
        deposito.whenComplete { r, erro ->
            executor.execute {
                try {
                    if (erro != null) semResposta(tx, erro, f)
                    else if (incerto(r)) semResposta(tx, IllegalStateException((r as Resultado.Erro).detalhe), f)
                    else if (pago(r)) {
                        tx = gravar(tx, EstadoVenda.PAGA)
                        f.complete(ResultadoVenda(true, MotivoVenda.OK, "Venda feita por $total.", total))
                    } else {
                        val det = erro?.message ?: (r as? Resultado.Erro)?.detalhe ?: "erro"
                        tx = gravar(tx, EstadoVenda.DEVOLVENDO, det)
                        if (colheita.devolver(p.jogador, linhas)) {
                            tx = gravar(tx, EstadoVenda.DEVOLVIDA, det)
                            f.complete(ResultadoVenda(false, MotivoVenda.PAGAMENTO_RECUSADO, "Pagamento recusado ($det); seus itens foram devolvidos."))
                        } else {
                            tx = gravar(tx, EstadoVenda.PENDENTE_REVISAO, "pagamento recusado e o jogador saiu antes da devolucao")
                            avisarAdmin("ccgardens: venda ${tx.id} PENDENTE_REVISAO (${tx.nome} saiu antes de receber os itens de volta)")
                            f.complete(ResultadoVenda(false, MotivoVenda.PAGAMENTO_RECUSADO, "Pagamento recusado ($det); um admin vai devolver seus itens."))
                        }
                    }
                } catch (t: Throwable) { f.completeExceptionally(t) }
            }
        }
    }

    /** O Eco falhou sem dizer se pagou: a venda fica em REMOVIDOS e a recuperacao paga de novo com a MESMA chave. Os itens NAO voltam. */
    private fun semResposta(tx: TxVenda, e: Throwable, f: CompletableFuture<ResultadoVenda>) {
        avisarAdmin("ccgardens: venda ${tx.id} sem resposta do Eco (${e.message}); sera reconciliada na proxima partida")
        f.complete(ResultadoVenda(false, MotivoVenda.PAGAMENTO_RECUSADO, "Não deu para confirmar o pagamento agora. Um admin foi avisado; nada se perde."))
    }

    /** O Eco nao sabe dizer se aplicou (banco fora ou conexao caida no COMMIT): nunca devolver itens; repetir com a MESMA chave. */
    private fun incerto(r: Resultado) = r is Resultado.Erro && r.tipo == TipoErro.INDISPONIVEL

    /** Ok, ou chave repetida (o deposito ja tinha entrado antes). */
    private fun pago(r: Resultado) = r is Resultado.Ok || (r is Resultado.Erro && r.tipo == TipoErro.CHAVE_REPETIDA)

    /** Na partida: resolve vendas que nao chegaram ao fim. Devolve linhas de relatorio para o log. */
    fun recuperar(): List<String> {
        val rel = ArrayList<String>()
        for (t0 in diario.ultimos().filter { !it.estado.final }) {
            var tx = t0
            val j = UUID.fromString(tx.jogador)
            fun aviso(m: String) { avisos.computeIfAbsent(j) { java.util.Collections.synchronizedList(ArrayList()) }.add(m) }
            when (tx.estado) {
                EstadoVenda.RESERVADA -> { tx = gravar(tx, EstadoVenda.RECUSADA, "recuperada: nada foi removido"); rel += "venda ${tx.id}: RESERVADA -> RECUSADA" }
                EstadoVenda.REMOVIDOS -> {
                    val r = try { eco.depositar(j, tx.moeda, tx.total, Contexto("ccgardens", "recuperacao", tx.chave(), Autor.MOD)).get(10, TimeUnit.SECONDS) } catch (e: Exception) { Resultado.Erro(TipoErro.INDISPONIVEL, e.message ?: "erro") }
                    if (incerto(r)) { rel += "venda ${tx.id}: Eco indisponivel, continua REMOVIDOS"; continue }
                    if (pago(r)) { tx = gravar(tx, EstadoVenda.PAGA, "recuperada"); aviso("Sua venda foi concluída após uma queda: ${tx.total} ${tx.moeda}."); rel += "venda ${tx.id}: REMOVIDOS -> PAGA" }
                    else { tx = gravar(tx, EstadoVenda.PENDENTE_REVISAO, "pagamento recusado na recuperacao"); avisarAdmin("ccgardens: venda ${tx.id} PENDENTE_REVISAO (itens removidos e nao pagos de ${tx.nome})"); rel += "venda ${tx.id}: PENDENTE_REVISAO" }
                }
                EstadoVenda.REMOVENDO, EstadoVenda.DEVOLVENDO -> {
                    tx = gravar(tx, EstadoVenda.PENDENTE_REVISAO, "queda durante ${tx.estado}: nao da para saber se o item mudou de mao")
                    avisarAdmin("ccgardens: venda ${tx.id} PENDENTE_REVISAO (${tx.nome}, ${tx.total} ${tx.moeda}); confira o inventario e a economia")
                    rel += "venda ${tx.id}: ${t0.estado} -> PENDENTE_REVISAO"
                }
                else -> {}
            }
        }
        return rel
    }
}
