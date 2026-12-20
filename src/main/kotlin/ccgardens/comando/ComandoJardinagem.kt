package ccgardens.comando

import ccgardens.real.GatewayGardens
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.DoubleArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.LongArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.network.chat.Component

/** `/jardinagem` (abre a tela de perfil e venda), `/jardinagem perfil` (todos) e, para admins (nivel 2), `recontar <jogador>`, `xp dar <jogador> <quantidade>` e `mutacoes chance <multiplicador> [minutos] | status | resetar`. */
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
                .then(Commands.literal("mutacoes").requires { it.hasPermission(2) }
                    .then(Commands.literal("chance")
                        .then(Commands.literal("status").executes { ctx ->
                            val g = gateway() ?: return@executes semJardim(ctx.source)
                            ctx.source.sendSuccess({ Component.literal(g.impulsoTexto()) }, false); 1
                        })
                        .then(Commands.literal("resetar").executes { ctx ->
                            val g = gateway() ?: return@executes semJardim(ctx.source)
                            g.impulso.limpar()
                            ctx.source.sendSuccess({ Component.literal("Chance das mutações de volta ao normal.") }, true); 1
                        })
                        .then(Commands.argument("multiplicador", DoubleArgumentType.doubleArg(0.1, 1000.0))
                            .executes { ctx -> definirImpulso(ctx.source, gateway(), DoubleArgumentType.getDouble(ctx, "multiplicador"), null) }
                            .then(Commands.argument("minutos", IntegerArgumentType.integer(1, 10080)).executes { ctx ->
                                definirImpulso(ctx.source, gateway(), DoubleArgumentType.getDouble(ctx, "multiplicador"), IntegerArgumentType.getInteger(ctx, "minutos"))
                            }))))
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

    private fun definirImpulso(src: CommandSourceStack, g: GatewayGardens?, mult: Double, minutos: Int?): Int {
        if (g == null) return semJardim(src)
        g.impulsoDefinir(mult, minutos)
        src.sendSuccess({ Component.literal(g.impulsoTexto()) }, true)
        return 1
    }

    private fun semJardim(src: CommandSourceStack): Int {
        src.sendFailure(Component.literal("O jardim ainda não iniciou."))
        return 0
    }
}
