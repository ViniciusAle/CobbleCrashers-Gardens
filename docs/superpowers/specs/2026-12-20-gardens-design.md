# CC Gardens: design

Data: 2026-12-20. Estado: respostas do dono incorporadas; falta a aprovação final. Base: GDD `ccGardens.md` (Downloads) mais as decisões da conversa de planejamento. Plano: `docs/superpowers/plans/2026-12-20-gardens-plano.md`.

Convenção deste texto: **[Dono]** é decisão tomada pelo dono. **[Minha]** é escolha minha, para o dono conferir. **[Aberto]** precisa de resposta do dono.

## 1. Intenção

Uma economia agrícola manual e colecionável para o servidor Cobble Crashers (Minecraft 1.21.1, NeoForge 21.1.x, Cobblemon 1.8.4): plantar, regar, esperar, colher, vender. Mutações dão sorte e variedade; o Index dá meta de longo prazo; a Feira dá o ritmo de curto prazo. Inspirações: Petit Planet (mutações por vizinhança, cruzamento de flores) e Grow a Garden (loja rotativa).

Metas:
- Um laço de jogo claro: semente da Feira, plantar, regar, colher, vender em coins, subir de nível.
- Tudo balanceável por JSON, sem recompilar.
- Servidor aguenta centenas de plantas sem pesar.
- Os jogadores instalam **um** mod só, o `ccclient`.

Fora do escopo (agora): temporadas e prestígio (ideia do GDD, fica para depois), integração com dungeons e held items (ver 9), cosméticos reais das recompensas, plantas de Cobblemon (berries do jogo base continuam como estão).

Contra-metas (o que seria falha mesmo funcionando): automação (farm sem jogador, pistão, funil, dispenser), dinheiro infinito por exploit na Feira ou na venda, plantas que somem ou duplicam por bug de persistência, rede que quebra o CC Shop.

## 2. Decisões já tomadas

| # | Decisão | Quem |
|---|---|---|
| 1 | Bloco real (não Display Entity) para as plantas | Dono |
| 2 | O mod cliente da rede passa a se chamar `CCClient` (CobbleCrashersClient), id `ccclient`; guarda blocos, itens, texturas, partículas, telas e protocolo. O rename é a **parte 0**, completo: id, pacote, repositório e artefato | Dono |
| 3 | Mutações que mudam o visual: só Gigantesco, Dourado e **Estranha**, e só no estágio final. As outras são partículas e etiqueta do item. A cruza de plantas diferentes vira a mutação **Estranha**, com **uma cor global** no modelo (não uma cor por planta vizinha) para reduzir modelos | Dono |
| 4 | Venda da colheita só pelo `/jardinagem` (aba Vender), preço calculado no Gardens, pago pela API do Eco | Dono |
| 5 | Feira com estoque global compartilhado e limite de compra por jogador, configurável por semente | Dono |
| 6 | Tudo em `coins` (sementes e venda) | Dono |
| 7 | 1 mulch por planta. Tabela de efeitos: ver 4.6. Loamy com bônus menor e com teto | Dono |
| 8 | Planta tem dono: só o dono colhe e quebra; qualquer jogador rega | Dono |
| 9 | Hidratação de 0 a 5. Se 5 jogadores diferentes (fora o dono) regam a mesma planta, ela ganha um bônus de chance de mutação, uma vez por planta, até a colheita | Dono |
| 10 | Preço = tudo multiplicado (estrelas × cada mutação), com teto configurável | Dono |
| 11 | Ordem das partes: a do plano | Dono |
| 12 | Os 4 commits sem push do CC Menu (só docs e prompts de arte) são **descartados** antes do rename | Dono |
| 13 | A categoria "Plantações" do CC Shop **fica**, para os itens vanilla; os itens do Gardens não vão para o CC Shop | Dono |
| 14 | O tempo de servidor desligado não conta no tempo de jardim (jogador offline continua contando) | Dono |
| 15 | As escolhas da seção 12 ficam como estão por enquanto | Dono |

## 3. Arquitetura

### 3.1 Dois mods, uma linha clara

