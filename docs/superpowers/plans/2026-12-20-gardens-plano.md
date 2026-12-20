# CC Gardens: plano de implementação

> **Para quem executa:** use `superpowers:subagent-driven-development` ou `superpowers:executing-plans`, uma parte por vez. Cada parte tem a sua branch, termina em algo testável e **não começa antes de o dono aprovar a anterior**. Passos com `- [ ]` para acompanhar.

**Objetivo:** entregar o mod de jardinagem e mutações da rede, em 11 partes pequenas (0 a 10), cada uma jogável ou verificável sozinha.

**Arquitetura:** `ccclient` (antigo `ccmenu`, nos dois lados) registra blocos, itens, renderers, telas e pacotes, sem regra de jogo; `ccgardens` (só servidor) tem as regras, os dados e as configs e fala com o cliente por `GardensGateway`. Dinheiro só pela API do `ccecon`.

**Stack:** Minecraft 1.21.1, NeoForge 21.1.259, Kotlin 2.3, Java 21, ModDevGradle, KotlinForForge 5.11, JUnit 5, Cobblemon 1.8.4 (opcional).

**Spec:** `docs/superpowers/specs/2026-12-20-gardens-design.md` (ler antes de qualquer parte; os números e nomes saem dela).

## Restrições globais

- Lógica de regra em Kotlin **puro**, sem classes do Minecraft, para testar com JUnit (`GardensFake`, relógio falso, `EconomiaFalsa` do `ccecon`). Classes do Minecraft só em camadas finas.
- Tempo por timestamp ("tempo de jardim"), nunca por contagem de ticks.
- Cliente não é confiável: tudo é revalidado no servidor. Preço mudou, responde `PRECO_MUDOU` e não cobra.
- Toda mudança de saldo pelo `ccecon.api`, valores `Long`, com chave de idempotência.
- Sem `data/` no jar do ccclient (`checkClientJar` falha o build).
- Canal de rede com a versão do mod; cliente e servidor na mesma versão.
- CRLF nos arquivos; commits terminam com `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`; nada de `libs/`, `run-server/`, `logs/`, `build/`, jars, `eula.txt`.
- Uma branch por parte; nenhum merge na `main` e nenhum push sem o dono aprovar.
- O Gradle não roda pelas ferramentas Bash/PowerShell do agente: usar o terminal do app (`mcp__terminal__run_in_terminal`).
- Todo jar novo passa nos testes e vai para `%APPDATA%\PrismLauncher\instances\Craftmoba\minecraft\mods`, tirando o jar antigo do mesmo mod.
- Português em tudo que o jogador ou o dono lê.

## Foco de revisão

1. Dinheiro ou item duplicado/perdido quando o servidor cai entre cobrar e entregar (Feira e venda).
2. Planta sumida, duplicada ou contada errado no limite do nível (explosão, WorldEdit, chunk que descarrega).
3. Relógio: servidor desligado por horas, relógio do sistema que volta, catch-up de semanas num chunk.
4. Jogador sem o ccclient na versão certa, ou ccclient sem o ccgardens (nada pode quebrar nem cobrar).
5. Config inválida ou recarregada no meio do jogo.

## Mapa de arquivos (resumo; cada parte detalha os seus)

| Local | Responsabilidade |
|---|---|
| `CC Client/` (ex-CC Menu) | blocos, itens, BlockEntity, renderers, partículas, telas, payloads, `GardensGateway`, assets |
| `CC Gardens/` (este repositório) | mod servidor `ccgardens`: `nucleo/` (regra pura), `real/` (Minecraft), `config/`, `comando/`, `persistencia/`; `tools/` (gerador) |
| `CC Shop/` | só na parte 0: dependência, imports e configs com `ccmenu:` |

---

## Parte 0: rename `ccmenu` para `ccclient`

**Status (2026-12-20):** executada pela sessão da parte 0 (e um fork dela). Confirmado em disco: branches `rename-ccclient` no CC Client e no CC Shop com o commit do rename (`dad8cbb` e `b75eb9d`), branch de backup `backup-docs-pixellab` com os 4 commits antigos, pasta renomeada para `CC Client`, remoto `ViniciusAle/ccclient`, `ccclient-0.6.0.jar` e `ccshop-0.2.0.jar` na instância Craftmoba (jars antigos retirados), `BUILD SUCCESSFUL` com `check` no ccclient. **Falta:** teste manual no cliente real (0.10), push e merge das duas branches (decisão do dono), atualizar menções nos docs do Dungeons.

