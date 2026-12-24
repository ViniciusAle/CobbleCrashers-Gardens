# Tabela de preços (valores de partida)

Proposta para o dono ajustar: tempos, preços e água de cada planta ficam em `config/jardinagem/crops/<planta>.json` (`growth_time_seconds`, `preco_base`, `xp_colheita`). Nada aqui é definitivo.

Preço de venda por colheita = `preco_base x estrelas x mutações`, arredondado para baixo, com teto de `max_price_multiplier` (50) em `geral.json`. Estrelas: 1 = x1, 2 = x1,5, 3 = x2,5. Moeda: `moeda_venda` (coins).

| Planta | Crescimento | Preço base | 1★ | 2★ | 3★ | XP |
|---|---|---|---|---|---|---|
| Trigo (`wheat`) | 10 min | 20 | 20 | 30 | 50 | 10 |
| Centeio (`rye`) | 15 min | 30 | 30 | 45 | 75 | 12 |
| Cenoura (`carrot`) | 20 min | 45 | 45 | 67 | 112 | 15 |
| Chirívia (`parsnip`) | 25 min | 60 | 60 | 90 | 150 | 18 |
| Rabanete (`radish`) | 30 min | 80 | 80 | 120 | 200 | 22 |
| Beterraba (`beetroot`) | 40 min | 110 | 110 | 165 | 275 | 28 |
| Batata (`potato`) | 50 min | 150 | 150 | 225 | 375 | 35 |
| Morango (`strawberry`) | 60 min | 220 | 220 | 330 | 550 | 45 |
| Mirtilo (`blueberry`) | 90 min | 340 | 340 | 510 | 850 | 60 |
| Oxicoco (`cranberry`) | 120 min | 500 | 500 | 750 | 1250 | 80 |

Todas usam o regador (água dura 30 min). Quanto mais tempo a planta leva, mais ela rende por minuto de espera, mas ocupa a vaga de plantas por mais tempo.

Venda: `/jardinagem` abre a tela (abas Perfil, Index, Feira, Vender e Tutorial). O servidor refaz o preço, confere os itens e paga pela API do ccecon com chave de idempotência. Se o preço caiu entre abrir a tela e vender, a venda é recusada e a tela mostra o preço novo. Vendas que caíram no meio (itens tirados, sem pagar) ficam em `ccgardens/vendas.jsonl` e são pagas na partida seguinte, sem pagar duas vezes.


## Rendimento por hora de espera (valores de partida)

Coins por hora de espera de UMA planta = `preco_base x estrelas / horas de crescimento`. Não conta o tempo de regar nem de replantar; o que limita o ganho de verdade é o limite de plantas do nível (`niveis.json`). Flores: base de 10 min, misturas de 15 min e arco-íris de 30 min; o preço do arco-íris compensa a raridade do cruzamento (2%).

| Planta | Crescimento | 1★ por hora | 3★ por hora |
|---|---|---|---|
| Trigo (`wheat`) | 10 min | 120 | 300 |
| Centeio (`rye`) | 15 min | 120 | 300 |
| Cenoura (`carrot`) | 20 min | 135 | 338 |
| Chirívia (`parsnip`) | 25 min | 144 | 360 |
| Rabanete (`radish`) | 30 min | 160 | 400 |
| Beterraba (`beetroot`) | 40 min | 165 | 412 |
| Batata (`potato`) | 50 min | 180 | 450 |
| Morango (`strawberry`) | 60 min | 220 | 550 |
| Mirtilo (`blueberry`) | 90 min | 227 | 567 |
| Oxicoco (`cranberry`) | 120 min | 250 | 625 |
| Ibisco vermelho (`red_flower`) | 10 min | 240 | 600 |
| Narciso amarelo (`yellow_flower`) | 10 min | 240 | 600 |
| Hortênsia azul (`blue_flower`) | 10 min | 240 | 600 |
| Pensamento laranja (`orange_flower`) | 15 min | 440 | 1100 |
| Antúrio verde (`green_flower`) | 15 min | 440 | 1100 |
| Íris roxa (`purple_flower`) | 15 min | 440 | 1100 |
| Dália arco-íris (`rainbow_flower`) | 30 min | 800 | 2000 |

O trigo rende 120 coins por hora de espera e o oxicoco 250, mas o trigo exige voltar a cada 10 minutos. Para o servidor premiar quem planta longo (e joga menos), mantenha o rendimento por hora crescendo com o tempo de crescimento. Ajuste em `crops/<planta>.json`.

## Cores das flores

Cada uma das 49 cores novas tem o mesmo tempo, preço, XP e pólen da flor original da espécie. Como se obtém cada uma: `docs/superpowers/specs/2026-12-24-cores-das-flores-design.md`.