```
 jogador instala              servidor instala (os dois jars)
 ┌─────────────┐              ┌─────────────┐     ┌──────────────┐
 │  ccclient   │◄──── rede ──►│  ccclient   │     │  ccgardens   │
 │ (cliente)   │              │ (mesmo jar) │◄───►│ (só servidor)│
 └─────────────┘              └─────────────┘ GardensGateway    │
                                                   │ ccecon.api │
                                                   └────────────┘
```

**ccclient** (antigo ccmenu): o que **precisa** estar nos dois lados para o jogo fechar.
- Registro de 10 blocos de plantação, itens (sementes, colheitas, regador, apoio), BlockEntity, renderers (ícone da água, holograma, `!`), partículas.
- Modelos, texturas, telas (`/jardinagem` e o resto), pacotes de rede.
- Nenhuma regra de jogo. Toda interação do jogador (plantar, regar, colher, quebrar, comprar, vender) vira uma chamada a `GardensGateway`, interface com implementação padrão vazia, no estilo do `ShopGateway`. Sem o ccgardens instalado, nada acontece.
- Motivo para os blocos viverem aqui: registro de bloco/item sincroniza com o cliente na conexão. Um mod só de servidor com blocos próprios derrubaria quem não o tem, e o jogador só instala o ccclient.

**ccgardens** (só servidor, id provisório): regras e dados.
- Crescimento, rega, mutações, estrelas, níveis e XP, Index, Feira, venda, eventos, comandos, configs JSON, persistência.
- Implementa `GardensGateway` e instala em `GardensGateway.current` ao carregar.
- Depende de: `ccclient` (obrigatório), `ccecon` (obrigatório, `[0.3,1)`), Cobblemon (opcional, só para os mulches).

### 3.2 Limites que isso impõe (e que valem registrar)

- **A lista de blocos é fixa no jar do ccclient.** Os 10 crops são 10 blocos registrados. O JSON do Gardens muda preço, tempo, chance e mutações dessas plantas, mas **não cria uma planta nova**. Planta nova = versão nova do ccclient.
- **Sem `data/` no jar do cliente** (a tarefa `checkClientJar` proíbe). Os blocos não têm loot table; **todo drop vem do Gardens**. É intencional: colher não dropa semente e quebrar a planta não dropa nada.
- Cliente e servidor precisam estar na mesma versão do ccclient (o canal de rede usa a versão, como hoje). O ccgardens declara a faixa de versões do ccclient que aceita.

### 3.3 Por que não Display Entities nem renderer único

- **Display Entities:** o jogador estaria olhando entidades, e cada planta custa uma entidade rastreada por todos os clientes ao redor; colisão, proteção e comandos de bloco ficam piores. O modelo gigante já cabe em 1 bloco, então a escala 1.5 a 2.0 do GDD não é necessária.
- **Um bloco só, desenhado por renderer:** perde os modelos prontos, a colisão e o encaixe no culling; pesa no cliente com muitas plantas.
- **Bloco por crop com propriedades:** aproveita os modelos que já existem e é o caminho barato do Minecraft. É o escolhido.

### 3.4 O bloco de plantação

Um bloco por crop (`ccclient:wheat`, `ccclient:carrot`, ...), todos da mesma classe com parâmetros. Propriedades do BlockState:

| Propriedade | Valores | Para quê |
|---|---|---|
| `age` | 0, 1, 2 | broto, crescendo, maduro |
| `agua` | `ok`, `baixa`, `seca` | ícone e solo; só a **exibição**. A hidratação exata (0 a 5) fica no BlockEntity |
| `gigante` | verdadeiro ou falso | modelo `giant` (só faz sentido com `age=2`) |
| `visual` | `normal`, `dourado`, `estranho` | textura trocada; `estranho` usa **uma cor global** igual para todas as plantas (só faz sentido com `age=2`) |

**Esclarecimento importante sobre estados:** as propriedades formam um produto completo (3 × 3 × 2 × 3 = 54 estados por crop, uns 540 no total), mesmo com "mutação só no estágio final". O que o "só no estágio final" corta é a quantidade de **modelos**: no blockstate JSON os estados com `age` 0 e 1 apontam todos para o mesmo modelo (por `agua` muda só o solo), e só o estágio final tem as variantes `gigante` e `visual`. Por crop: 2 modelos de broto e crescendo, mais 6 de estágio final (3 visuais × 2 tamanhos), ou seja, 8 modelos por crop. O gerador produz tudo por troca de textura (ver 7).