**Entrega:** o mesmo mod de menus com outro nome e a loja funcionando igual. Nenhum recurso novo.
**Branch:** `rename-ccclient` (no repositório do CC Menu) e `rename-ccclient` no CC Shop.
**Antes:** o dono decidiu **descartar** os 4 commits sem push do CC Menu (guias de layout e prompts do Pixellab, só docs: `9eb13f6`, `268ed02`, `3540924`, `3661d89`). Isso é destrutivo: no começo da parte 0 o agente confirma de novo com o dono, anota os hashes e cria antes uma branch local de backup (`backup-docs-pixellab`), que o dono apaga quando quiser. Confirmar também que a sessão `ccshop-ccmenu` está parada.

- [ ] 0.1 `git fetch --all --prune` e `git status -sb` nos dois repositórios; confirmar com o dono e então descartar os 4 commits locais (`git reset --hard origin/main`, depois do backup acima); `graphify` do CC Menu em dia.
- [ ] 0.2 Teste que falha antes: no ccmenu, um teste que lê os ids dos payloads e exige o namespace `ccclient`.
- [ ] 0.3 Renomear pacotes `ccmenu.*` para `ccclient.*`; `mod_id`, `mod_group_id`, `archivesName`, `rootProject.name`, artefato e nome da publicação; versão 0.6.0.
- [ ] 0.4 Ajustar os caminhos das tarefas `checkClientJar` e `checkServerSafe` do `build.gradle` (`ccclient/server/`, `ccclient/CcclientMod.class`, `ccclient/api/`).
- [ ] 0.5 Mover `assets/ccmenu/` para `assets/ccclient/`; chaves de tradução `ccmenu.*` para `ccclient.*` (`pt_br` e `en_us`); texto de interface que cita o nome.
- [ ] 0.6 Build e testes do ccclient; `publishToMavenLocal` (`ccclient:ccclient:0.6.0`).
- [ ] 0.7 CC Shop: `gradle.properties` (`ccclient_version=0.6.0`, faixa `[0.6,1)`), `neoforge.mods.toml`, imports, dependências do `build.gradle`; versão do ccshop sobe.
- [ ] 0.8 CC Shop: o `LeitorConfig` aceita o prefixo antigo `ccmenu:` em campos de recurso (`textura`), reescreve para `ccclient:` e registra um aviso; teste com um config antigo.
- [ ] 0.9 Atualizar `ccshop_exemplo/` (campos `textura`) e `CLAUDE.md` e `docs/` dos dois repositórios; `graphify update .`.
- [ ] 0.10 Teste manual (docs do ccshop): servidor de teste e cliente real: abrir a loja, comprar, vender, VIP e keys; nada mudou para o jogador.
- [ ] 0.11 Copiar os jars novos para `Craftmoba/mods`, **removendo** `ccmenu-*.jar` e `ccshop-*.jar` antigos.
- [ ] 0.12 Depois da aprovação do dono: renomear o repositório no GitHub (`ViniciusAle/ccclient`), `git remote set-url`, renomear a pasta local `CC Menu` para `CC Client` (Gradle e IDE fechados), atualizar menções nos `CLAUDE.md`, nos `docs/design/` do Dungeons e neste plano.

**Teste:** unitário (ids, leitor de config antigo), build, loja real no cliente. **Dono decide:** destino dos 4 commits; hora de renomear o repositório no GitHub.

---

## Parte 1: núcleo com 1 plantação

**Status (2026-12-20):** executada e testada no jogo pelo dono. Branches `parte-1-nucleo` (Gardens) e `gardens-bloco-base` (ccclient 0.7.0), sem push nem merge. Decisões: enxada numa mão e semente na outra; campo `precisa_agua` (falso no trigo até a parte 2); limite provisório de 5 plantas; item de colheita `ccclient:wheat_harvest`.

**Entrega:** plantar trigo com enxada em terra arada, ver crescer pelos 3 estágios por timestamp e colher o item. Sem rega, sem nível, sem dinheiro. Sobrevive a reinício do servidor e a chunk descarregado.
**Branch:** `parte-1-nucleo` no Gardens e `gardens-bloco-base` no ccclient.

