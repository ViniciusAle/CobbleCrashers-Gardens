package ccgardens.real

import ccclient.api.GardensGateway
import ccclient.block.CropBlock
import ccclient.block.CropBlockEntity
import ccclient.registry.GardensRegistry
import ccgardens.config.Crop
import ccgardens.nucleo.Avanco
import ccgardens.nucleo.Planta
import ccgardens.nucleo.PosicaoPlanta
import ccgardens.nucleo.Relogio
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.HoeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemLore
import net.minecraft.core.component.DataComponents
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.common.util.FakePlayer

/**
 * As regras do jardim na parte 1: plantar e colher trigo, e fazer a planta crescer por timestamp. O ccclient so
 * entrega os cliques; tudo e revalidado aqui. Roda sempre na thread do servidor.
 */
class GatewayGardens(
    private val crops: () -> Map<String, Crop>,
    private val relogio: Relogio,
    private val indice: IndiceSalvo,
) : GardensGateway {

    override fun plant(player: ServerPlayer, level: ServerLevel, clicked: BlockPos, face: Direction, hand: InteractionHand, crop: String): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val cfg = crops()[crop] ?: return negar(player, "Esta planta esta desativada na configuracao.")
        if (face != Direction.UP) return InteractionResult.PASS
        val outra = if (hand == InteractionHand.MAIN_HAND) InteractionHand.OFF_HAND else InteractionHand.MAIN_HAND
        if (player.getItemInHand(outra).item !is HoeItem) return negar(player, "Segure uma enxada na outra mao para plantar.")
        if (!level.getBlockState(clicked).`is`(Blocks.FARMLAND)) return negar(player, "So da para plantar em terra arada.")
        val onde = clicked.above()
        if (!level.getBlockState(onde).isAir) return negar(player, "O espaco da planta precisa estar livre.")
        if (cfg.precisaEspacoAcima && !level.getBlockState(onde.above()).isAir) return negar(player, "Esta planta e alta: deixe o bloco de cima livre.")
        if (!player.mayInteract(level, clicked) || !player.mayUseItemAt(onde, face, player.getItemInHand(hand))) return InteractionResult.FAIL
        podarIndice(level, player)
        if (!indice.indice.temVaga(player.uuid, LIMITE_INICIAL)) return negar(player, "Voce ja tem $LIMITE_INICIAL plantas ativas.")

        val bloco = GardensRegistry.CROP_BLOCKS[cfg.id]?.get() ?: return negar(player, "Planta desconhecida: ${cfg.id}.")
        level.setBlock(onde, bloco.defaultBlockState(), 3)
        val be = level.getBlockEntity(onde) as? CropBlockEntity ?: run { level.removeBlock(onde, false); return InteractionResult.FAIL }
        val agora = relogio.agora()
        val planta = Planta(cfg.id, player.uuid, plantadoEm = agora, ultimaAtualizacao = agora)
        be.dados = PlantaNbt.escrever(planta)
        indice.indice.adicionar(player.uuid, pos(level, onde)); indice.setDirty()
        if (!player.isCreative) player.getItemInHand(hand).shrink(1)
        agendar(level, onde, bloco, planta, cfg)
        return InteractionResult.SUCCESS
    }

    override fun harvest(player: ServerPlayer, level: ServerLevel, pos: BlockPos, state: BlockState, hand: InteractionHand): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        if (player.mainHandItem.item !is HoeItem && player.offhandItem.item !is HoeItem) return InteractionResult.PASS
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        val cfg = crops()[planta.crop] ?: return negar(player, "Esta planta esta desativada na configuracao.")
        if (planta.dono != player.uuid) return negar(player, "Esta planta e de outro jogador.")

        val agora = Avanco.avancar(planta, relogio.agora(), cfg.regras())
        if (agora != planta) be.dados = PlantaNbt.escrever(agora)
        if (Avanco.estagio(agora, cfg.regras()) < 2) return negar(player, "Ainda nao esta madura.")

        val colheita = GardensRegistry.HARVESTS[cfg.id]?.get() ?: return InteractionResult.FAIL
        val item = ItemStack(colheita)
        if (player.inventory.getSlotWithRemainingSpace(item) < 0 && player.inventory.freeSlot < 0) return negar(player, "Inventario cheio.")
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("crop", cfg.id); putInt("estrelas", 1); put("mutacoes", net.minecraft.nbt.ListTag())
        }))
        item.set(DataComponents.ITEM_NAME, Component.literal(nome(cfg.id)))
        item.set(DataComponents.LORE, ItemLore(listOf(Component.literal("Colheita - 1 estrela"))))
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3) // onRemove -> removed(): tira do indice
        player.inventory.add(item)
        return InteractionResult.SUCCESS
    }

    override fun tick(level: ServerLevel, pos: BlockPos, state: BlockState) {
        val bloco = state.block as? CropBlock ?: return
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return
        val planta = PlantaNbt.ler(be.dados) ?: return
        val cfg = crops()[planta.crop] ?: return
        val regras = cfg.regras()
        val nova = Avanco.avancar(planta, relogio.agora(), regras)
        if (nova != planta) be.dados = PlantaNbt.escrever(nova)
        // cura o indice se a planta chegou por fora (WorldEdit, comando) ou o indice se perdeu
        val p = pos(level, pos)
        if (indice.indice.donoDe(p) != nova.dono) { indice.indice.adicionar(nova.dono, p); indice.setDirty() }
        val estagio = Avanco.estagio(nova, regras)
        if (estagio != state.getValue(CropBlock.AGE)) level.setBlock(pos, state.setValue(CropBlock.AGE, estagio), 3)
        agendar(level, pos, bloco, nova, cfg)
    }

    override fun removed(level: ServerLevel, pos: BlockPos) {
        if (indice.indice.remover(pos(level, pos)) != null) indice.setDirty()
    }

    // --- apoio
    private fun pos(level: ServerLevel, p: BlockPos) = PosicaoPlanta(level.dimension().location().toString(), p.asLong())

    /** Tira do indice as plantas deste dono que estao em chunk carregado e ja nao existem (explosao, comando). */
    private fun podarIndice(level: ServerLevel, player: ServerPlayer) {
        for (p in indice.indice.posicoes(player.uuid)) {
            if (p.dimensao != level.dimension().location().toString()) continue
            val bp = BlockPos.of(p.pos)
            if (level.isLoaded(bp) && level.getBlockState(bp).block !is CropBlock) { indice.indice.remover(p); indice.setDirty() }
        }
    }

    private fun agendar(level: ServerLevel, pos: BlockPos, bloco: CropBlock, planta: Planta, cfg: Crop) {
        val faltaMs = Avanco.proximaTransicaoMs(planta, cfg.regras()) ?: return
        val ticks = (faltaMs / 50 + 2).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
        level.scheduleTick(pos, bloco, ticks)
    }

    private fun negar(player: ServerPlayer, msg: String): InteractionResult {
        player.displayClientMessage(Component.literal(msg), true)
        return InteractionResult.CONSUME
    }

    private fun nome(id: String) = when (id) { "wheat" -> "Trigo"; else -> id }

    companion object {
        /** Limite de plantas ativas ate a parte 3 (niveis) trazer a tabela por nivel: o nivel 1 do GDD. */
        const val LIMITE_INICIAL = 5
    }
}