**[Minha] `visual` é uma só propriedade.** Dourado e Estranho não aparecem juntos na mesma planta (o jogador vê a de maior prioridade, configurável). Gigantesco combina com qualquer um. Os **dados** da planta guardam todas as mutações, então o preço soma todas; só o visual escolhe uma. Com a cor global do Estranho, são 8 modelos por crop (em vez de 26 com uma cor por planta vizinha).

**[Minha] Plantas altas.** Trigo e centeio têm modelo de 2 blocos de altura (estágios com 22 e 31 unidades de altura). Regra: o config do crop tem `precisa_espaco_acima`; ao plantar, o bloco de cima tem de estar livre (ar). Não cria meio bloco, não protege depois: se alguém colocar um bloco em cima, o modelo só atravessa o bloco. Alternativa descartada: cortar o modelo em 16 (perde o desenho).

**Anti-automação, no próprio bloco:**
- Não é empurrável por pistão (`PushReaction.BLOCK`); não é quebrado nem substituído por água ou lava; resistência a explosão alta e não cai em explosão; não vira item nem solta nada ao ser removido por jogo (sem loot table).
- Sem Redstone: o bloco não emite nem lê sinal, e não é afetado por funil nem dispenser. Semente só entra pelo clique de um jogador real; `FakePlayer` e jogador sem a enxada na mão são recusados no `GardensGateway`.
- Plantar e colher só com enxada na mão (uso: clique direito). Quebrar: só o dono, e nunca solta nada.
- Limite de pedidos por segundo por jogador, reaproveitando o `RequestGuard` do ccmenu.
- **O que não dá para impedir:** macro de clique (autoclicker) ou mod de cliente. A defesa é econômica: a semente custa coins, não há drop de semente, o limite de plantas por nível e o ciclo de tempo real limitam o ganho por hora de quem automatiza.

**[Minha] Quem pode colocar o quê onde:** a planta só pode ser plantada em terra arada (farmland vanilla) e precisa de céu aberto só se o config do crop pedir (para chuva). Claims e proteção de área ficam por conta do que o servidor já usa; o Gardens só checa `Player.mayBuild`.

### 3.5 Dados da planta (BlockEntity)

O BlockEntity guarda, em NBT:
- `crop`, `dono` (UUID), `plantadoEm`, `ultimaAtualizacao` (ambos em "tempo de jardim", ver 3.6)
- `hidratacao` (0 a 5) e `aguaAte` (quando o nível cai)
- `crescimento` acumulado (segundos de crescimento, só conta com água)
- `mutacoes` (lista de ids, com quando cada uma veio)
- `ajudantes` (UUIDs que regaram, fora o dono) e `bonusAjuda` (bool)
- `mulch` (id ou nenhum)
- `estrelas` (sorteadas na colheita, não guardadas)

O estado do bloco (`age`, `agua`, `gigante`, `visual`) é derivado desses dados e sincronizado pelo próprio jogo (é BlockState). O restante **não** vai para todos os clientes: o holograma pede os dados sob demanda (ver 5).

### 3.6 Tempo e persistência

- **Tempo de jardim** = `System.currentTimeMillis()` menos um acumulado de **tempo com o servidor desligado**, guardado em SavedData. Assim o jogador offline continua com a planta crescendo (como o GDD quer), mas uma noite de servidor fora do ar não seca tudo. **[Minha]** Config `descontar_servidor_desligado` (padrão ligado). Relógio do sistema que volta ou salta: tempo decorrido negativo vira 0 e há teto de avanço por catch-up (padrão 7 dias).
- A matemática do avanço é uma **função pura** (`avancar(planta, de, ate, sorteio)`), testável sem Minecraft: o crescimento só conta enquanto há água (o tempo efetivo é o menor entre o decorrido e a água restante); a hidratação cai de nível em nível; as checagens de mutação rodam por intervalo decorrido, com teto de rolagens por catch-up (padrão 200) para chunk que ficou meses parado.
- **Quando roda:** (a) ao carregar o chunk (BlockEntity `onLoad`), (b) em toda interação do jogador, (c) num `scheduleTick` marcado para a **próxima transição** (próximo estágio, próximo nível de água, próxima checagem). O tick agendado é só para o visual atualizar com o jogador olhando; a verdade é sempre a diferença de timestamps. Custo: um tick agendado por planta a cada alguns minutos, sem ticker de BlockEntity por tick.
- **Eventos (chuva, lua cheia, calor) com chunk descarregado:** o Gardens registra o histórico recente de janelas de evento (início e fim) num SavedData; o catch-up aplica as janelas que cruzaram o período.
- **Contagem de plantas ativas** sem varrer chunks descarregados: SavedData guarda, por dono, o conjunto de posições. Ele é conferido ao carregar o chunk e quando a planta some (explosão, WorldEdit, comando de admin). Há comando admin para recontar. A contagem do GDD (`7/10 plantadas`) lê esse índice.

