# Graph Report - parte-1-nucleo-e16660  (2026-12-20)

## Corpus Check
- 138 files · ~103,870 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 3, .properties 2, .jar 1)

## Summary
- 1117 nodes · 2888 edges · 51 communities (33 shown, 18 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 144 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `9f18c51a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- GatewayGardens
- Planta
- assertequals
- ServicoFeiraTest
- HistoricoEventos
- IndicePlantas
- IndicesJardim
- EfeitoMulch
- VendaTest
- CC Gardens: plano de implementação
- CC Gardens: design
- gerar_flores.py
- CcgardensMod.kt
- ItemVenda
- TelaJardim
- .nivel
- Niveis
- gerar_plantacoes.py
- leaf
- CropsCarregados
- Crop
- .atende
- AjudaTest
- HologramaTest
- main
- .carregar
- .ler
- Relogio
- EventosForcados
- ImpulsoChance
- .ler
- SorteioEventos
- Venda.kt
- TelaJardim.kt
- ccgardens: roteiro de teste manual
- EntregaSementes
- EstadoVenda
- Test
- uv
- ccgardens — regras do projeto
- Atlas
- limitar
- ccgardens: guia do admin
- variantes_douradas
- Cobble Gardens - plantações
- paint_grain
- Tabela de preços (valores de partida)
- make_giant

## God Nodes (most connected - your core abstractions)
1. `GatewayGardens` - 69 edges
2. `Planta` - 38 edges
3. `CcgardensMod` - 32 edges
4. `HistoricoEventos` - 30 edges
5. `TelaJardim` - 24 edges
6. `DefMutacao` - 23 edges
7. `VendaTest` - 23 edges
8. `main()` - 21 edges
9. `IndicesJardim` - 20 edges
10. `IndicePlantas` - 20 edges

## Surprising Connections (you probably didn't know these)
- `Parte 3: nível, XP, limite e estrelas` --references--> `IndicePlantas`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/IndicePlantas.kt
- `Parte 2: rega e hidratação` --references--> `Avanco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Avanco.kt
- `Parte 1: núcleo com 1 plantação` --references--> `IndicePlantas`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/IndicePlantas.kt
- `Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches` --references--> `Mulches`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Mulch.kt
- `Parte 4: estado (2026-12-20)` --references--> `Preco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Preco.kt

## Import Cycles
- None detected.

## Communities (51 total, 18 thin omitted)

### Community 0 - "GatewayGardens"
Cohesion: 0.06
Nodes (4): ComandoJardinagem, GatewayGardens, ResumoJardim, PlantaNbt

### Community 1 - "Planta"
Cohesion: 0.08
Nodes (19): Parte 1: núcleo com 1 plantação, Parte 2: rega e hidratação, erro(), num(), ResultadoFlores, ConfigFlores, Cruzamento, DefFlor (+11 more)

### Community 2 - "assertequals"
Cohesion: 0.07
Nodes (7): Resultado, LeitorFeiraTest, LeitorIndexTest, LeitorFloresTest, Economia, EcoQueCai, QuedaSimulada

### Community 3 - "ServicoFeiraTest"
Cohesion: 0.08
Nodes (16): ConfigFeira, EstadoFeira, EstadoPedido, COBRADO, RESERVADO, ItemFeira, OfertaFeira, PedidoFeira (+8 more)

### Community 4 - "HistoricoEventos"
Cohesion: 0.08
Nodes (32): ConfigEventos, DefEvento, num(), objeto(), ResultadoEventos, ResultadoMutacoes, TipoEvento, CHUVA (+24 more)

### Community 5 - "IndicePlantas"
Cohesion: 0.08
Nodes (10): IndicePlantas, PosicaoPlanta, PerfisJardim, FeiraSalva, HistoricoSalvo, IndexSalvo, IndiceSalvo, PerfisSalvo (+2 more)

### Community 6 - "IndicesJardim"
Cohesion: 0.09
Nodes (15): ResultadoResgate, ServicoIndice, Index, Estado, BLOQUEADO, DISPONIVEL, RESGATADO, IndicesJardim (+7 more)

### Community 7 - "EfeitoMulch"
Cohesion: 0.10
Nodes (11): Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches, ConfigMulches, LeitorMulches, ResultadoMulches, EfeitoMulch, Mulches, ChancesEstrela, Estrelas (+3 more)

### Community 8 - "VendaTest"
Cohesion: 0.19
Nodes (5): DiarioVenda, DiarioVendaArquivo, TxVenda, DiarioMemoria, VendaTest

### Community 9 - "CC Gardens: plano de implementação"
Cohesion: 0.08
Nodes (24): CC Gardens: plano de implementação, Como cada tipo de teste é feito, Foco de revisão, Mapa de arquivos (resumo; cada parte detalha os seus), O que o dono precisa decidir ou fornecer, por parte, Parte 0: rename `ccmenu` para `ccclient`, Parte 10: estado (2026-12-20), Parte 10: polimento (+16 more)

### Community 10 - "CC Gardens: design"
Cohesion: 0.07
Nodes (28): 10. Rename `ccmenu` para `ccclient` (parte 0), 11. O que o dono precisa fornecer, 12. Minhas escolhas, para conferir, 13. Riscos, 14. Abordagens consideradas, 1. Intenção, 2. Decisões já tomadas, 3.1 Dois mods, uma linha clara (+20 more)

### Community 11 - "gerar_flores.py"
Cohesion: 0.13
Nodes (11): escrever(), main(), marca_polen(), modelo_cruz(), modelo_gigante(), modelo_marca(), pintar(), gota() (+3 more)

### Community 13 - "ItemVenda"
Cohesion: 0.20
Nodes (5): ColheitaInventario, ChaveColheita, ItemVenda, PortaColheita, ColheitaFalsa

### Community 15 - ".nivel"
Cohesion: 0.18
Nodes (6): Hidratacao, NivelAgua, BAIXA, OK, SECA, HidratacaoTest

### Community 16 - "Niveis"
Cohesion: 0.21
Nodes (6): LeitorNiveis, ResultadoNiveis, DefNivel, Niveis, Situacao, LeitorNiveisTest

### Community 17 - "gerar_plantacoes.py"
Cohesion: 0.12
Nodes (8): ball(), blockstate(), configurar(), fan(), frond(), item_models(), lf_carrot(), lf_parsnip()

### Community 18 - "leaf"
Cohesion: 0.20
Nodes (14): hx(), leaf(), lf_beet(), lf_potato(), lf_radish(), paint_blueberry(), paint_cranberry(), paint_root() (+6 more)

### Community 19 - "CropsCarregados"
Cohesion: 0.19
Nodes (3): CarregadorCrops, CropsCarregados, ConfigVivaTest

### Community 20 - "Crop"
Cohesion: 0.18
Nodes (9): Crop, Exemplos, LeitorCrop, PadraoCrop, ResultadoCrop, ler(), ResultadoFeira, ConfigIndex (+1 more)

### Community 21 - ".atende"
Cohesion: 0.24
Nodes (7): PadraoProx, COROA, GRUPO, INTERCALADO, Vizinhanca, Vizinho, VizinhancaTest

### Community 22 - "AjudaTest"
Cohesion: 0.29
Nodes (4): Ajuda, EstadoAjuda, RegrasAjuda, AjudaTest

### Community 24 - "main"
Cohesion: 0.27
Nodes (11): blueberry_model(), cranberry_model(), giant_cluster(), giant_strawberry(), grain_model(), main(), Model, R() (+3 more)

### Community 30 - ".ler"
Cohesion: 0.32
Nodes (4): Geral, LeitorGeral, ResultadoGeral, LeitorGeralTest

### Community 31 - "SorteioEventos"
Cohesion: 0.41
Nodes (3): EventoSorteavel, SorteioEventos, SorteioEventosTest

### Community 32 - "Venda.kt"
Cohesion: 0.23
Nodes (11): recusa(), MotivoVenda, DUPLICADO, OCUPADO, OK, PAGAMENTO_RECUSADO, PEDIDO_INVALIDO, PRECO_MUDOU (+3 more)

### Community 34 - "ccgardens: roteiro de teste manual"
Cohesion: 0.22
Nodes (8): 1. Núcleo e rega (partes 1 a 3), 2. Venda e perfil (parte 4), 3. Mutações, eventos e mulches (partes 5 e 6), 4. Index (parte 7), 5. Feira (parte 8), 6. Flores (parte 9), 7. Config e desempenho (parte 10), ccgardens: roteiro de teste manual

### Community 36 - "EstadoVenda"
Cohesion: 0.22
Nodes (9): EstadoVenda, DEVOLVENDO, DEVOLVIDA, PAGA, PENDENTE_REVISAO, RECUSADA, REMOVENDO, REMOVIDOS (+1 more)

### Community 39 - "ccgardens — regras do projeto"
Cohesion: 0.29
Nodes (6): Antes de começar: confira se há atualizações no GitHub, ccgardens — regras do projeto, Como desenvolvemos (fluxo e skills), Graphify: consultar antes, manter em dia, Jar novo vai para a instância de teste, Regras do ccgardens

### Community 41 - "limitar"
Cohesion: 0.29
Nodes (3): _corners(), fit_block(), limitar()

### Community 42 - "ccgardens: guia do admin"
Cohesion: 0.33
Nodes (5): Arquivos de configuração, ccgardens: guia do admin, Comandos (`/jardinagem`), O que `recarregar` NÃO muda, Segurança e robustez (resumo)

### Community 43 - "variantes_douradas"
Cohesion: 0.33
Nodes (3): dourar(), estranhar(), variantes_douradas()

### Community 44 - "Cobble Gardens - plantações"
Cohesion: 0.40
Nodes (4): Arquivos, Cobble Gardens - plantações, Notas, Plantações

### Community 45 - "paint_grain"
Cohesion: 0.40
Nodes (3): ear(), paint_grain(), stalk()

## Knowledge Gaps
- **47 isolated node(s):** `CHUVA`, `LUA_CHEIA`, `ONDA_DE_CALOR`, `VENTANIA`, `VENTO_PRIMAVERA` (+42 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 230 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **18 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GatewayGardens` connect `GatewayGardens` to `Planta`, `IndicePlantas`, `EfeitoMulch`, `CcgardensMod.kt`, `TelaJardim`, `Relogio`, `EventosForcados`, `ImpulsoChance`, `SorteioEventos`?**
  _High betweenness centrality (0.126) - this node is a cross-community bridge._
- **Are the 8 inferred relationships involving `Planta` (e.g. with `Parte 1: núcleo com 1 plantação` and `.planta()`) actually correct?**
  _`Planta` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHUVA`, `LUA_CHEIA`, `ONDA_DE_CALOR` to the rest of the system?**
  _47 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `GatewayGardens` be split into smaller, more focused modules?**
  _Cohesion score 0.06404862085086489 - nodes in this community are weakly interconnected._
- **Why does `CcgardensMod` connect `CcgardensMod.kt` to `GatewayGardens`, `ServicoFeiraTest`, `HistoricoEventos`, `EfeitoMulch`, `TelaJardim`, `Niveis`, `Crop`, `.carregar`, `Relogio`, `.ler`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Are the 16 inferred relationships involving `HistoricoEventos` (e.g. with `.rolaSoQuandoACondicaoDaVizinhancaVale()` and `.semCondicaoPassadaOPadraoNaoMudaOsOutrosTipos()`) actually correct?**
  _`HistoricoEventos` has 16 INFERRED edges - model-reasoned connections that need verification._
- **Should `Planta` be split into smaller, more focused modules?**
  _Cohesion score 0.07648401826484018 - nodes in this community are weakly interconnected._