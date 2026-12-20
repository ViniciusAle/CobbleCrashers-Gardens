# Graph Report - parte-1-nucleo-e16660  (2026-12-20)

## Corpus Check
- 138 files · ~104,552 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 3, .properties 2, .jar 1)

## Summary
- 1129 nodes · 2902 edges · 56 communities (30 shown, 26 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 149 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `15df627f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- GatewayGardens
- PolinizacaoTest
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
- .avancar
- CcgardensMod
- .nivel
- Niveis
- gerar_plantacoes.py
- leaf
- .viva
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
- Planta
- LeitorMutacoes.kt
- ccgardens: roteiro de teste manual
- EntregaSementes
- GatewayGardens.kt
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
- ComandoJardinagem.kt
- Relogio
- Crop.kt

## God Nodes (most connected - your core abstractions)
1. `GatewayGardens` - 67 edges
2. `Planta` - 38 edges
3. `HistoricoEventos` - 30 edges
4. `CcgardensMod` - 27 edges
5. `ServicoFeiraTest` - 25 edges
6. `TelaJardim` - 24 edges
7. `VendaTest` - 23 edges
8. `DefMutacao` - 23 edges
9. `main()` - 21 edges
10. `ServicoFeira` - 20 edges

## Surprising Connections (you probably didn't know these)
- `Parte 2: rega e hidratação` --references--> `Avanco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Avanco.kt
- `Parte 3: nível, XP, limite e estrelas` --references--> `IndicePlantas`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/IndicePlantas.kt
- `Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches` --references--> `Mulches`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Mulch.kt
- `Parte 1: núcleo com 1 plantação` --references--> `GatewayGardens`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/real/GatewayGardens.kt
- `Parte 1: núcleo com 1 plantação` --references--> `Avanco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Avanco.kt

## Import Cycles
- None detected.

## Communities (56 total, 26 thin omitted)

### Community 1 - "PolinizacaoTest"
Cohesion: 0.13
Nodes (12): erro(), num(), ResultadoFlores, ConfigFlores, Cruzamento, DefFlor, Polinizacao, PolinizacaoErro (+4 more)

### Community 2 - "assertequals"
Cohesion: 0.06
Nodes (8): CarregadorCrops, Resultado, LeitorFeiraTest, LeitorIndexTest, LeitorFloresTest, Economia, EcoQueCai, QuedaSimulada

### Community 3 - "ServicoFeiraTest"
Cohesion: 0.08
Nodes (13): ConfigFeira, EstadoFeira, ItemFeira, OfertaFeira, SorteioFeira, PortaEntrega, ResultadoCompra, ServicoFeira (+5 more)

### Community 4 - "HistoricoEventos"
Cohesion: 0.13
Nodes (16): Aparencia, DefMutacao, FonteMut, EVENTO, PROXIMIDADE, TEMPO, HistoricoEventos, Mutacoes (+8 more)

### Community 5 - "IndicePlantas"
Cohesion: 0.09
Nodes (15): Revisao de codigo (10.6, 2026-12-20), EstadoPedido, COBRADO, RESERVADO, REVISAO, PedidoFeira, IndicePlantas, PosicaoPlanta (+7 more)

### Community 6 - "IndicesJardim"
Cohesion: 0.09
Nodes (15): ResultadoResgate, ServicoIndice, Index, Estado, BLOQUEADO, DISPONIVEL, RESGATADO, IndicesJardim (+7 more)

### Community 7 - "EfeitoMulch"
Cohesion: 0.15
Nodes (7): ConfigMulches, LeitorMulches, ResultadoMulches, EfeitoMulch, Mulches, LeitorMulchesTest, MulchTest

### Community 8 - "VendaTest"
Cohesion: 0.07
Nodes (31): ColheitaInventario, DiarioVenda, DiarioVendaArquivo, recusa(), ChaveColheita, EstadoVenda, DEVOLVENDO, DEVOLVIDA (+23 more)

### Community 9 - "CC Gardens: plano de implementação"
Cohesion: 0.08
Nodes (26): CC Gardens: plano de implementação, Como cada tipo de teste é feito, Foco de revisão, Mapa de arquivos (resumo; cada parte detalha os seus), O que o dono precisa decidir ou fornecer, por parte, Parte 0: rename `ccmenu` para `ccclient`, Parte 10: estado (2026-12-20), Parte 10: polimento (+18 more)

### Community 10 - "CC Gardens: design"
Cohesion: 0.07
Nodes (28): 10. Rename `ccmenu` para `ccclient` (parte 0), 11. O que o dono precisa fornecer, 12. Minhas escolhas, para conferir, 13. Riscos, 14. Abordagens consideradas, 1. Intenção, 2. Decisões já tomadas, 3.1 Dois mods, uma linha clara (+20 more)

### Community 11 - "gerar_flores.py"
Cohesion: 0.13
Nodes (11): escrever(), main(), marca_polen(), modelo_cruz(), modelo_gigante(), modelo_marca(), pintar(), gota() (+3 more)

### Community 13 - ".avancar"
Cohesion: 0.22
Nodes (4): Avanco, RegrasCrescimento, AvancoTest, CargaTest

### Community 15 - ".nivel"
Cohesion: 0.18
Nodes (6): Hidratacao, NivelAgua, BAIXA, OK, SECA, HidratacaoTest

### Community 16 - "Niveis"
Cohesion: 0.09
Nodes (11): LeitorNiveis, ResultadoNiveis, ChancesEstrela, DefNivel, Estrelas, Niveis, PerfisJardim, Situacao (+3 more)

### Community 17 - "gerar_plantacoes.py"
Cohesion: 0.12
Nodes (8): ball(), blockstate(), configurar(), fan(), frond(), item_models(), lf_carrot(), lf_parsnip()

### Community 18 - "leaf"
Cohesion: 0.20
Nodes (14): hx(), leaf(), lf_beet(), lf_potato(), lf_radish(), paint_blueberry(), paint_cranberry(), paint_root() (+6 more)

### Community 20 - "Crop"
Cohesion: 0.17
Nodes (8): CropsCarregados, Geral, LeitorGeral, ResultadoGeral, ler(), ResultadoFeira, ConfigIndex, ResultadoIndex

### Community 21 - ".atende"
Cohesion: 0.24
Nodes (7): PadraoProx, COROA, GRUPO, INTERCALADO, Vizinhanca, Vizinho, VizinhancaTest

### Community 22 - "AjudaTest"
Cohesion: 0.29
Nodes (4): Ajuda, EstadoAjuda, RegrasAjuda, AjudaTest

### Community 24 - "main"
Cohesion: 0.27
Nodes (11): blueberry_model(), cranberry_model(), giant_cluster(), giant_strawberry(), grain_model(), main(), Model, R() (+3 more)

### Community 31 - "SorteioEventos"
Cohesion: 0.41
Nodes (3): EventoSorteavel, SorteioEventos, SorteioEventosTest

### Community 33 - "LeitorMutacoes.kt"
Cohesion: 0.14
Nodes (16): ConfigEventos, DefEvento, num(), objeto(), ResultadoEventos, ResultadoMutacoes, TipoEvento, CHUVA (+8 more)

### Community 34 - "ccgardens: roteiro de teste manual"
Cohesion: 0.22
Nodes (8): 1. Núcleo e rega (partes 1 a 3), 2. Venda e perfil (parte 4), 3. Mutações, eventos e mulches (partes 5 e 6), 4. Index (parte 7), 5. Feira (parte 8), 6. Flores (parte 9), 7. Config e desempenho (parte 10), ccgardens: roteiro de teste manual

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

### Community 54 - "Crop.kt"
Cohesion: 0.47
Nodes (4): Exemplos, LeitorCrop, PadraoCrop, ResultadoCrop

## Knowledge Gaps
- **48 isolated node(s):** `RESERVADO`, `COBRADO`, `REVISAO`, `OK`, `PRECO_MUDOU` (+43 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 233 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **26 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GatewayGardens` connect `GatewayGardens` to `Planta`, `GatewayGardens.kt`, `IndicePlantas`, `CcgardensMod.kt`, `CcgardensMod`, `Niveis`, `.harvest`, `ComandoJardinagem.kt`, `Relogio`, `SorteioEventos`?**
  _High betweenness centrality (0.105) - this node is a cross-community bridge._
- **Are the 8 inferred relationships involving `Planta` (e.g. with `Parte 1: núcleo com 1 plantação` and `.planta()`) actually correct?**
  _`Planta` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `RESERVADO`, `COBRADO`, `REVISAO` to the rest of the system?**
  _48 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PolinizacaoTest` be split into smaller, more focused modules?**
  _Cohesion score 0.13277310924369748 - nodes in this community are weakly interconnected._
- **Why does `Planta` connect `Planta` to `GatewayGardens`, `PolinizacaoTest`, `assertequals`, `HistoricoEventos`, `GatewayGardens.kt`, `EfeitoMulch`, `CcgardensMod.kt`, `.avancar`, `.nivel`, `.harvest`, `Relogio`?**
  _High betweenness centrality (0.067) - this node is a cross-community bridge._
- **Are the 16 inferred relationships involving `HistoricoEventos` (e.g. with `.rolaSoQuandoACondicaoDaVizinhancaVale()` and `.semCondicaoPassadaOPadraoNaoMudaOsOutrosTipos()`) actually correct?**
  _`HistoricoEventos` has 16 INFERRED edges - model-reasoned connections that need verification._
- **Should `assertequals` be split into smaller, more focused modules?**
  _Cohesion score 0.05524537173082574 - nodes in this community are weakly interconnected._