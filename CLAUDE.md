# ccgardens — regras do projeto

Mod de jardinagem e mutações da rede (id `ccgardens`, provisório), só de servidor: plantações, rega, mutações, níveis, Index e Feira. O que o jogador vê (modelos, texturas, partículas, telas) vem do mod cliente da rede (`ccclient`, antigo `ccmenu`; pasta `CC Client`). Specs: `docs/superpowers/specs/`. Planos: `docs/superpowers/plans/`.

## Antes de começar: confira se há atualizações no GitHub

Em toda sessão, **antes de planejar ou mexer em qualquer arquivo**:

1. `git fetch --all --prune` e `git status -sb`.
2. Se a branch está atrás do remoto (`behind`), atualize com `git pull --ff-only`. Se não der para avançar sem conflito, pare e avise o dono: não force nada.
3. Veja o que chegou (`git log --oneline HEAD..origin/main`) e leia os commits novos que toquem na área em que vai trabalhar.
4. Trabalho novo começa numa branch criada a partir da `main` já atualizada. Nunca faça `push --force`.
5. Se o `graphify-out/` mudou na atualização, ele já está em dia: não gere de novo à toa.

## Graphify: consultar antes, manter em dia

O projeto tem um grafo de conhecimento em `graphify-out/`. **Estão no git** só `graph.json` e `GRAPH_REPORT.md`; o resto (`cache/`, `graph.html`, `memory/`) é local e fica fora do git.

**Antes de planejar, decidir o próximo passo ou mexer no código**, consulte o grafo:

1. `graphify-out/GRAPH_REPORT.md`: visão geral (nós centrais, comunidades, ligações entre módulos).
2. `graphify query "<pergunta>"`: onde algo vive e com o que se relaciona.
3. `graphify explain "<nome>"` e `graphify path "<A>" "<B>"`: um elemento e a ligação entre dois.

O grafo aponta onde olhar; a fonte da verdade são os arquivos. Confirme no código antes de afirmar algo. Para saber o que já foi decidido e o que falta, leia também `docs/superpowers/specs/` e `docs/superpowers/plans/`.

- Depois de mudar código: `graphify update .` (só análise estrutural, sem custo de modelo) e **inclua `graph.json` e `GRAPH_REPORT.md` no commit**.
- Depois de mudar specs, planos ou imagens: `/graphify . --update`.
- Conflito em `graphify-out/graph.json` depois de um merge: não resolva à mão. Rode `graphify update .` e faça `git add graphify-out/graph.json graphify-out/GRAPH_REPORT.md`.
- Uma vez por clone: `git config merge.graphify.driver "graphify merge-driver %O %A %B"` (o `.gitattributes` já aponta o `graph.json` para esse driver) e instale o graphify (`uv tool install graphifyy`, depois `graphify install`).

## Regras do ccgardens

- Só servidor: o jogador não instala o ccgardens. Modelos, texturas, partículas e telas ficam no mod cliente da rede.
- O cliente nunca é confiável: plantar, regar, colher, comprar na Feira e resgatar recompensa são sempre revalidados no servidor.
- Tempo é sempre calculado por timestamp (agora menos o último), nunca por contagem de ticks, para valer com chunk descarregado.
- Dinheiro só pela API do mod de economia (`ccecon.api`), com chave de idempotência.
- Tudo configurável por JSON; `/jardinagem validar` (admin) precisa passar sem erros antes de entregar uma config.
- O protocolo com o mod cliente muda junto com a versão dos dois mods.

## Como desenvolvemos (fluxo e skills)

Trabalhamos com o Claude Code e o plugin de skills `superpowers`. Use as skills pelo nome:

- `superpowers:brainstorming`: antes de qualquer funcionalidade nova; sai uma spec em `docs/superpowers/specs/AAAA-MM-DD-<tema>-design.md`.
- `superpowers:writing-plans`: transforma a spec em plano em `docs/superpowers/plans/`, em partes pequenas.
- `superpowers:test-driven-development`: nenhum código de produção sem um teste que falhou antes.
- `superpowers:systematic-debugging`: para bug ou teste que falha, antes de propor correção.
- `superpowers:verification-before-completion`: só diga que está pronto depois de rodar o build e ler a saída.
- `superpowers:requesting-code-review`: revisão da branch antes de pedir o merge.

Regras do grupo:

- Uma branch por parte do plano; nada de commit direto na `main`.
- Commits pequenos, com mensagem curta no imperativo, terminando com `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` quando o Claude escreveu o código.
- Nenhum merge na `main` sem aprovação do dono do projeto.
- Arquivos do repositório usam CRLF. Não versione `libs/`, `run-server/`, `logs/`, `build/`, jars (exceto `gradle-wrapper.jar`), `eula.txt`, senhas ou tokens.
- Não aceite o EULA da Mojang por outra pessoa: o `eula.txt` do servidor de teste é de cada um e não vai para o git.
- Resposta e documentação em português.

## Jar novo vai para a instância de teste

Sempre que um build que passou nos testes gerar jar novo (`build/libs/ccgardens-<versão>.jar`), copie para a pasta `mods` da sua instância de teste. O dono usa `%APPDATA%\PrismLauncher\instances\Craftmoba\minecraft\mods`.

- Se a versão mudou, tire da pasta os jars antigos desses mods; não mexa nos outros jars.
- Não copie jar de build que falhou nos testes.
- Em jogo, cliente e servidor precisam estar na mesma versão do mod: o canal de rede usa a versão.