**ccclient (arquivos novos):** `block/CropBlock.kt` (propriedades `age`, `agua`, `gigante`, `visual`; anti-automação), `block/CropBlockEntity.kt`, `item/SeedItem.kt`, `item/HarvestItem.kt`, `GardensGateway.kt`, `net/GardensPayloads.kt`, registros (`GardensRegistry.kt`). **Gardens:** `nucleo/Planta.kt`, `nucleo/Relogio.kt`, `nucleo/Avanco.kt`, `config/Crop.kt`, `real/GatewayGardens.kt`, `real/IndicePlantas.kt`.

- [x] 1.1 Gerador `tools/gerar_plantacoes.py`: saída por argumento (`--saida`), namespace `ccclient`, sem apagar a pasta inteira, `"render_type": "minecraft:cutout"` nos modelos, blockstate com `agua` e `visual` mínimos (só o trigo agora, os outros crops entram na parte 4). Teste: rodar o gerador e conferir os JSON válidos com um script.
- [x] 1.2 Teste que falha: `Avanco.avancar(planta, de, ate)` com relógio falso: sem água não cresce; 600 s de `growth_time` leva do estágio 0 ao 2; tempo negativo vira 0; catch-up limitado a 7 dias.
- [x] 1.3 Implementar `Planta`, `Relogio` (com acumulado de servidor desligado) e `Avanco`; testes verdes.
- [x] 1.4 Teste que falha: leitor do `crops/wheat.json` com erros acumulados (campo faltando, número negativo); implementar `config/Crop.kt`.
- [x] 1.5 ccclient: registrar o bloco `ccclient:wheat`, o item de semente e o de colheita, o BlockEntity; `GardensGateway` com defaults vazios. Build do ccclient (`checkClientJar`, `checkServerSafe`).
- [x] 1.6 Anti-automação no `CropBlock`: sem empurrar, sem água, sem drop; o bloco chama o Gateway no clique.
- [x] 1.7 Gardens: `GatewayGardens` valida enxada, terra arada, espaço acima (`precisa_espaco_acima`), dono; planta e colhe; `IndicePlantas` (SavedData) por dono.
- [x] 1.8 `scheduleTick` para a próxima transição; `onLoad` faz catch-up.
- [x] 1.9 Teste manual no servidor de teste (`runServer`): plantar, esperar, reiniciar o servidor no meio, colher; conferir `custom_data` do item.
- [x] 1.10 Teste no cliente real (Craftmoba): plantas aparecem, colisão e luz certas, sem drop ao quebrar.

**Dono vê:** o trigo crescendo e sendo colhido.

---

## Parte 2: rega e hidratação

**Entrega:** regador, hidratação de 0 a 5, ícone do regador sobre a planta, solo com tom conforme a água, ajuda dos 5 jogadores.
**Branch:** `parte-2-rega`.
**Arquivos:** `ccclient/item/WateringCanItem.kt`, `client/WaterIconRenderer.kt` (BlockEntityRenderer), `client/ClientSettings.kt` (distância do ícone); `nucleo/Hidratacao.kt`, `nucleo/Ajuda.kt`.

- [ ] 2.1 Testes que falham: 1800 s de água dão 5 níveis de 360 s; regar leva a 5; crescimento pausa em 0; ajuda: 5 jogadores diferentes, fora o dono, só contam com hidratação em 2 ou menos e nível mínimo, uma vez por jogador por planta; bônus uma vez por planta até a colheita.
- [ ] 2.2 Implementar em `nucleo/` e ligar ao `Avanco`.
- [ ] 2.3 Regador: capacidade, recarga em fonte, gasto por rega (Gateway).
- [ ] 2.4 `agua` no BlockState (ok, baixa, seca); `scheduleTick` na próxima queda de nível.
- [ ] 2.5 Renderer do ícone no cliente (a até 12 blocos), arte provisória; solo mais escuro com água.
- [ ] 2.6 Teste manual: rega, secar, regar pelo segundo jogador (duas contas ou dois clientes), 5 ajudantes.
- [ ] 2.7 Teste no cliente real: ícone visível e some quando regado; sem queda de FPS com 100 plantas.

**Dono decide:** arte do regador e do ícone (provisória até lá).

---