## 4. Mecânica

### 4.1 Plantar e colher
- Semente (item do ccclient, id `ccclient:<crop>_seeds`) usada com enxada na mão sobre terra arada: planta, se o dono tem vaga no limite do nível.
- Colher: clique direito com enxada, só o dono, só no estágio final. Gera 1 item de colheita com `custom_data` (`crop`, `estrelas`, `mutacoes`), nome e lore montados pelo servidor. Itens de estrelas ou mutações diferentes não empilham. Dá XP. A planta some (sem semente de volta). **[Minha]** Plantas que dão mais de uma colheita (rebrota) ficam fora da v1.
- O item de colheita é do ccclient (um por crop), com modelo e textura simples; a etiqueta vem do servidor.

### 4.2 Rega
- Regador (item do ccclient): capacidade de água configurável, recarrega clicando numa fonte de água. Cada rega leva a hidratação a 5 (cheia). Regar gasta 1 unidade do regador.
- Água por crop: `water_duration_seconds` (ex.: 1800). A duração se divide em 5 níveis, então 1800 s dão 360 s por nível. Nível 0 é seco: crescimento e checagens de mutação pausam.
- Exibição: `agua=ok` com nível 3 a 5, `baixa` com nível 1 e 2, `seca` com 0. Ícone do regador sobre a planta (ver 5).
- **Ajuda dos vizinhos [Dono]:** quando 5 jogadores diferentes, fora o dono, regam a mesma planta, ela ganha um bônus na chance de mutação até a colheita. **[Minha]** Travas anti-abuso, todas no JSON: cada jogador conta uma vez por planta; a rega só conta quando a hidratação está em 2 ou menos; o jogador precisa ter nível mínimo (padrão 3); o valor do bônus (padrão +50% da chance base) e o número de ajudantes (padrão 5) são configuráveis.

### 4.3 Níveis e XP
- Tabela em JSON: nível, XP para o próximo, limite de plantas ativas, buffs. Exemplo do GDD: nível 1 com 5 plantas, nível 2 com 10. **[Minha]** curva de XP padrão `xp(n) = 100 × n^1.5`, 20 níveis, ajustável por tabela.
- Buffs por nível: chance de estrela maior, velocidade de crescimento, chance de mutação raras. Cada um é um bônus linear por nível, no JSON.
- XP: por colher (base do crop × estrelas), por **descobrir** mutação nova (primeira vez no Index), por cruzar flor, por regar a planta de outro (pouco, com teto diário).

### 4.4 Qualidade (estrelas)
Rolada **na colheita**: `chance_2 = base2 + nivel × k + bônus do mulch rich`, e do mesmo jeito a de 3 estrelas; um único sorteio por colheita. Multiplicadores do GDD como padrão: 1,0 / 1,5 / 2,5. Tudo no JSON.

### 4.5 Mutações
Cada mutação é uma entrada do arquivo de mutações com: id, nome, `price_multiplier`, visual (nenhum, dourado ou estranho), prioridade de visual, fonte (tempo, evento, proximidade, super crop) e chance.

