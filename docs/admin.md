# ccgardens: guia do admin

O ccgardens é só do servidor. O jogador precisa do mod cliente da rede (`ccclient`), e os dois têm de estar na **mesma versão** (o canal de rede usa a versão). Dinheiro vai pelo mod de economia (`ccecon`).

## Arquivos de configuração

Ficam em `config/jardinagem/`. O mod cria os que faltam com valores de exemplo e **nunca sobrescreve** o que você editou. Para voltar ao exemplo, apague o arquivo e reinicie.

| Arquivo | O que controla |
|---|---|
| `geral.json` | moeda de venda, teto de preço, limites gerais |
| `niveis.json` | XP por nível, limite de plantas, chance de estrelas |
| `crops/<planta>.json` | tempo de crescimento, água, preço base, XP (as 10 plantas e as 56 flores) |
| `eventos.json` | eventos naturais: chance, duração e intervalo de checagem (`event_check_minutes`) |
| `mutacoes.json` | mutações: fonte (tempo, evento, proximidade), chance, multiplicador de preço |
| `mulches.json` | efeito de cada mulch |
| `index.json` | marcos do Index (25/50/75/100%) e recompensas (coins, itens, comandos) |
| `feira.json` | intervalo, vagas e o pool da Feira (peso, preço, estoque, cota) |
| `cruzamentos.json` | flores: intervalo de pólen, usos, chance de híbrida e a tabela de cruzamentos |

Ids de plantas e de eventos existem no ccclient: um novo crop pede uma versão nova do ccclient.

## Comandos (`/jardinagem`)

Jogadores: `/jardinagem` (abre a tela) e `/jardinagem perfil`. Os de admin exigem permissão 2.

| Comando | Para que serve |
|---|---|
| `validar` | confere todos os JSON **sem aplicar**; lista todos os erros juntos |
| `recarregar` | relê tudo e aplica **só se não houver nenhum erro**; com erro a config anterior continua valendo |
| `desempenho` | custo da varredura de cada segundo (plantas ativas, média e máximo em ms) |
| `recontar <jogador>` | refaz a contagem de plantas do jogador |
| `xp dar <jogador> <n>` | dá XP |
| `mutacoes chance <mult> [min]` / `status` / `resetar` | multiplica a chance das mutações (teste) |
| `evento forcar <id> [min]` / `parar <id\|todos>` / `status` | liga e desliga eventos (teste); ids vêm do `eventos.json` |
| `index descobrir <jogador>` / `resetar <jogador>` | preenche ou zera o Index (teste) |

Rode `/jardinagem validar` e confira que não há erro antes de entregar uma config.

## O que `recarregar` NÃO muda

A moeda de venda (`geral.json`) só vale depois de **reiniciar** o servidor. A vitrine da Feira do período atual continua até renovar. Plantas de um crop desligado ficam inertes (não somem) e voltam ao reativar.

## Segurança e robustez (resumo)

- O cliente nunca é confiável: plantar, regar, colher, comprar na Feira, vender e resgatar marco são revalidados no servidor, com limite de pedidos por jogador.
- Tempo é sempre por timestamp: chunk descarregado ou servidor desligado não quebram o crescimento (o tempo com o servidor desligado não conta). Um chunk parado conta no máximo 7 dias.
- Dinheiro só pela API do ccecon com chave de idempotência. Vendas, compras da Feira e resgates ficam num diário e se recuperam depois de uma queda sem cobrar nem pagar duas vezes.
- Eventos ativos e o pólen que o jogador carrega ficam só na memória: reiniciar o servidor zera.

## Servidor que já rodou (0.22.0)

Os `crops/<flor>.json` novos são criados sozinhos, mas `cruzamentos.json` não é sobrescrito. Para ter as cores, apague `config/jardinagem/cruzamentos.json` (ou junte à mão as entradas novas) e rode `/jardinagem validar`. Quem editou esse arquivo deve guardar uma cópia antes.