## Parte 3: nível, XP, limite e estrelas

**Entrega:** limite de plantas por nível, XP e buffs, estrelas na colheita; comando de perfil em texto.
**Branch:** `parte-3-niveis`.
**Arquivos:** `nucleo/Nivel.kt`, `nucleo/Estrelas.kt`, `persistencia/DadosJogador.kt`, `config/Niveis.kt`, `comando/ComandoJardinagem.kt` (esqueleto).

- [ ] 3.1 Testes que falham: tabela de XP e limites (nível 1 a 5 plantas, nível 2 a 10); subida com XP sobrando; estrelas com a chance somada (base, nível, mulch ausente), semente fixa para o sorteio.
- [ ] 3.2 Implementar e ligar à colheita (XP e estrelas no item).
- [ ] 3.3 `IndicePlantas` aplica o limite ao plantar; comando admin `recontar`.
- [ ] 3.4 `/jardinagem perfil` em texto (a tela vem na parte 4).
- [ ] 3.5 Teste manual: encher o limite, colher, subir de nível, ver as estrelas no item.

**Dono decide:** curva de XP e tabela de buffs (a padrão está na spec).

---

## Parte 4: os 10 crops, preços e venda, tela Perfil

**Entrega:** os 10 crops funcionando, aba Perfil e aba Vender no `/jardinagem`, venda por coins.
**Branch:** `parte-4-crops-venda` (Gardens) e `gardens-telas` (ccclient).
**Arquivos:** `ccclient/client/ui/GardensScreen.kt`, `PerfilTab.kt`, `VenderTab.kt`; `ccclient/net/GardensPayloads.kt` (abrir, resultado, vender); Gardens: `nucleo/Preco.kt`, `venda/ServicoVenda.kt`, `real/EconomiaCcecon.kt`, `venda/Diario.kt`.

- [ ] 4.1 Gerador produz os 10 crops (blockstates, modelos, itens de semente e colheita).
- [ ] 4.2 ccclient registra os 10 blocos e 20 itens (lista fixa).
- [ ] 4.3 Testes que falham: `Preco` = base × estrelas × Π mutações, com teto; arredondamento para baixo; `ServicoVenda` com `EconomiaFalsa`: venda concluída, saldo, chave repetida não paga duas vezes, queda entre retirar item e pagar vira pendência e é recuperada ao reiniciar.
- [ ] 4.4 Implementar venda, diário e `PRECO_MUDOU`.
- [ ] 4.5 Pacotes `ccclient:gardens_*`; `RequestGuard`; a tela Perfil e Vender no tema pedra e madeira.
- [ ] 4.6 `/jardinagem` abre a tela; tabela de preços do dono em `docs/tabela-de-precos.md`.
- [ ] 4.7 Testes manuais: vender, tentar vender com cliente adulterado (deve falhar), sem saldo, inventário diferente.
- [ ] 4.8 Conferir a tela em mais de uma escala de GUI e resolução.

**Dono decide:** preços, tempos e água dos 10 crops (eu proponho uma tabela de partida).

---

## Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches

**Entrega:** mutações por Chuva, Lua Cheia e Onda de Calor, Super Crop, Dourado, os 8 mulches, preço com mutações, partículas e holograma básico.
**Branch:** `parte-5-mutacoes`.
**Arquivos:** `nucleo/Mutacao.kt`, `nucleo/Eventos.kt`, `config/Mutacoes.kt`, `config/Eventos.kt`, `real/Clima.kt`, `real/Mulches.kt`, `persistencia/HistoricoEventos.kt`; ccclient: variantes `gigante` e `visual` no blockstate, `HologramRenderer`.

- [ ] 5.1 Gerador: modelos de estágio final por troca de textura (dourado e gigante).
- [ ] 5.2 Testes que falham: rolagem por intervalo, teto de rolagens no catch-up, eventos por janela (histórico), mutações cumulativas no preço, `max_price_multiplier`, bônus do mulch e da ajuda.
- [ ] 5.3 Implementar `Mutacao`, `Eventos` e o histórico.
- [ ] 5.4 Conferir os ids e o comportamento dos mulches no jar do Cobblemon 1.8.4 (clique direito, consumo, pá); implementar `Mulches` com dependência opcional.
- [ ] 5.5 Holograma ao olhar (pedido com limite de taxa, resposta do servidor).
- [ ] 5.6 Partículas das mutações e da colheita de 3 estrelas.
- [ ] 5.7 Testes manuais: chuva, lua cheia, onda de calor; colher com mutações; servidor desligado no meio; mulch growth acelera.

