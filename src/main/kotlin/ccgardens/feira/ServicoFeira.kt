package ccgardens.feira

import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.Resultado
import ccecon.api.TipoErro
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/** Entrega das sementes ao jogador (inventario do servidor). [cabe] confere antes de cobrar; [entregar] devolve false se nao deu (jogador offline ou sem espaco). */
interface PortaEntrega {
    fun cabe(jogador: UUID, crop: String, qtd: Int): Boolean
    fun entregar(jogador: UUID, crop: String, qtd: Int): Boolean
}

data class ResultadoCompra(val ok: Boolean, val mensagem: String)

/**
 * A Feira: estoque global por periodo, cota por jogador. Compra: confere tudo, reserva estoque e cota (na thread do servidor,
 * por isso duas compras do ultimo item nunca passam as duas), cobra pelo Eco com uma chave unica por pedido, entrega. Cada passo
 * fica no [estado] (pedidos), entao uma queda no meio se resolve em [recuperar]. Tudo que mexe em estado roda no [executor].
 */
class ServicoFeira(
    private val eco: Economia,
    private val moeda: String,
    private val config: () -> ConfigFeira,
    private val semente: () -> Long,
    private val relogio: () -> Long,
    private val estado: EstadoFeira,
    private val entrega: PortaEntrega,
    private val gravou: () -> Unit,
    private val avisarAdmin: (String) -> Unit,
    private val executor: Executor,
    /** Id desta instancia (`serverId` do CrashersCore): entra na chave porque a economia e unica na rede e o contador de pedidos e de cada instancia. */
    private val realm: () -> String = { "" },
    /** Estoque e cota da rede: a reserva atomica no banco impede dois realms de venderem o mesmo ultimo item. */
    private val rede: ccgardens.rede.RedeFeira = ccgardens.rede.RedeFeira.LOCAL,
) {
    private var ofertasDoPeriodo: Triple<Long, ConfigFeira, List<OfertaFeira>>? = null

    /** O periodo de agora e as ofertas dele (renova o estado se o periodo mudou). */
    fun vitrine(): Pair<Long, List<OfertaFeira>> {
        val cfg = config()
        val p = SorteioFeira.periodo(relogio(), cfg.intervaloMs)
        if (estado.sincronizar(p)) gravou()
        ofertasDoPeriodo?.takeIf { it.first == p && it.second == cfg }?.let { return p to it.third }
        return (p to SorteioFeira.ofertas(p, semente(), cfg)).also { ofertasDoPeriodo = Triple(p, cfg, it.second) }
    }

    /** Ms ate a proxima renovacao. */
    fun restanteMs(): Long { val i = maxOf(1L, config().intervaloMs); return i - Math.floorMod(relogio(), i) }

    fun disponivel(o: OfertaFeira) = maxOf(0, o.estoque - estado.vendido(o.crop))
    fun cotaRestante(j: UUID, o: OfertaFeira) = maxOf(0, o.cota - estado.comprado(j, o.crop))

    fun comprar(jogador: UUID, crop: String, qtd: Int): CompletableFuture<ResultadoCompra> {
        val f = CompletableFuture<ResultadoCompra>()
        fun nao(m: String): CompletableFuture<ResultadoCompra> { f.complete(ResultadoCompra(false, m)); return f }
        val (periodo, ofertas) = vitrine()
        val o = ofertas.firstOrNull { it.crop == crop } ?: return nao("Essa semente não está na Feira agora.")
        if (qtd < 1) return nao("Quantidade inválida.")
        if (disponivel(o) <= 0) return nao("Esgotado.")
        if (qtd > disponivel(o)) return nao("Só restam ${disponivel(o)} no estoque.")
        if (cotaRestante(jogador, o) <= 0) return nao("Você já comprou o limite desta semente neste período.")
        if (qtd > cotaRestante(jogador, o)) return nao("Seu limite restante é ${cotaRestante(jogador, o)}.")
        if (!entrega.cabe(jogador, crop, qtd)) return nao("Inventário cheio.")

        val chave = "ccgardens:feira:${realm()}:$periodo:$jogador:${estado.proximaSeq()}"
        val total = o.preco * qtd
        estado.reservar(jogador, crop, qtd)
        val pedido = PedidoFeira(chave, jogador, crop, qtd, total, periodo, EstadoPedido.RESERVADO)
        estado.pedidos[chave] = pedido
        gravou()

        fun soltarLocal(p: PedidoFeira) { if (p.periodo == estado.periodo) estado.devolver(p.jogador, p.crop, p.qtd); estado.pedidos.remove(p.chave); gravou() }
        fun soltar(p: PedidoFeira) { soltarLocal(p); rede.devolver(p.periodo, p.jogador, p.crop, p.qtd) }
        fun cobrar() {

        val cobranca = try { eco.retirar(jogador, moeda, total, Contexto("ccgardens", "feira $qtd x $crop", chave, Autor.MOD)) }
        catch (e: Throwable) { indeterminado(pedido, e, f); return }
        cobranca.whenComplete { r, erro ->
            executor.execute {
                if (erro != null) indeterminado(pedido, erro, f)
                else if (incerto(r)) indeterminado(pedido, IllegalStateException((r as Resultado.Erro).detalhe), f)
                else if (pago(r)) finalizar(pedido, f)
                else {
                    soltar(pedido)
                    val semFundos = r is Resultado.Erro && r.tipo == TipoErro.SEM_FUNDOS
                    f.complete(ResultadoCompra(false, if (semFundos) "Saldo insuficiente." else "Pagamento recusado (${(r as? Resultado.Erro)?.detalhe ?: "erro"})."))
                }
            }
        }
        }
        val reserva = rede.reservar(periodo, jogador, crop, qtd, o.estoque, o.cota)
        aoTerminar(reserva) { ok, erroRede ->
            if (erroRede == null && ok == true) cobrar()
            else {
                soltarLocal(pedido)
                if (erroRede == null) atualizar()
                f.complete(ResultadoCompra(false, if (erroRede != null) "A Feira está indisponível agora. Tente de novo." else "Esgotado: outro servidor vendeu antes de você."))
            }
        }
        return f
    }

    /** Se o futuro ja terminou (sem banco da rede), segue na hora; senao volta para a thread do servidor. */
    private fun <T> aoTerminar(f: CompletableFuture<T>, acao: (T?, Throwable?) -> Unit) {
        if (f.isDone) {
            val e = if (f.isCompletedExceptionally) runCatching { f.get() }.exceptionOrNull() else null
            acao(if (e == null) f.getNow(null) else null, e); return
        }
        f.whenComplete { v, e -> executor.execute { acao(v, e) } }
    }

    /** Traz do banco da rede o que os outros realms ja venderam neste periodo (chamar de tempos em tempos, na thread do servidor). */
    fun atualizar() {
        val p = vitrine().first
        rede.ler(p).whenComplete { d, e ->
            if (e == null && d != null) executor.execute {
                if (estado.periodo == p) {
                    estado.vendidos.clear(); estado.vendidos.putAll(d.vendidos)
                    estado.compras.clear(); d.compras.forEach { (j, m) -> estado.compras[j] = HashMap(m) }
                }
            }
        }
    }

    /** O Eco falhou sem dizer se cobrou: o pedido fica RESERVADO (estoque e cota presos) e a recuperacao reconcilia com a MESMA chave. Nunca solta. */
    private fun indeterminado(p: PedidoFeira, e: Throwable, f: CompletableFuture<ResultadoCompra>) {
        avisarAdmin("ccgardens: compra ${p.chave} sem resposta do Eco (${e.message}); sera reconciliada na proxima partida")
        f.complete(ResultadoCompra(false, "Não deu para confirmar o pagamento agora. Se foi cobrado, a compra é conferida pelo servidor; avise um admin."))
    }

    /** Ja cobrado: entrega. Se nao deu (o inventario mudou), devolve o dinheiro e a reserva. */
    private fun finalizar(p: PedidoFeira, f: CompletableFuture<ResultadoCompra>?) {
        val cobrado = p.copy(estado = EstadoPedido.COBRADO)
        estado.pedidos[p.chave] = cobrado; gravou()
        if (entrega.entregar(p.jogador, p.crop, p.qtd)) {
            estado.pedidos.remove(p.chave); gravou()
            f?.complete(ResultadoCompra(true, "Comprou ${p.qtd}x. Total: ${p.total}."))
            return
        }
        if (f == null) return   // recuperacao: continua pendente ate o jogador voltar
        eco.depositar(p.jogador, moeda, p.total, Contexto("ccgardens", "feira devolucao", p.chave + ":devolucao", Autor.MOD)).whenComplete { r, erro ->
            executor.execute {
                if (erro == null && pago(r)) {
                    if (p.periodo == estado.periodo) estado.devolver(p.jogador, p.crop, p.qtd)
                    estado.pedidos.remove(p.chave); gravou(); rede.devolver(p.periodo, p.jogador, p.crop, p.qtd)
                    f.complete(ResultadoCompra(false, "Não deu para entregar (inventário cheio?). O valor foi devolvido."))
                } else {
                    estado.pedidos[p.chave] = p.copy(estado = EstadoPedido.REVISAO); gravou()
                    avisarAdmin("ccgardens: compra ${p.chave} cobrada e NAO entregue, devolucao recusada; confira a economia (pedido em REVISAO)")
                    f.complete(ResultadoCompra(false, "Erro na entrega; um admin foi avisado."))
                }
            }
        }
    }

    /** Na partida: reserva sem cobranca confirmada tenta cobrar de novo com a MESMA chave (se ja tinha cobrado, o Eco responde CHAVE_REPETIDA); depois tenta entregar o que ja esta pago. */
    fun recuperar(): List<String> {
        val rel = ArrayList<String>()
        for (p in estado.pedidos.values.toList()) {
            if (p.estado == EstadoPedido.RESERVADO) {
                val r = try { eco.retirar(p.jogador, moeda, p.total, Contexto("ccgardens", "feira recuperacao", p.chave, Autor.MOD)).get(10, TimeUnit.SECONDS) } catch (e: Exception) {
                    rel += "feira ${p.chave}: sem resposta do Eco, continua RESERVADO"; continue
                }
                if (incerto(r)) { rel += "feira ${p.chave}: Eco indisponivel, continua RESERVADO"; continue }
                if (pago(r)) { finalizar(p, null); rel += "feira ${p.chave}: RESERVADO -> cobrado" }
                else { if (p.periodo == estado.periodo) estado.devolver(p.jogador, p.crop, p.qtd); estado.pedidos.remove(p.chave); gravou(); rede.devolver(p.periodo, p.jogador, p.crop, p.qtd); rel += "feira ${p.chave}: RESERVADO -> solto" }
            } else if (p.estado == EstadoPedido.COBRADO) { finalizar(p, null); rel += "feira ${p.chave}: COBRADO -> entrega" }
            else rel += "feira ${p.chave}: em REVISAO (admin)"
        }
        return rel
    }

    /** Quando o jogador entra: entrega o que ja estava pago e ficou pendente. */
    fun entregarPendentes(jogador: UUID) {
        for (p in estado.pedidos.values.toList()) if (p.jogador == jogador && p.estado == EstadoPedido.COBRADO && entrega.entregar(jogador, p.crop, p.qtd)) { estado.pedidos.remove(p.chave); gravou() }
    }

    /** O Eco nao sabe dizer se cobrou: o pedido continua RESERVADO e se reconcilia com a MESMA chave. */
    private fun incerto(r: Resultado) = r is Resultado.Erro && r.tipo == TipoErro.INDISPONIVEL

    private fun pago(r: Resultado) = r is Resultado.Ok || (r is Resultado.Erro && r.tipo == TipoErro.CHAVE_REPETIDA)
}
