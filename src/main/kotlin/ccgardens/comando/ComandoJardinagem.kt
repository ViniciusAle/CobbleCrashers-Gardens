package ccgardens.comando

import ccgardens.real.GatewayGardens
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.LongArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.network.chat.Component

/** `/jardinagem` (abre a tela de perfil e venda), `/jardinagem perfil` (todos) e, para admins (nivel 2), `recontar <jogador>` e `xp dar <jogador> <quantidade>`. */
class ComandoJardinagem(private val gateway: () -> GatewayGardens?, private val abrir: (net.minecraft.server.level.ServerPlayer) -> Boolean = { false }) {
    fun registrar(d: CommandDispatcher<CommandSourceStack>) {
        d.register(
            Commands.literal("jardinagem")
                .executes { ctx ->
                    if (!abrir(ctx.source.playerOrException)) return@executes semJardim(ctx.source)
                    1
                }
                .then(Commands.literal("perfil").executes { ctx ->
                    val g = gateway() ?: return@executes semJardim(ctx.source)
                    g.perfilTexto(ctx.source.playerOrException.uuid).forEach { l -> ctx.source.sendSuccess({ Component.literal(l) }, false) }
                    1
                })
                .then(Commands.literal("recontar").requires { it.hasPermission(2) }
                    .then(Commands.argument("jogador", EntityArgument.player()).executes { ctx ->
                        val g = gateway() ?: return@executes semJardim(ctx.source)
                        val alvo = EntityArgument.getPlayer(ctx, "jogador")
                        val txt = g.recontar(ctx.source.server, alvo.uuid)
                        ctx.source.sendSuccess({ Component.literal(txt) }, true)
                        1
                    }))
                .then(Commands.literal("xp").requires { it.hasPermission(2) }
                    .then(Commands.literal("dar").then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("quantidade", LongArgumentType.longArg(1)).executes { ctx ->
                            val g = gateway() ?: return@executes semJardim(ctx.source)
                            val alvo = EntityArgument.getPlayer(ctx, "jogador")
                            val q = LongArgumentType.getLong(ctx, "quantidade")
                            g.darXp(alvo.uuid, q)
                            ctx.source.sendSuccess({ Component.literal("$q XP para ${alvo.gameProfile.name}.") }, true)
                            1
                        })))),
        )
    }

    private fun semJardim(src: CommandSourceStack): Int {
        src.sendFailure(Component.literal("O jardim ainda não iniciou."))
        return 0
    }
}
