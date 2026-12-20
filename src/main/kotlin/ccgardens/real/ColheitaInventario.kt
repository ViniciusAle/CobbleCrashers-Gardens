package ccgardens.real

import ccclient.registry.GardensRegistry
import ccgardens.venda.ItemVenda
import ccgardens.venda.PortaColheita
import net.minecraft.core.component.DataComponents
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import java.util.UUID

/** As colheitas (`<crop>_harvest` com custom_data crop/estrelas, sem mutacoes por enquanto) no inventario. Roda na thread do servidor. */
class ColheitaInventario(private val servidor: () -> MinecraftServer?) : PortaColheita {
    private fun jogador(j: UUID) = servidor()?.playerList?.getPlayer(j)

    /** crop e estrelas da pilha, ou null se nao e uma colheita comum (com mutacao fica de fora: preco proprio na parte 5). */
    fun chave(s: ItemStack): Pair<String, Int>? {
        if (s.isEmpty) return null
        val crop = GardensRegistry.HARVESTS.entries.firstOrNull { s.`is`(it.value.get()) }?.key ?: return null
        val tag = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
        if (tag.getString("crop") != crop) return null
        if (tag.getList("mutacoes", 8).isNotEmpty()) return null
        val e = tag.getInt("estrelas")
        return if (e in 1..3) crop to e else null
    }

    fun inventario(j: UUID): Map<Pair<String, Int>, Long> {
        val p = jogador(j) ?: return emptyMap()
        val mapa = LinkedHashMap<Pair<String, Int>, Long>()
        for (s in p.inventory.items) chave(s)?.let { mapa.merge(it, s.count.toLong(), Long::plus) }
        return mapa
    }

    override fun contar(jogador: UUID, crop: String, estrelas: Int) = inventario(jogador)[crop to estrelas] ?: 0L

    override fun remover(jogador: UUID, linhas: List<ItemVenda>): Boolean {
        val p = jogador(jogador) ?: return false
        val tem = inventario(jogador)
        if (linhas.any { (tem[it.crop to it.estrelas] ?: 0L) < it.qtd }) return false   // tudo ou nada
        for (l in linhas) {
            var falta = l.qtd
            for (s in p.inventory.items) {
                if (falta == 0) break
                if (chave(s) == (l.crop to l.estrelas)) { val t = minOf(falta, s.count); s.shrink(t); falta -= t }
            }
        }
        p.inventory.setChanged(); p.containerMenu.broadcastChanges()
        return true
    }

    override fun devolver(jogador: UUID, linhas: List<ItemVenda>) {
        val p = jogador(jogador) ?: return
        for (l in linhas) {
            val item = GardensRegistry.HARVESTS[l.crop]?.get() ?: continue
            var falta = l.qtd
            while (falta > 0) {
                val s = ItemStack(item, minOf(falta, item.getDefaultMaxStackSize()))
                s.set(DataComponents.CUSTOM_DATA, CustomData.of(net.minecraft.nbt.CompoundTag().apply {
                    putString("crop", l.crop); putInt("estrelas", l.estrelas); put("mutacoes", net.minecraft.nbt.ListTag())
                }))
                s.set(DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.literal(ccgardens.config.Exemplos.nomeDe(l.crop)))
                s.set(DataComponents.LORE, net.minecraft.world.item.component.ItemLore(listOf(net.minecraft.network.chat.Component.literal("Qualidade: " + "★".repeat(l.estrelas)))))
                falta -= s.count
                if (!p.inventory.add(s)) p.drop(s, false)
            }
        }
    }
}
