package ccgardens.real

import ccclient.registry.GardensRegistry
import ccgardens.feira.PortaEntrega
import net.minecraft.server.MinecraftServer
import net.minecraft.world.item.ItemStack
import java.util.UUID

/** Entrega as sementes da Feira no inventario do jogador (so online; sem espaco nao entrega nada). */
class EntregaSementes(private val servidor: () -> MinecraftServer?) : PortaEntrega {
    private fun item(crop: String) = GardensRegistry.SEEDS[crop]?.get()

    override fun cabe(jogador: UUID, crop: String, qtd: Int): Boolean {
        val p = servidor()?.playerList?.getPlayer(jogador) ?: return false
        val it = item(crop) ?: return false
        val modelo = ItemStack(it)
        var livre = 0
        for (s in p.inventory.items) livre += if (s.isEmpty) modelo.maxStackSize else if (ItemStack.isSameItemSameComponents(s, modelo)) (s.maxStackSize - s.count).coerceAtLeast(0) else 0
        return livre >= qtd
    }

    override fun entregar(jogador: UUID, crop: String, qtd: Int): Boolean {
        if (!cabe(jogador, crop, qtd)) return false
        val p = servidor()?.playerList?.getPlayer(jogador) ?: return false
        val it = item(crop) ?: return false
        var resta = qtd
        while (resta > 0) { val n = minOf(resta, it.getDefaultMaxStackSize()); p.inventory.add(ItemStack(it, n)); resta -= n }
        return true
    }
}
