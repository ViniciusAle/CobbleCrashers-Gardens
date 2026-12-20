package ccgardens.comando

import ccgardens.real.GatewayGardens
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.DoubleArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.LongArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.network.chat.Component

/** `/jardinagem` (abre a tela de perfil e venda), `/jardinagem perfil` (todos) e, para admins (nivel 2), `recontar <jogador>`, `xp dar <jogador> <quantidade>` , `mutacoes chance <multiplicador> [minutos] | status | resetar` , `evento forcar <id> [minutos] | parar <id|todos> | status` e `index descobrir|resetar <jogador>` (para testar), `validar` (confere os JSON sem aplicar), `recarregar` (aplica se nao houver erro) e `desempenho` (custo da varredura). */
class ComandoJardinagem(
    private val gateway: () -> GatewayGardens?,
    private val abrir: (net.minecraft.server.level.ServerPlayer) -> Boolean = { false },
    private val validar: () -> List<String> = { emptyList() },
    private val recarregar: () -> List<String> = { emptyList() },
) {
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
                .then(Commands.literal("validar").requires { it.hasPermission(2) }.executes { ctx -> relatorio(ctx.source, validar(), "Config válida: nenhum erro.") })
                .then(Commands.literal("recarregar").requires { it.hasPermission(2) }.executes { ctx ->
                    val erros = recarregar()
                    relatorio(ctx.source, erros, "Config recarregada.", "Nada foi aplicado; a config anterior continua valendo.")
                })
                .then(Commands.literal("desempenho").requires { it.hasPermission(2) }.executes { ctx ->
                    val g = gateway() ?: return@executes semJardim(ctx.source)
                    ctx.source.sendSuccess({ Component.literal(g.desempenhoTexto()) }, false); 1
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
                .then(Commands.literal("evento").requires { it.hasPermission(2) }
                    .then(Commands.literal("status").executes { ctx ->
                        val g = gateway() ?: return@executes semJardim(ctx.source)
                        ctx.source.sendSuccess({ Component.literal(g.eventosTexto()) }, false); 1
                    })
                    .then(Commands.literal("parar").then(Commands.argument("evento", StringArgumentType.word())
                        .suggests { ctx, b -> net.minecraft.commands.SharedSuggestionProvider.suggest(listOf("todos") + (gateway()?.idsEventos() ?: emptyList()), b) }
                        .executes { ctx ->
                            val g = gateway() ?: return@executes semJardim(ctx.source)
                            val id = StringArgumentType.getString(ctx, "evento")
                            if (id == "todos") g.forcados.pararTodos() else g.forcados.parar(id)
                            ctx.source.sendSuccess({ Component.literal("Evento forçado parado: $id.") }, true); 1
                        }))
                    .then(Commands.literal("forcar").then(Commands.argument("evento", StringArgumentType.word())
                        .suggests { ctx, b -> net.minecraft.commands.SharedSuggestionProvider.suggest(gateway()?.idsEventos() ?: emptyList(), b) }
                        .executes { ctx -> forcarEvento(ctx.source, gateway(), StringArgumentType.getString(ctx, "evento"), null) }
                        .then(Commands.argument("minutos", IntegerArgumentType.integer(1, 10080)).executes { ctx ->
                            forcarEvento(ctx.source, gateway(), StringArgumentType.getString(ctx, "evento"), IntegerArgumentType.getInteger(ctx, "minutos"))
                        }))))
                .then(Commands.literal("index").requires { it.hasPermission(2) }
                    .then(Commands.literal("descobrir").then(Commands.argument("jogador", EntityArgument.player()).executes { ctx ->
                        val g = gateway() ?: return@executes semJardim(ctx.source)
                        val p = EntityArgument.getPlayer(ctx, "jogador")
                        g.indexDescobrirTudo(p.uuid)
                        ctx.source.sendSuccess({ Component.literal("Index de ${p.gameProfile.name} preenchido (teste).") }, true); 1
                    }))
                    .then(Commands.literal("resetar").then(Commands.argument("jogador", EntityArgument.player()).executes { ctx ->
                        val g = gateway() ?: return@executes semJardim(ctx.source)
                        val p = EntityArgument.getPlayer(ctx, "jogador")
                        g.indexResetar(p.uuid)
                        ctx.source.sendSuccess({ Component.literal("Index de ${p.gameProfile.name} zerado (descobertas e marcos).") }, true); 1
                    })))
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

    private fun relatorio(src: CommandSourceStack, erros: List<String>, ok: String, extra: String? = null): Int {
        if (erros.isEmpty()) { src.sendSuccess({ Component.literal("§a$ok") }, true); return 1 }
        src.sendFailure(Component.literal("${erros.size} erro(s) na config:"))
        erros.take(20).forEach { src.sendFailure(Component.literal("§c- $it")) }
        if (erros.size > 20) src.sendFailure(Component.literal("... e mais ${erros.size - 20} (veja o log do servidor)"))
        if (extra != null) src.sendFailure(Component.literal(extra))
        return 0
    }

    private fun forcarEvento(src: CommandSourceStack, g: GatewayGardens?, id: String, minutos: Int?): Int {
        if (g == null) return semJardim(src)
        if (id !in g.idsEventos()) { src.sendFailure(Component.literal("Evento desconhecido: $id. Existem: ${g.idsEventos().joinToString()}.")); return 0 }
        g.forcarEvento(id, minutos)
        src.sendSuccess({ Component.literal("Evento $id ligado" + (minutos?.let { " por $it min" } ?: " até parar") + ". Chuva ainda só vale para planta com céu aberto.") }, true)
        return 1
    }

    private fun semJardim(src: CommandSourceStack): Int {
        src.sendFailure(Component.literal("O jardim ainda não iniciou."))
        return 0
    }
}