- **Tempo e eventos:** a cada `tick_interval_seconds` com a planta regada (e madura, conforme o config), cada evento ativo faz uma rolagem. Eventos iniciais: Chuva (clima do jogo; só em planta com céu aberto), Lua Cheia (fase da lua e noite), Onda de Calor (evento próprio do Gardens, sorteado por dia de jogo, com duração). Lista e chances no `events.json` (exemplo do GDD).
- **Super Crop "Gigantesco":** checagem periódica enquanto a planta está madura e regada; chance do config do crop, mais bônus (mulch coarse, nível, ajuda dos vizinhos). O modelo gigante é o do `giant` que já existe.
- **Proximidade:** grade 3x3 em volta da planta madura e regada, checada no mesmo tick agendado, sem varrer o mundo. Três padrões: **grupo** (mesma crop vizinha, chance de "Robusta"), **intercalado** (crop diferente vizinha, chance da mutação **Estranha**, que tinge a planta com a cor global; vale qualquer par de crops diferentes e a receita "trigo com cor de beterraba" do GDD deixa de existir), **coroas** (2, 4 ou 6 plantas compatíveis nos 8 vizinhos, exige nível mínimo). Vem da parte 6 do plano.
- **Cumulativas:** a planta pode ter várias. **[Dono]** O preço multiplica todas. Como isso cresce muito, há um **teto** no preço final (`max_price_multiplier`), padrão **50× o preço base** **[Minha]**; o dono pode tirar o teto.

### 4.6 Mulches
Só em planta com mulch ainda não aplicado; o Gardens ouve o clique direito com o item `cobblemon:<variante>_mulch` e consome 1. A pá retira. Vale até a colheita. **[Minha]** Os ids de item e o comportamento exato conferir na parte 5 contra o jar do Cobblemon 1.8.4 (hoje li no código: 8 variantes, só o efeito de Growth no jogo base é de tempo: metade do tempo de crescimento).

| Mulch | Efeito no Gardens (padrão, tudo no JSON) |
|---|---|
| growth | cresce 2× mais rápido |
| humid | a água dura +50% |
| rich | mais chance de 2 e 3 estrelas |
| loamy | +20% de XP de colheita, só no XP base do crop, com teto **[Dono: menor]** |
| peat | mais chance de mutações por tempo e evento |
| sandy | mais chance de Dourado |
| coarse | mais chance de Gigantesco |
| surprise | sorteia um dos efeitos acima a cada ciclo de checagem |

Sem o Cobblemon instalado, o gancho dos mulches desliga e o resto continua.

### 4.7 Flores e polinização (parte 9)
Fica para o fim. O desenho completo (flor com intervalo, `!`, coleta de pólen por contato, semente da própria flor ou híbrida, gerações até a cor final, murchar depois de N usos) está no GDD; falta a **tabela de cruzamentos** e a arte (ver 11). Tecnicamente: flor é um bloco como as plantas, com a propriedade `polen` (verdadeiro ou falso) que liga o `!`; a tabela é um JSON `cruzamentos.json` com (flor A, flor B, geração) a resultado. Não vai ficar pronto antes de a tabela existir.

## 5. Telas e feedback

O `/jardinagem` é um comando do servidor que manda abrir o menu `ccclient:jardinagem` (mesmo caminho do `OpenMenuPayload` de hoje) e os dados da aba pedida. Usa o tema pedra/madeira/dourado do ccmenu: `Panel`, `Card`, `Tabs`, `CurrencyBar`, `ItemGrid`, `QuantitySelector`, as molduras e os sprites de `skin/`. Quatro abas: **Perfil**, **Index**, **Feira** e **Vender**.

```
┌───────────────────────────────────────────────────────────┐
│  Jardinagem          [Perfil][Index][Feira][Vender]  ◉ 1.250 coins │
├───────────────────────────────────────────────────────────┤
│ PERFIL                                                    │
│  Nível 7  ████████░░░░ 340/500 XP     Plantas 7/10       │
│  Buffs ativos                                             │
│   • +14% chance de 2★    • +6% crescimento                │
│  Próximo nível (8): limite 12 plantas, +2% crescimento    │
└───────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────┐
│ INDEX                          Coleção 38%  [25][50]75 100│
│  Trigo ✔   Cenoura ✔   Batata ?  ...(cards 4 colunas)     │
│   └ Trigo: normal ✔  Gigantesco ✔  Dourado ?  Cor ? ...   │
│  Marco 25%: 500 coins ✔ resgatado   Marco 50%: [Resgatar] │
└───────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────┐
│ FEIRA        renova em 02:41 (para todos)                 │
│  [Trigo]  estoque 8  você 3/5   10 coins  [- 1 +] [Comprar]│
│  [Beterraba] estoque 0  ESGOTADO                          │
└───────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────┐
│ VENDER                                                    │
│  Trigo ★★   Molhado, Dourado     x4   204 coins cada      │
│  [Selecionar tudo]            Total 816   [Vender]        │
└───────────────────────────────────────────────────────────┘
```

