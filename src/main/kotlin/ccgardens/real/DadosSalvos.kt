package ccgardens.real

import ccgardens.nucleo.IndicePlantas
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
