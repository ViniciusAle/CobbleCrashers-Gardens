package ccgardens.real

import ccgardens.nucleo.HistoricoEventos
import ccgardens.nucleo.IndicePlantas
import ccgardens.nucleo.IndicesJardim
import ccgardens.nucleo.PerfisJardim
import ccgardens.nucleo.PosicaoPlanta
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtUtils
import net.minecraft.nbt.Tag
import net.minecraft.world.level.saveddata.SavedData
import java.util.UUID

/** Indice de plantas por dono, guardado com o mundo (SavedData do Overworld). */
class IndiceSalvo(val indice: IndicePlantas = IndicePlantas()) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val lista = ListTag()
        for ((dono, p) in indice.entradas()) lista.add(CompoundTag().apply {
            put("dono", NbtUtils.createUUID(dono)); putString("dim", p.dimensao); putLong("pos", p.pos)
        })
        tag.put("plantas", lista)
        return tag
    }

    companion object {
        const val NOME = "ccgardens_plantas"
        val FABRICA = Factory({ IndiceSalvo() }, { tag, _ -> carregar(tag) }, null)

        fun carregar(tag: CompoundTag): IndiceSalvo {
            val entradas = tag.getList("plantas", Tag.TAG_COMPOUND.toInt()).map { it as CompoundTag }.mapNotNull { c ->
                val dono = runCatching { NbtUtils.loadUUID(c.get("dono")!!) }.getOrNull() ?: return@mapNotNull null
                dono to PosicaoPlanta(c.getString("dim"), c.getLong("pos"))
            }
            return IndiceSalvo(IndicePlantas.deEntradas(entradas))
        }
    }
}

/** O tempo com o servidor desligado e o ultimo instante em que ele foi visto vivo (ver `Relogio`). */
class RelogioSalvo(var desligado: Long = 0, var visto: Long = 0) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        tag.putLong("desligado", desligado); tag.putLong("visto", visto)
        return tag
    }

    companion object {
        const val NOME = "ccgardens_relogio"
        val FABRICA = Factory({ RelogioSalvo() }, { tag, _ -> RelogioSalvo(tag.getLong("desligado"), tag.getLong("visto")) }, null)
    }
}

/** O XP de cada jogador (SavedData do Overworld). */
class PerfisSalvo(val perfis: PerfisJardim = PerfisJardim()) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val lista = ListTag()
        for ((id, xp) in perfis.todos()) lista.add(CompoundTag().apply { put("id", NbtUtils.createUUID(id)); putLong("xp", xp) })
        tag.put("jogadores", lista)
        return tag
    }

    companion object {
        const val NOME = "ccgardens_perfis"
        val FABRICA = Factory({ PerfisSalvo() }, { tag, _ -> carregar(tag) }, null)

        fun carregar(tag: CompoundTag): PerfisSalvo {
            val mapa = HashMap<UUID, Long>()
            tag.getList("jogadores", Tag.TAG_COMPOUND.toInt()).map { it as CompoundTag }.forEach { c ->
                runCatching { NbtUtils.loadUUID(c.get("id")!!) }.getOrNull()?.let { mapa[it] = c.getLong("xp") }
            }
            return PerfisSalvo(PerfisJardim(mapa))
        }
    }
}

/** O historico de janelas dos eventos (SavedData do Overworld). Janelas abertas sao gravadas fechadas em [agora]; ao voltar, o monitor reabre o que ainda estiver ativo. */
class HistoricoSalvo(val historico: HistoricoEventos = HistoricoEventos(), var agora: () -> Long = { 0L }) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val lista = ListTag()
        val t = agora()
        val todas = HashMap<String, MutableList<Pair<Long, Long>>>()
        historico.todasJanelas().forEach { (id, l) -> todas[id] = l.toMutableList() }
        historico.abertasDesde().forEach { (id, ini) -> todas.getOrPut(id) { ArrayList() }.add(ini to maxOf(ini, t)) }
        for ((id, l) in todas) for ((a, b) in l) lista.add(CompoundTag().apply { putString("evento", id); putLong("de", a); putLong("ate", b) })
        tag.put("janelas", lista)
        return tag
    }

    companion object {
        const val NOME = "ccgardens_eventos"
        val FABRICA = Factory({ HistoricoSalvo() }, { tag, _ -> carregar(tag) }, null)

        fun carregar(tag: CompoundTag): HistoricoSalvo {
            val mapa = HashMap<String, MutableList<Pair<Long, Long>>>()
            tag.getList("janelas", Tag.TAG_COMPOUND.toInt()).map { it as CompoundTag }.forEach { c -> mapa.getOrPut(c.getString("evento")) { ArrayList() }.add(c.getLong("de") to c.getLong("ate")) }
            return HistoricoSalvo(HistoricoEventos(mapa))
        }
    }
}