**Dono decide:** lista e chances dos eventos; arte dourada e partículas.

---

## Parte 6: mutações por proximidade e Estranha

**Entrega:** grupo (Robusta), intercalado (mutação Estranha, cor global) e coroas; modelo estranho.
**Branch:** `parte-6-proximidade`.
**Arquivos:** `nucleo/Vizinhanca.kt`, `config/Proximidade.kt`; gerador do modelo estranho (uma cor global).

- [ ] 6.1 Testes que falham: grade 3x3 com plantas maduras e regadas, padrões 2, 4 e 6 vizinhos compatíveis, nível mínimo das coroas, sem varredura fora do tick agendado.
- [ ] 6.2 Implementar e ligar à mutação Estranha (`visual=estranho`).
- [ ] 6.3 Gerador: textura estranha com uma cor global (parâmetro, ou arte do dono).
- [ ] 6.4 Teste manual: arranjos reais no servidor e conferência do visual estranho de todos os crops no cliente.

---

## Parte 7: Index e recompensas de marco

**Entrega:** aba Index com porcentagem e resgate de marcos 25, 50, 75, 100%.
**Branch:** `parte-7-index`.
**Arquivos:** `nucleo/Index.kt`, `config/IndexConfig.kt`, `persistencia/DadosJogador.kt` (descobertas, marcos resgatados); `IndexTab.kt`.

- [ ] 7.1 Testes que falham: cálculo da porcentagem (crops e mutações descobertas), resgate **uma vez** por marco, resgate idempotente se o servidor cai durante o pagamento.
- [ ] 7.2 Implementar; recompensas de coins pelo Eco, itens e comandos.
- [ ] 7.3 Tela Index (cards, detalhe por crop) no tema da rede.
- [ ] 7.4 Teste manual: descobrir mutações, subir a %, resgatar.

**Dono decide:** lista de recompensas por marco.

---

## Parte 8: Feira

**Entrega:** aba Feira com estoque global, cota por jogador, renovação sincronizada.
**Branch:** `parte-8-feira`.
**Arquivos:** `feira/Sorteio.kt`, `feira/EstoqueFeira.kt`, `feira/ServicoFeira.kt`, `config/Feira.kt`, `persistencia/EstadoFeira.kt`; `FeiraTab.kt`.

- [ ] 8.1 Testes que falham: sorteio determinístico por período (mesmo resultado após reinício); pesos; estoque entre mínimo e máximo; renovação a cada intervalo no relógio; compra reserva estoque e cota; erro devolve a reserva; inventário cheio recusa antes de cobrar; duas compras do último item (só uma passa); chave de idempotência por pedido.
- [ ] 8.2 Implementar com `EconomiaFalsa`.
- [ ] 8.3 Tela Feira (estoque, cota, contagem regressiva, esgotado).
- [ ] 8.4 Teste manual com 2 jogadores disputando o último item e o servidor reiniciando no meio do período.

**Dono decide:** pool de sementes, pesos, estoques e cotas.

---

## Parte 9: flores e polinização

**Entrega:** flores com `!`, coleta de pólen, semente da própria flor ou híbrida, tabela de cruzamentos, Index de flores.
**Branch:** `parte-9-flores`.
**Antes:** o dono entrega a lista de flores, a tabela de cruzamentos e a arte.

- [ ] 9.1 Gerador e registro das flores no ccclient (blocos com propriedade `polen`).
- [ ] 9.2 Testes que falham: tabela `cruzamentos.json` (flor A e B, geração 1, geração 2, cor final), sorteio entre semente própria e híbrida, murchar depois de N usos.
- [ ] 9.3 Implementar polinização, renderer do `!`, XP e Index.
- [ ] 9.4 Teste manual: cruzar até a cor final.

---

## Parte 10: polimento

**Entrega:** balanceamento, comandos de configuração, desempenho e arte final.
**Branch:** `parte-10-polimento`.

