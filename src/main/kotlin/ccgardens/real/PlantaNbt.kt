package ccgardens.real

import ccgardens.nucleo.Planta
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtUtils

/** Os dados da planta no NBT do BlockEntity. Vazio ou incompleto (bloco posto por comando) vira null. */
object PlantaNbt {
    fun escrever(p: Planta): CompoundTag = CompoundTag().apply {
        putString("crop", p.crop)
        put("dono", NbtUtils.createUUID(p.dono))
        putLong("plantadoEm", p.plantadoEm)
        putLong("ultimaAtualizacao", p.ultimaAtualizacao)
        putLong("crescimentoMs", p.crescimentoMs)
        putLong("aguaAte", p.aguaAte)
        putBoolean("bonusAjuda", p.bonusAjuda)
        put("ajudantes", ListTag().also { l -> p.ajudantes.forEach { l.add(NbtUtils.createUUID(it)) } })
        put("mutacoes", ListTag().also { l -> p.mutacoes.sorted().forEach { l.add(net.minecraft.nbt.StringTag.valueOf(it)) } })
        putLong("ultimaRolagem", p.ultimaRolagem)
        p.mulch?.let { putString("mulch", it) }
        putLong("polenUltimo", p.polenUltimo); putInt("polenUsos", p.polenUsos)
        p.polinizadaPor?.let { putString("polinizadaPor", it) }
    }

    fun ler(t: CompoundTag): Planta? {
        if (!t.contains("crop") || !t.contains("dono") || !t.contains("ultimaAtualizacao")) return null
        val dono = runCatching { NbtUtils.loadUUID(t.get("dono")!!) }.getOrNull() ?: return null
        return Planta(t.getString("crop"), dono, t.getLong("plantadoEm"), t.getLong("ultimaAtualizacao"), t.getLong("crescimentoMs"), t.getLong("aguaAte"),
            t.getList("ajudantes", 11).mapNotNull { runCatching { NbtUtils.loadUUID(it) }.getOrNull() }.toSet(), t.getBoolean("bonusAjuda"),
            t.getList("mutacoes", 8).map { it.asString }.toSet(), t.getLong("ultimaRolagem"), if (t.contains("mulch")) t.getString("mulch") else null,
            t.getLong("polenUltimo"), t.getInt("polenUsos"), if (t.contains("polinizadaPor")) t.getString("polinizadaPor") else null)
    }
}
