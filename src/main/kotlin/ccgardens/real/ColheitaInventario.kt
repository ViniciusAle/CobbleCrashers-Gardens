package ccgardens.real

import ccclient.registry.GardensRegistry
import ccgardens.venda.ChaveColheita
import ccgardens.venda.ItemVenda
import ccgardens.venda.PortaColheita
import net.minecraft.core.component.DataComponents
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import java.util.UUID

/** As colheitas (`<crop>_harvest` com custom_data crop/estrelas, sem mutacoes por enquanto) no inventario. Roda na thread do servidor. */
class ColheitaInventario(private val servidor: () -> MinecraftServer?, private val lore: (Int, String) -> List<net.minecraft.network.chat.Component>) : PortaColheita {
    private fun jogador(j: UUID) = servidor()?.playerList?.getPlayer(j)

    /** crop, estrelas e mutacoes (ids em ordem) da pilha, ou null se nao e uma colheita nossa. */
    fun chave(s: ItemStack): ChaveColheita? {
        if (s.isEmpty) return null
        val crop = GardensRegistry.HARVESTS.entries.firstOrNull { s.`is`(it.value.get()) }?.key ?: return null
        val tag = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        if (tag.getString("crop") != crop) return null
        val e = tag.getInt("estrelas")
        if (e !in 1..3) return null
        val mut = tag.getList("mutacoes", 8).map { it.asString }.filter { it.matches(Regex("[a-z0-9_]{1,32}")) }.sorted().joinToString(",")
        return ChaveColheita(crop, e, mut)
    }

    fun inventario(j: UUID): Map<ChaveColheita, Long> {
        val p = jogador(j) ?: return emptyMap()
        val mapa = LinkedHashMap<ChaveColheita, Long>()
        for (s in p.inventory.items) chave(s)?.let { mapa.merge(it, s.count.toLong(), Long::plus) }
        return mapa
    }

    override fun contar(jogador: UUID, chave: ChaveColheita) = inventario(jogador)[chave] ?: 0L

    override fun remover(jogador: UUID, linhas: List<ItemVenda>): Boolean {
        val p = jogador(jogador) ?: return false
        val tem = inventario(jogador)
        if (linhas.any { (tem[it.chave()] ?: 0L) < it.qtd }) return false   // tudo ou nada
        for (l in linhas) {
            var falta = l.qtd
            for (s in p.inventory.items) {
                if (falta == 0) break
                if (chave(s) == l.chave()) { val t = minOf(falta, s.count); s.shrink(t); falta -= t }
            }
        }
        p.inventory.setChanged(); p.containerMenu.broadcastChanges()
        return true
    }

    override fun devolver(jogador: UUID, linhas: List<ItemVenda>): Boolean {
        val p = jogador(jogador) ?: return false
        for (l in linhas) {
            val item = GardensRegistry.HARVESTS[l.crop]?.get() ?: continue
            var falta = l.qtd
            while (falta > 0) {
                val s = ItemStack(item, minOf(falta, item.getDefaultMaxStackSize()))
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(net.minecraft.nbt.CompoundTag().apply {
                    putString("crop", l.crop); putInt("estrelas", l.estrelas)
                    put("mutacoes", net.minecraft.nbt.ListTag().also { t -> l.mut.split(",").filter { it.isNotEmpty() }.forEach { t.add(net.minecraft.nbt.StringTag.valueOf(it)) } })
                }))
                s.set(DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.literal(ccgardens.config.Exemplos.nomeDe(l.crop)))
                s.set(DataComponents.LORE, net.minecraft.world.item.component.ItemLore(lore(l.estrelas, l.mut)))
                falta -= s.count
                if (!p.inventory.add(s)) p.drop(s, false)
            }
        }
        return true
    }
}
