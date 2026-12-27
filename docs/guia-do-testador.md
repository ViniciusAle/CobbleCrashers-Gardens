# CC Gardens: guia rápido para quem vai testar

Minecraft 1.21.1 com NeoForge 21.1.x. Dá para testar em **mundo único** (singleplayer) com cheats ligados, ou num servidor.

## Mods (todos na pasta `mods` do cliente; num servidor, os mesmos vão no servidor)

| Arquivo | Para quê |
|---|---|
| `ccgardens-0.17.0.jar` | as regras do jardim (só o servidor precisa, mas em mundo único vai junto) |
| `ccclient-0.19.0.jar` | blocos, itens, telas e HUD (cliente **e** servidor) |
| `cobblecrashers-economy-0.3.0.jar` | a economia (moeda `coins`); o ccgardens exige |
| `kotlinforforge-5.12.0-all.jar` | biblioteca Kotlin dos três mods acima |
| `Cobblemon-neoforge-1.8.4+1.21.1.jar` | só para os mulches (`cobblemon:<nome>_mulch`) e os ícones deles no tutorial |

Não precisa de: ccshop, dungeons, mega_showdown, essential, accessories, owo, worldedit. **As versões têm de ser exatamente estas** (ccclient e ccgardens precisam ser da mesma geração, senão o jogo recusa entrar).

Primeira vez: o mod cria a pasta `config/jardinagem/` com os JSON de exemplo. Se um dia o jogo reclamar da config, use `/jardinagem validar`.

## Preparar o mundo

1. Crie um mundo com **cheats ligados** (ou, no mundo aberto, "Abrir para LAN" com cheats). Os comandos de admin pedem permissão 2.
2. Pegue o básico:
```
/gamemode survival
/give @s minecraft:diamond_hoe
/give @s ccclient:watering_can
/give @s ccclient:wheat_seeds 64
```
3. Dinheiro para testar a Feira (troque `SeuNome`):
```
/eco dar SeuNome coins 5000
/saldo
```
4. Terra arada: use a enxada na terra (para plantar não precisa dela na mão). Água: um balde de água ou lago por perto.

## Plantar, regar, colher
1. Enxada em **uma mão**, semente na **outra**, clique com o botão direito no topo da terra arada.
2. Lata d'água: clique numa fonte de água para encher, depois clique na planta. A gota no ar some quando está regada.
3. Planta madura: botão direito com a **enxada**. Você recebe a colheita (1 a 3 estrelas) e XP.
4. `/jardinagem` abre a tela: **Perfil, Index, Feira, Vender, Tutorial**.

Ids úteis: sementes `ccclient:<planta>_seeds`, colheitas `ccclient:<planta>_harvest`, com `<planta>` = wheat, rye, carrot, parsnip, radish, beetroot, potato, strawberry, blueberry, cranberry, e as flores red_flower, yellow_flower, blue_flower, orange_flower, green_flower, purple_flower, rainbow_flower.

## Comandos (precisam de cheats / permissão 2)

| Comando | Para quê |
|---|---|
| `/jardinagem` | abre a tela |
| `/jardinagem perfil` | seu nível, XP e plantas |
| `/jardinagem xp dar <jogador> <n>` | dá XP (sobe de nível, aumenta o limite de plantas) |
| `/jardinagem mutacoes chance <mult> [minutos]` | multiplica a chance das mutações (ex.: `20` por `30` minutos) |
| `/jardinagem mutacoes chance status` / `resetar` | vê ou tira o multiplicador |
| `/jardinagem evento forcar <id> [minutos]` | liga um evento (rain, full_moon, heat_wave, wind, spring_wind, autumn_wind, summer_wind, winter_wind, star_shower) |
| `/jardinagem evento parar <id\|todos>` / `status` | desliga ou lista |
| `/jardinagem index descobrir <jogador>` / `resetar <jogador>` | preenche ou zera o Index |
| `/jardinagem recontar <jogador>` | refaz a contagem de plantas |
| `/jardinagem validar` | confere os JSON sem aplicar |
| `/jardinagem recarregar` | aplica os JSON se não houver erro |
| `/jardinagem desempenho` | custo da varredura (importante com muitas plantas) |
| `/eco dar <jogador> coins <valor>`, `/saldo` | dinheiro |

## O que testar (marque o que funcionou e anote o que não)

1. **Plantar e crescer:** semente na terra arada, regar, esperar. Dica: em `config/jardinagem/crops/wheat.json` ponha `"growth_time_seconds": 60` e use `/jardinagem recarregar`.
2. **Limite de plantas:** plante até recusar; `/jardinagem xp dar <você> 500` e veja o limite subir.
3. **Venda:** `/jardinagem` > Vender. O saldo sobe e o preço mostrado é o pago.
4. **Mutações:** `/jardinagem mutacoes chance 20` e colha várias; procure Dourado e Gigantesco (o gigante é maior que o normal). Os nomes aparecem na venda.
5. **Eventos:** `/jardinagem evento forcar rain`. O HUD (canto superior esquerdo) mostra o evento com a contagem; teste também wind, spring_wind, summer_wind... A chuva exige céu aberto.
6. **Mulches:** com um item `cobblemon:growth_mulch` (`/give @s cobblemon:growth_mulch 5`), clique na planta antes de amadurecer. A pá retira.
7. **Proximidade:** plantas juntas (grupo, intercaladas, em coroa) dão Robusta, Estranha (roxa) e Coroada.
8. **Index:** colha algo novo (aviso e XP); `/jardinagem index descobrir <você>` e resgate os marcos na aba Index; clicar duas vezes não paga duas vezes.
9. **Feira:** aba Feira (itens, estoque, "Renova em mm:ss"). Compre sementes; teste esgotar a cota; saia e reabra o mundo no meio do período (a vitrine volta igual). Com 2 jogadores, disputem o último item.
10. **Flores:** compre as flores base (vermelha, amarela, azul) na Feira. Quando maduras aparece um `!` amarelo. **Mão vazia** na flor coleta o pólen; mão vazia em outra espécie polariza; colha com a enxada e veja a semente (híbrida é rara: 8%, 2% na geração 2). Para testar rápido, baixe `hybrid_chance` no `cruzamentos.json` e use `/jardinagem recarregar`.
11. **Servidor desligado:** feche o mundo no meio do crescimento e volte: o tempo desligado não conta.
12. **Menus:** os ícones (mulch no Tutorial, plantas no Index, sementes na Feira) estão alinhados e sem texto sobreposto? Teste em janela pequena.

## Se algo quebrar
Mande: o que você fez, o texto exato do erro (ou print) e o arquivo `logs/latest.log` (em mundo único, `.minecraft/logs`; no Prism, a pasta `minecraft/logs` da instância). Mensagens de config começam com `config invalida`.