- [ ] 10.1 `/jardinagem validar` e `/jardinagem recarregar`: erros acumulados, último config válido continua.
- [ ] 10.2 Teste de carga: 2.000 plantas, mede o custo do tick agendado e o catch-up de chunk velho.
- [ ] 10.3 Revisão de preços e tempos com o dono (planilha: coins por hora por crop, por nível).
- [ ] 10.4 Arte final no lugar da provisória; revisão do ícone da água e do holograma.
- [ ] 10.5 Documentação para o admin (`docs/admin.md`) e `docs/teste-manual.md`.
- [ ] 10.6 `superpowers:requesting-code-review` na branch.

## Como cada tipo de teste é feito

- **Automático, sem Minecraft:** `nucleo/`, `config/`, `feira/`, `venda/` (Kotlin puro, JUnit 5, relógio e economia falsos). Roda no `./gradlew test`, que o dono ou o agente executa pelo terminal do app.
- **Servidor de teste:** `runServer` (diretório `run-server/`, não versionado), com os jars do `ccecon`, `ccclient`, `ccgardens` e Cobblemon.
- **Cliente real:** a instância Craftmoba do Prism, com o jar novo (ver restrições globais).

## O que o dono precisa decidir ou fornecer, por parte

| Parte | Dono |
|---|---|
| 0 | confirmar o descarte dos 4 commits (decidido); quando renomear no GitHub |
| 1 | confirmar o espaço acima para trigo e centeio; tempo de crescimento do trigo |
| 2 | arte do regador e do ícone (pode ser provisória) |
| 3 | curva de XP, buffs por nível |
| 4 | preços e tempos dos 10 crops; manter, retirar ou trocar a categoria "Plantações" do ccshop |
| 5 | eventos e chances; arte dourada; partículas |
| 6 | a cor global do Estranho (ou arte) |
| 7 | recompensas dos 4 marcos |
| 8 | pool, pesos, estoques e cotas da Feira |
| 9 | flores, tabela de cruzamentos, arte |
| 10 | aprovar o balanceamento final |

### Parte 4: estado (2026-12-20)

- Feito e testado em build: `Preco` (teto 50x, arredonda para baixo), `ServicoVenda` + diario (recuperacao sem pagar duas vezes), 10 crops de exemplo com preco base, payloads `ccclient:gardens_*` com limites nos codecs, tela `/jardinagem` (abas Perfil e Vender), ccclient 0.9.0 e ccgardens 0.4.0, `docs/tabela-de-precos.md`.
- Falta jogar (4.7): vender, cliente adulterado, sem saldo, inventario diferente; e conferir a tela em mais de uma escala de GUI (4.8).
- Mutacoes ainda nao existem: colheita com mutacao nao entra na venda (parte 5).

### Parte 5: estado (2026-12-20)

- Feito e com build passando: mutacoes por tempo e evento (Chuva, Lua Cheia, Onda de Calor, com historico de janelas para catch-up), Gigantesco e Dourado (variantes no blockstate e modelos dourados gerados), preco com mutacoes e teto, venda por pilha de mutacao, os 8 mulches do Cobblemon (clique direito aplica, pa retira; `cobblemon:<variante>_mulch`, configuravel em `mulches.json`), particulas das mutacoes e das 3 estrelas. Configs novas: `eventos.json`, `mutacoes.json`, `mulches.json`.
- Holograma ao olhar (5.5) feito: o cliente pede ao servidor (no maximo 4 vezes por segundo), o servidor confere a distancia e devolve as linhas (dono, estagio, agua, tempo para amadurecer, mutacoes, mulch).  Comandos de admin para testar: `/jardinagem mutacoes chance` e `/jardinagem evento`. Aba Tutorial no /jardinagem.
- Falta: testes manuais da 5.7, conferir os ids dos mulches no jogo, arte dourada feita a mao se o gerado ficar feio. `surprise` imita peat, sandy ou coarse a cada checagem.

### Parte 6: estado (2026-12-20)

- Feito: mutacoes de proximidade na grade 3x3 (mesma altura, 8 vizinhos, so chunks carregados, no mesmo tick da planta): `group` (Robusta), `mixed` (Estranha, visual estranho) e `crown` (2, 4 ou 6 vizinhos e nivel minimo). So contam vizinhos maduros e regados. Config em `mutacoes.json` (`pattern`, `neighbors`, `min_level`). Visual Estranho: texturas e modelos gerados com uma cor global (`--cor-estranha`, padrao 9646C8).
- Falta: o teste manual 6.4 (arranjos reais), a cor global do Estranho (decisao do dono) e conferir o visual de todos os crops no cliente.