/** O Index de cada jogador (descobertas e marcos resgatados), guardado com o mundo. */
class IndexSalvo(val estado: IndicesJardim = IndicesJardim()) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val lista = ListTag()
        for (j in estado.jogadores()) lista.add(CompoundTag().apply {
            put("id", NbtUtils.createUUID(j))
            put("d", ListTag().also { l -> estado.descobertas(j).sorted().forEach { l.add(net.minecraft.nbt.StringTag.valueOf(it)) } })
            putIntArray("r", estado.resgatados(j).sorted().toIntArray())
        })
        tag.put("jogadores", lista)
        return tag
    }

    companion object {
        const val NOME = "ccgardens_index"
        val FABRICA = Factory({ IndexSalvo() }, { tag, _ -> carregar(tag) }, null)

        fun carregar(tag: CompoundTag): IndexSalvo {
            val desc = HashMap<UUID, Set<String>>(); val resg = HashMap<UUID, Set<Int>>()
            tag.getList("jogadores", Tag.TAG_COMPOUND.toInt()).map { it as CompoundTag }.forEach { c ->
                val id = runCatching { NbtUtils.loadUUID(c.get("id")!!) }.getOrNull() ?: return@forEach
                desc[id] = c.getList("d", Tag.TAG_STRING.toInt()).map { it.asString }.toSet()
                resg[id] = c.getIntArray("r").toSet()
            }
            return IndexSalvo(IndicesJardim(desc, resg))
        }
    }
}

/** A Feira: periodo atual, o que ja vendeu, quanto cada jogador comprou, as compras em andamento e o contador de chaves. */
class FeiraSalva(val estado: ccgardens.feira.EstadoFeira = ccgardens.feira.EstadoFeira()) : SavedData() {
    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        tag.putLong("periodo", estado.periodo); tag.putLong("seq", estado.seq)
        tag.put("vendidos", ListTag().also { l -> estado.vendidos.forEach { (c, n) -> l.add(CompoundTag().apply { putString("c", c); putInt("n", n) }) } })
        tag.put("compras", ListTag().also { l -> estado.compras.forEach { (j, m) -> m.forEach { (c, n) -> l.add(CompoundTag().apply { put("j", NbtUtils.createUUID(j)); putString("c", c); putInt("n", n) }) } } })
        tag.put("pedidos", ListTag().also { l -> estado.pedidos.values.forEach { p -> l.add(CompoundTag().apply {
            putString("k", p.chave); put("j", NbtUtils.createUUID(p.jogador)); putString("c", p.crop); putInt("q", p.qtd); putLong("t", p.total); putLong("p", p.periodo); putString("e", p.estado.name)
        }) } })
        return tag
    }

    companion object {
        const val NOME = "ccgardens_feira"
        val FABRICA = Factory({ FeiraSalva() }, { tag, _ -> carregar(tag) }, null)

        fun carregar(tag: CompoundTag): FeiraSalva {
            val comp = Tag.TAG_COMPOUND.toInt()
            val vendidos = HashMap<String, Int>()
            tag.getList("vendidos", comp).map { it as CompoundTag }.forEach { vendidos[it.getString("c")] = it.getInt("n") }
            val compras = HashMap<UUID, MutableMap<String, Int>>()
            tag.getList("compras", comp).map { it as CompoundTag }.forEach { c ->
                runCatching { NbtUtils.loadUUID(c.get("j")!!) }.getOrNull()?.let { compras.getOrPut(it) { HashMap() }[c.getString("c")] = c.getInt("n") }
            }
            val pedidos = tag.getList("pedidos", comp).map { it as CompoundTag }.mapNotNull { p ->
                val j = runCatching { NbtUtils.loadUUID(p.get("j")!!) }.getOrNull() ?: return@mapNotNull null
                val e = runCatching { ccgardens.feira.EstadoPedido.valueOf(p.getString("e")) }.getOrNull() ?: return@mapNotNull null
                ccgardens.feira.PedidoFeira(p.getString("k"), j, p.getString("c"), p.getInt("q"), p.getLong("t"), p.getLong("p"), e)
            }
            return FeiraSalva(ccgardens.feira.EstadoFeira(if (tag.contains("periodo")) tag.getLong("periodo") else Long.MIN_VALUE, vendidos, compras, pedidos, tag.getLong("seq")))
        }
    }
}