A tela é só desenho e pedidos (compra, venda, resgate); o servidor valida tudo de novo. O preço mostrado é o do momento: se mudou, o servidor responde `PRECO_MUDOU` e não cobra (mesmo princípio do ccshop).

Feedback no mundo, no ccclient:
- **Ícone do regador** acima de planta com `agua=seca` (vermelho) ou `baixa` (fraco), até 12 blocos de distância (configurável no cliente). É um renderer lendo o BlockState; não precisa de entidade.
- **Holograma ao olhar:** depois de 0,3 s mirando uma planta, o cliente pede (com limite de taxa) umidade, tempo para crescer, mutações atuais e o dono; o servidor responde e o cliente desenha um painel acima da planta. O mesmo para a flor com `!`.
- **Partículas:** gotas ao regar, brilho de mutação nova, estrelas na colheita de 3★.
- O solo muda de tom (`agua`), como o GDD sugere.

## 6. Economia e integrações

- **Eco:** `Ccecon.api()` depois do `ServerStartingEvent`; moeda `coins`; `Contexto(modOrigem="ccgardens", motivo, chave, autor=MOD)`. Valores `Long` na menor unidade. Toda cobrança e todo pagamento têm chave de idempotência única por pedido (`feira:<período>:<jogador>:<seq>`, `venda:<jogador>:<seq>`). A venda copia o **padrão** de transação do ccshop (diário, falha entre retirar item e pagar vira pendência recuperável) no pacote do Gardens; extrair isso para o CC Core fica como ideia futura.
- **Preço de venda:** `base × estrelas × Π(multiplicador de cada mutação)`, limitado por `max_price_multiplier`, arredondado para baixo, como `Long`.
- **Feira:** estoque global em SavedData, sorteado por **período** (`período = hora_do_relógio / intervalo`) com semente determinística do período, para a renovação ser a mesma para todos e sobreviver a reinício do servidor. Compra: reserva estoque e cota do jogador na thread do servidor, cobra pelo Eco, entrega; erro devolve a reserva. Inventário cheio recusa **antes** de cobrar. O estoque e as cotas por jogador são persistentes.
- **CC Shop:** não compartilha código com o Gardens. O exemplo de categoria "Plantações" do ccshop vende itens do jogo base (`minecraft:wheat_seeds`, trigo, cenoura): ela não conflita com os itens do Gardens, que são outros ids, mas vende colheita vanilla barata ao lado de uma economia que quer valorizar a colheita. **[Dono]** A categoria fica, para as partes vanilla; as colheitas do Gardens só se vendem no `/jardinagem`.
- **Cobblemon:** só mulches (4.6), em dependência opcional.
- **Evento de API:** o Gardens posta `ColheitaEvent` (jogador, crop, estrelas, mutações) no `NeoForge.EVENT_BUS`; permite a qualquer mod futuro reagir sem o Gardens conhecê-lo.

## 7. Arte e assets que já existem

Inventário do repositório hoje:
- 10 plantações com 3 estágios e versão gigante: 40 modelos JSON (cubos e planos), 10 blockstates (`age=0..2`), 10 atlas de 32x32, namespace `crashersgarden`. Gerador: `tools/gerar_plantacoes.py` (Python e Pillow).
- Os modelos **não** trazem `render_type`; sem ele as folhas não ficam transparentes.
- O blockstate de hoje só cobre `age`; as variantes `giant`, `agua`, `visual` ainda não existem.

O que muda no gerador (parte 1 e 2 do plano):
- Parametrizar namespace (`ccclient`) e saída por argumento; **não apagar** a pasta de saída inteira; só os arquivos que ele mesmo gera.
- Acrescentar `"render_type": "minecraft:cutout"` aos modelos.
- Gerar os modelos de estágio final por troca de textura (dourado, estranho com a cor global, gigante; a cor global é um parâmetro do gerador).
- Caminho: a saída vai para `assets/ccclient/` do repositório do ccclient; o Gardens guarda o gerador e a arte-fonte.