### Parte 7: estado (2026-12-20)

- Feito: Index por jogador (cada crop tem a coluna normal e uma por mutacao; descobre ao colher), porcentagem, XP de descoberta por mutacao nova, marcos 25/50/75/100% em `index.json` (coins pelo Eco com chave de idempotencia, itens e comandos), resgate uma vez por marco, aba Index na tela. Comandos de teste: `/jardinagem index descobrir|resetar <jogador>`.
- Falta: a lista final de recompensas por marco (decisao do dono) e o teste manual 7.4.

### Parte 8: estado (2026-12-20)

- Feito: Feira com estoque global por periodo (sorteio deterministico por periodo e semente do mundo, renova sozinha no relogio de jardim), cota por jogador, compra com reserva na thread do servidor, cobranca pelo Eco com chave unica por pedido (contador gravado), entrega das sementes, devolucao se a entrega falhar, diario de pedidos para recuperar queda no meio. Config `feira.json` (intervalo, vagas, pool com peso, preco, estoque min/max e cota). Aba Feira com contagem regressiva.
- Falta: o pool, os pesos, os precos, os estoques e as cotas finais (decisao do dono) e o teste manual 8.4 (2 jogadores disputando o ultimo item e reiniciar no meio do periodo).

### Parte 9: estado (2026-12-20, EXEMPLO a validar com o dono)

- Feito com uma proposta minha (o dono ainda nao entregou lista, tabela nem arte): 7 flores que sao crops (vermelha, amarela, azul; laranja, verde, roxa; arco-iris), polen por mao vazia (intervalo e usos por flor), polinizacao com polen carregado, semente propria ou hibrida (chance 50%) na colheita com enxada, murchar depois de N coletas, XP por cruzar, Index e Feira (so as 3 base). Tabela em `cruzamentos.json`: tudo editavel. Arte procedural provisoria (`tools/gerar_flores.py`); o `!` e feito por particulas do servidor ate a arte do cliente.
- Falta: a lista, a tabela e a arte reais do dono; o teste manual 9.4 (cruzar ate o arco-iris).

### Parte 10: estado (2026-12-20)

- Feito: `/jardinagem validar`, `recarregar` (so aplica sem erros; a ultima config valida continua) e `desempenho` (custo da varredura); teste de carga da matematica (2.000 plantas) e do teto de 7 dias; tabela de coins por hora em `docs/tabela-de-precos.md`; `docs/admin.md` e `docs/teste-manual.md`.
- Falta (dono): revisar precos e tempos (10.3), a arte final no lugar da provisoria (10.4), medir a varredura com muitas plantas no servidor real (`/jardinagem desempenho`), revisao de codigo da branch (10.6) e decidir sobre merge e push das partes 2 a 10. `graphify update .` ainda nao foi rodado.

### Revisao de codigo (10.6, 2026-12-20)

- Corrigido: Feira e resgate do Index gravam o estado em disco ANTES de cobrar e depois de pagar (antes so no autosave: queda cobrava sem entregar ou repetia a chave); excecao/timeout do Eco deixa o pedido/venda pendente e a recuperacao reconcilia com a mesma chave (antes soltava a reserva e perdia o dinheiro); estorno que falha vai para REVISAO; Venda: deposito que lanca excecao e jogador que sai durante a devolucao nao perdem mais itens; colheita com inventario cheio cai aos pes em vez de sumir; cache da vitrine da Feira respeita a config recarregada; textos longos sao cortados no codec.
- Ainda aberto (lista para o dono): marco do Index resgatado com o jogador offline so registra no log (itens e comandos nao entregues); a entrega da Feira pode repetir se cair entre entregar e gravar (janela de milissegundos); eventos forcados e `SorteioEventos` so em memoria e sem reaplicar a config no reload; ids/nomes de config sem limite de tamanho nos leitores; `validar` cria arquivos de exemplo que faltam; ops nao quebram planta alheia; falta teste de ida e volta de NBT do `FeiraSalva`/`IndexSalvo`; a varredura aloca uma lista por segundo (medir com `/jardinagem desempenho`).
