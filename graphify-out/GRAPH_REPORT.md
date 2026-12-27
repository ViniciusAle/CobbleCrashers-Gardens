# Graph Report - CC Gardens-especializacao  (2026-12-27)

## Corpus Check
- 154 files · ~113,707 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 3, .properties 2, .jar 1)

## Summary
- 1364 nodes · 3478 edges · 57 communities (37 shown, 20 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 192 edges (avg confidence: 0.83)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `7284141c`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- GatewayGardens
- PolinizacaoTest
- assertequals
- ServicoFeira
- HistoricoEventos
- IndicePlantas
- IndicesJardim
- RedeJogador
- VendaTest
- CC Gardens: plano de implementação
- CC Gardens: design
- gerar_flores.py
- .ler
- .avancar
- TelaJardim
- .nivel
- Niveis
- gerar_plantacoes.py
- leaf
- CC Gardens: checklist de modelos e assets
- .atende
- Planta
- AjudaTest
- HologramaTest
- EventosJardim
- .calcular
- EventosForcados
- ImpulsoChance
- .ler
- CcgardensMod
- Relogio
- .carregar
- ccgardens: roteiro de teste manual
- EntregaSementes
- GatewayGardens.kt
- uv
- ccgardens — regras do projeto
- Atlas
- limitar
- ccgardens: guia do admin
- variantes_douradas
- Cobble Gardens - plantações
- FeiraMultiRealmTest
- Tabela de preços (valores de partida)
- make_giant
- ServerLevel
- ComandoJardinagem.kt
- CC Gardens: guia rápido para quem vai testar
- Cores das flores
- Rega
- frond

## God Nodes (most connected - your core abstractions)
1. `GatewayGardens` - 78 edges
2. `Planta` - 38 edges
3. `CcgardensMod` - 35 edges
4. `HistoricoEventos` - 30 edges
5. `ServicoFeira` - 25 edges
6. `ServicoFeiraTest` - 25 edges
7. `TelaJardim` - 24 edges
8. `DefMutacao` - 23 edges
9. `VendaTest` - 23 edges
10. `IndicesJardim` - 21 edges

## Surprising Connections (you probably didn't know these)
- `Parte 2: rega e hidratação` --references--> `Avanco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Avanco.kt
- `Parte 3: nível, XP, limite e estrelas` --references--> `IndicePlantas`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/IndicePlantas.kt
- `Parte 1: núcleo com 1 plantação` --references--> `Avanco`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Avanco.kt
- `Parte 1: núcleo com 1 plantação` --references--> `IndicePlantas`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/IndicePlantas.kt
- `Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches` --references--> `Mulches`  [INFERRED]
  docs/superpowers/plans/2026-12-20-gardens-plano.md → src/main/kotlin/ccgardens/nucleo/Mulch.kt

## Import Cycles
- None detected.

## Communities (57 total, 20 thin omitted)

### Community 1 - "PolinizacaoTest"
Cohesion: 0.16
Nodes (10): erro(), num(), ResultadoFlores, ConfigFlores, Cruzamento, PolinizacaoErro, JA_POLINIZADA, MESMA_FLOR (+2 more)

### Community 2 - "assertequals"
Cohesion: 0.05
Nodes (8): Resultado, LeitorFeiraTest, LeitorIndexTest, LeitorMutacoesTest, LeitorFloresTest, EcoIndisponivel, EcoQueCai, QuedaSimulada

### Community 3 - "ServicoFeira"
Cohesion: 0.06
Nodes (20): ler(), ResultadoFeira, ConfigFeira, EstadoFeira, EstadoPedido, COBRADO, RESERVADO, REVISAO (+12 more)

### Community 4 - "HistoricoEventos"
Cohesion: 0.08
Nodes (32): ConfigEventos, DefEvento, num(), objeto(), ResultadoEventos, ResultadoMutacoes, TipoEvento, CHUVA (+24 more)

### Community 5 - "IndicePlantas"
Cohesion: 0.11
Nodes (10): Revisao de codigo (10.6, 2026-12-20), IndicePlantas, PosicaoPlanta, FeiraSalva, HistoricoSalvo, IndexSalvo, IndiceSalvo, PerfisSalvo (+2 more)

### Community 6 - "IndicesJardim"
Cohesion: 0.07
Nodes (18): ConfigIndex, ResultadoIndex, ResultadoResgate, ServicoIndice, Index, Estado, BLOQUEADO, DISPONIVEL (+10 more)

### Community 7 - "RedeJogador"
Cohesion: 0.06
Nodes (18): FeiraRede, RedeFeira, RepositorioFeira, RepositorioFeiraMySql, RepositorioFeiraNulo, BancoRede, BancoRedeCore, GardensSchema (+10 more)

### Community 8 - "VendaTest"
Cohesion: 0.07
Nodes (32): ColheitaInventario, DiarioVenda, DiarioVendaArquivo, recusa(), ChaveColheita, EstadoVenda, DEVOLVENDO, DEVOLVIDA (+24 more)

### Community 9 - "CC Gardens: plano de implementação"
Cohesion: 0.10
Nodes (20): CC Gardens: plano de implementação, Como cada tipo de teste é feito, Foco de revisão, Mapa de arquivos (resumo; cada parte detalha os seus), O que o dono precisa decidir ou fornecer, por parte, Parte 0: rename `ccmenu` para `ccclient`, Parte 10: estado (2026-12-20), Parte 10: polimento (+12 more)

### Community 10 - "CC Gardens: design"
Cohesion: 0.07
Nodes (28): 10. Rename `ccmenu` para `ccclient` (parte 0), 11. O que o dono precisa fornecer, 12. Minhas escolhas, para conferir, 13. Riscos, 14. Abordagens consideradas, 1. Intenção, 2. Decisões já tomadas, 3.1 Dois mods, uma linha clara (+20 more)

### Community 11 - "gerar_flores.py"
Cohesion: 0.13
Nodes (11): escrever(), main(), marca_polen(), modelo_cruz(), modelo_gigante(), modelo_marca(), pintar(), gota() (+3 more)

### Community 12 - ".ler"
Cohesion: 0.18
Nodes (7): Exemplos, LeitorCrop, PadraoCrop, ResultadoCrop, Especie, Especies, LeitorCropTest

### Community 13 - ".avancar"
Cohesion: 0.16
Nodes (5): Avanco, RegrasCrescimento, AvancoTest, CargaTest, MulchTest

### Community 15 - ".nivel"
Cohesion: 0.18
Nodes (6): Hidratacao, NivelAgua, BAIXA, OK, SECA, HidratacaoTest

### Community 16 - "Niveis"
Cohesion: 0.07
Nodes (13): LeitorNiveis, ResultadoNiveis, Buffs, ChancesEstrela, DefNivel, Estrelas, Niveis, PerfisJardim (+5 more)

### Community 17 - "gerar_plantacoes.py"
Cohesion: 0.13
Nodes (16): ball(), blockstate(), blueberry_model(), configurar(), cranberry_model(), fan(), giant_cluster(), giant_strawberry() (+8 more)

### Community 18 - "leaf"
Cohesion: 0.15
Nodes (17): ear(), hx(), leaf(), lf_beet(), lf_potato(), lf_radish(), paint_blueberry(), paint_cranberry() (+9 more)

### Community 19 - "CC Gardens: checklist de modelos e assets"
Cohesion: 0.11
Nodes (17): 1.1 Sementes e colheitas dos crops, 1.2 Sementes e colheitas das flores, 1.3 Regador, 1. Itens (35 texturas), 2.1 Crops, 2.2 Flores, 2.3 Marca de pólen (`!`), 2.4 Verificar no jogo (+9 more)

### Community 20 - ".atende"
Cohesion: 0.24
Nodes (7): PadraoProx, COROA, GRUPO, INTERCALADO, Vizinhanca, Vizinho, VizinhancaTest

### Community 21 - "Planta"
Cohesion: 0.36
Nodes (4): Parte 1: núcleo com 1 plantação, DefFlor, Polinizacao, Planta

### Community 22 - "AjudaTest"
Cohesion: 0.29
Nodes (4): Ajuda, EstadoAjuda, RegrasAjuda, AjudaTest

### Community 27 - ".calcular"
Cohesion: 0.25
Nodes (5): Parte 4: estado (2026-12-20), Parte 4: os 10 crops, preços e venda, tela Perfil, Preco, RegrasPreco, PrecoTest

### Community 28 - "EventosForcados"
Cohesion: 0.17
Nodes (5): EventosForcados, EventoSorteavel, SorteioEventos, EventosForcadosTest, SorteioEventosTest

### Community 30 - ".ler"
Cohesion: 0.11
Nodes (12): Geral, LeitorGeral, ResultadoGeral, AreaRega, DOIS, TRES_LINHA, TRES_X_TRES, UM (+4 more)

### Community 33 - ".carregar"
Cohesion: 0.06
Nodes (13): Parte 5: mutações por tempo, eventos, Gigantesco, Dourado, mulches, CarregadorCrops, CropsCarregados, ConfigViva, ConfigMulches, LeitorMulches, ResultadoMulches, EfeitoMulch (+5 more)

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
Cohesion: 0.29
Nodes (6): Arquivos de configuração, ccgardens: guia do admin, Comandos (`/jardinagem`), O que `recarregar` NÃO muda, Segurança e robustez (resumo), Servidor que já rodou (0.22.0)

### Community 43 - "variantes_douradas"
Cohesion: 0.33
Nodes (3): dourar(), estranhar(), variantes_douradas()

### Community 44 - "Cobble Gardens - plantações"
Cohesion: 0.40
Nodes (4): Arquivos, Cobble Gardens - plantações, Notas, Plantações

### Community 45 - "FeiraMultiRealmTest"
Cohesion: 0.27
Nodes (3): FeiraMultiRealmTest, Economia, Inv

### Community 47 - "Tabela de preços (valores de partida)"
Cohesion: 0.50
Nodes (3): Cores das flores, Rendimento por hora de espera (valores de partida), Tabela de preços (valores de partida)

### Community 56 - "CC Gardens: guia rápido para quem vai testar"
Cohesion: 0.25
Nodes (7): CC Gardens: guia rápido para quem vai testar, Comandos (precisam de cheats / permissão 2), Mods (todos na pasta `mods` do cliente; num servidor, os mesmos vão no servidor), O que testar (marque o que funcionou e anote o que não), Plantar, regar, colher, Preparar o mundo, Se algo quebrar

### Community 57 - "Cores das flores"
Cohesion: 0.50
Nodes (3): Cores das flores, Decisão, Depende de

### Community 58 - "Rega"
Cohesion: 0.50
Nodes (4): Rega, CHEIA, INVALIDA, REGADA

### Community 59 - "frond"
Cohesion: 0.50
Nodes (3): frond(), lf_carrot(), lf_parsnip()

## Knowledge Gaps
- **55 isolated node(s):** `CHUVA`, `LUA_CHEIA`, `ONDA_DE_CALOR`, `VENTANIA`, `VENTO_PRIMAVERA` (+50 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 272 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **20 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `GatewayGardens` connect `GatewayGardens` to `Relogio`, `GatewayGardens.kt`, `IndicePlantas`, `Rega`, `RedeJogador`, `TelaJardim`, `Niveis`, `ServerLevel`, `ComandoJardinagem.kt`, `Planta`, `CcgardensMod.kt`, `.harvest`, `EventosForcados`, `ImpulsoChance`, `CcgardensMod`?**
  _High betweenness centrality (0.157) - this node is a cross-community bridge._
- **Are the 8 inferred relationships involving `Planta` (e.g. with `Parte 1: núcleo com 1 plantação` and `.planta()`) actually correct?**
  _`Planta` has 8 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHUVA`, `LUA_CHEIA`, `ONDA_DE_CALOR` to the rest of the system?**
  _55 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `assertequals` be split into smaller, more focused modules?**
  _Cohesion score 0.05236091631603553 - nodes in this community are weakly interconnected._
- **Why does `CcgardensMod` connect `CcgardensMod` to `Relogio`, `.carregar`, `GatewayGardens`, `ServicoFeira`, `HistoricoEventos`, `IndicePlantas`, `IndicesJardim`, `TelaJardim`, `Niveis`, `ServerLevel`, `ComandoJardinagem.kt`, `CcgardensMod.kt`, `.ler`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Should `ServicoFeira` be split into smaller, more focused modules?**
  _Cohesion score 0.060784313725490195 - nodes in this community are weakly interconnected._
- **Why does `ConfigFeira` connect `ServicoFeira` to `.carregar`, `FeiraMultiRealmTest`, `CcgardensMod`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._