Arte nova que o dono ou o Pixellab precisa fornecer: ver 11.

## 8. Configuração

`config/jardinagem/` no servidor (nomes de pasta e arquivos em português, como no GDD):
- `crops/<crop>.json`: preço base, tempo de crescimento, duração da água, `precisa_espaco_acima`, chance e escala do Gigantesco, mutações por vizinho.
- `mutacoes.json`, `events.json`, `niveis.json`, `mulches.json`, `feira.json`, `index.json` (marcos e recompensas), `geral.json` (teto de preço, ajudantes, distância, teto de catch-up).
- Validação: tudo é lido por um leitor que acumula **todos** os erros (não para no primeiro) com caminho do arquivo e campo; um config inválido **não** é aplicado e o último válido continua em uso.
- Comandos: `/jardinagem` (abre), `/jardinagem validar`, `/jardinagem recarregar` (admin), `/jardinagem recontar <jogador>`. Recarregar vale para plantas novas e para o cálculo das existentes (elas guardam só o id do crop e timestamps).

## 9. Dungeons e held items

**[Aberto, fora da v1]** O GDD não pede. A porta fica aberta pelo `ColheitaEvent` (seção 6) e por itens de colheita com `custom_data` legível. Ideias para depois: colheitas de 3★ como ingrediente de poção de dungeon, ou como material de craft de held items. Precisa de decisão do dono sobre onde o jardim entra no resto da rede.

## 10. Rename `ccmenu` para `ccclient` (parte 0)

Tarefa à parte, com o CC Menu como repositório. Lista do que muda:

| Onde | O que muda |
|---|---|
| id do mod e canal de rede | `ccmenu` para `ccclient`. Pacotes `ccmenu.*` viram `ccclient.*`; ids de payload `ccmenu:*` viram `ccclient:*` |
| `gradle.properties`, `settings.gradle`, `build.gradle` | `mod_id`, `mod_group_id`, `archivesName`, `rootProject.name`, nome da publicação; as tarefas `checkClientJar` e `checkServerSafe` têm caminhos fixos (`ccmenu/server/`, `ccmenu/CcMenuMod.class`, `ccmenu/api/`) |
| Artefato Maven | `ccmenu:ccmenu` para `ccclient:ccclient`; publicar de novo no `mavenLocal` |
| Versão | sobe para **0.6.0**; hoje o ccmenu local está em 0.5.1, **com 4 commits sem push**, e o ccshop compila contra a 0.4.0 |
| Recursos | `assets/ccmenu/...` vira `assets/ccclient/...`; chaves de tradução `ccmenu.shop.*` viram `ccclient.shop.*` |
| ccshop | `gradle.properties` (`ccmenu_version`, faixa), `neoforge.mods.toml` (dependência), imports Kotlin, e as configs que citam `ccmenu:textures/...` (por exemplo `categorias/plantacoes.json`) |
| Configs vivas do servidor | quem já tem `config/ccshop` com `ccmenu:` precisa migrar. **[Minha]** O ccshop passa a aceitar o prefixo antigo, reescreve para `ccclient:` e avisa no log por uma versão |
| Repositório | GitHub `ViniciusAle/ccmenu` para `ViniciusAle/ccclient` (o GitHub redireciona o endereço antigo); `git remote set-url` em cada clone |
| Pasta local | `CC MODS\CC Menu` para `CC MODS\CC Client` (mexer com o Gradle e o IDE fechados) |
| Documentação | `CLAUDE.md`, `docs/`, graphify (`graphify update .`), referências nos `CLAUDE.md` do ccshop e do dungeons, nos planos `plano-ccmenu.md` |
| Instâncias de teste | tirar o `ccmenu-*.jar` antigo de `Craftmoba/minecraft/mods`, copiar o `ccclient-0.6.0.jar` e o novo ccshop; o servidor idem |
| Jogadores | quem tem o jar antigo precisa trocar (o id muda, então o mod antigo não é reconhecido) |

**Quando:** antes de qualquer código do Gardens (parte 0), porque os ids de bloco e item nascem no namespace `ccclient`. **Como migrar sem quebrar o CC Shop:** ccclient 0.6.0 e ccshop (versão nova) saem **juntos**; o ccshop sobe a dependência e o prefixo antigo é aceito por um tempo. Teste de aceite: a loja abre, compra e vende como antes.

## 11. O que o dono precisa fornecer

- **Lista final dos 10 crops** (hoje: trigo, centeio, cenoura, chirívia, rabanete, beterraba, batata, morango, mirtilo, oxicoco) e, para cada, preço base, tempo de crescimento e duração da água. Posso sugerir uma tabela de partida na parte 4.
- **Flores** que existem, a **tabela de cruzamentos** (flor A, flor B, geração 1, geração 2, cor final) e a arte.
- **Arte nova:** ícone do regador e item regador; ícone de água (cheio, fraco); ícone `!`; item de semente e item de colheita por crop; a cor global do Estranho e a dourada (o gerador aplica nas 10 plantas; arte à mão por crop só se o resultado ficar feio); gotas, brilho e estrelas; ícones de aba e de mulch na tela; retratos das 4 abas se quiser no estilo dos cards.
- **Eventos:** lista e chances iniciais (Chuva, Lua Cheia, Onda de Calor) e se há eventos próprios de calendário.
- **Recompensas do Index** (25, 50, 75, 100%): coins, itens, comandos de admin (cosméticos).
- **Tabela de níveis e XP** se não gostar da curva padrão.
- Confirmar as escolhas **[Minha]** (lista na seção 12).

## 12. Minhas escolhas, para conferir

1. Id do mod servidor `ccgardens` (provisório); blocos e itens no namespace `ccclient`.
2. Teto de preço padrão: 50× o preço base.
3. Planta offline continua crescendo e secando; **mas** o tempo de servidor desligado não conta (configurável).
4. Loamy: +20% de XP base na colheita, com teto.
5. Ajudantes: nível mínimo 3, hidratação em 2 ou menos, um por planta, bônus de +50% da chance, até a colheita.
6. Ícone da água visível a 12 blocos; holograma só ao olhar.
7. `visual` é uma só propriedade (dourado ou estranho, não os dois juntos); gigantesco combina com qualquer um.
8. Plantas altas exigem espaço livre acima ao plantar.
9. Sem rebrota na v1; sem temporadas na v1.
10. Plantio só em terra arada.
11. Curva de XP padrão `100 × n^1.5`, 20 níveis.
12. O ccshop aceita o prefixo antigo `ccmenu:` por uma versão.

## 13. Riscos

| Risco | Resposta |
|---|---|
| Preço multiplicativo foge do controle | teto configurável; tabela de preços revisada na parte 4 e na 10 |
| Muitas plantas pesam | sem ticker por tick; um tick agendado por planta a cada alguns minutos; limite de plantas por nível; teste de carga na parte 10 |
| Chunk descarregado perde o histórico de eventos | histórico de janelas em SavedData; teto de rolagens no catch-up |
| Contagem de plantas fora do chunk | índice por dono em SavedData, conferido ao carregar |
| 540 estados de bloco | aceitável; o custo real é o número de modelos (8 por crop, gerados) |
| Dependência do ccshop do ccclient | ccclient e ccshop saem juntos; prefixo antigo aceito |
| Exploit de ajuda dos vizinhos com contas falsas | travas da 4.2 e nível mínimo |
| Exploit da Feira | reserva de estoque na thread do servidor, cota por jogador, chave de idempotência por pedido |

## 14. Abordagens consideradas

1. **Bloco real por crop, com propriedades (escolhida):** aproveita os modelos prontos, colisão e proteção; o custo é o registro de blocos num jar que está nos dois lados.
2. **Display Entities:** sem registro de bloco, mas pesa em cliente e servidor, e a escala do GDD já não é preciso. Descartada.
3. **Um bloco só com renderer:** descartada (ver 3.3).
4. **Venda no CC Shop:** pediria preço dinâmico no catálogo e trava um mod no outro. Descartada; a venda é do Gardens.
5. **Estoque da Feira por jogador:** descartada em favor do estoque global com cota por jogador.
