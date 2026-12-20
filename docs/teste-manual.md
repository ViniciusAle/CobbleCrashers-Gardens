# ccgardens: roteiro de teste manual

Pré-requisitos: ccclient e ccgardens na mesma versão (cliente e servidor), ccecon e uma enxada. Apague os JSON de `config/jardinagem/` para testar os valores de exemplo. Admin: use `/jardinagem validar` primeiro.

## 1. Núcleo e rega (partes 1 a 3)
1. Com a enxada na outra mão, use a semente em terra arada: a planta nasce e aparece a gota de água.
2. Regue com a lata: a gota some e a planta cresce. Planta madura: clique com a enxada, recebe a colheita e XP.
3. Plante até o limite do nível: o jogo recusa a próxima. Suba de nível e o limite aumenta.
4. Desligue o servidor no meio do crescimento e religue: o tempo desligado não conta.
5. Quebrar planta de outro jogador é recusado.

## 2. Venda e perfil (parte 4)
1. `/jardinagem`: abas Perfil, Index, Feira, Vender, Tutorial.
2. Venda colheitas: o saldo sobe; mutações e estrelas mudam o preço. Em Vender, o preço mostrado é o que se paga.
3. Derrube o servidor logo depois de clicar em vender: ao voltar, o pagamento acontece uma vez só.

## 3. Mutações, eventos e mulches (partes 5 e 6)
1. `/jardinagem mutacoes chance 20` e colha várias plantas: aparecem Dourado e Gigantesco (gigante maior que o normal).
2. `/jardinagem evento forcar rain` (e os outros ids): o HUD no canto superior esquerdo mostra o evento e a contagem; ao acabar, some. Rode `evento status`.
3. Mulch do tipo growth acelera o crescimento; a pá retira o mulch.
4. Proximidade: plantas em grupo, intercalado e coroa dão Robusta, Estranha e Coroada; Estranha fica roxa.

## 4. Index (parte 7)
1. Colha uma planta nova: aviso de descoberta e XP. A aba Index mostra a grade e a barra.
2. `/jardinagem index descobrir <você>` e resgate os marcos: coins pelo Eco, itens no inventário. Clicar duas vezes não paga duas vezes.

## 5. Feira (parte 8)
1. A aba Feira mostra as ofertas, o estoque e "Renova em mm:ss". Compre: sementes entram no inventário e o saldo cai.
2. Dois jogadores disputam o último item: só um compra, o outro vê Esgotado.
3. Inventário cheio: a compra é recusada **antes** de cobrar.
4. Reinicie o servidor no meio do período: a mesma vitrine volta.

## 6. Flores (parte 9)
1. Compre as 3 flores base na Feira. Quando maduras, aparece o `!` amarelo.
2. Mão vazia na flor: coleta o pólen. Mão vazia em outra espécie que cruze: polinização (+XP).
3. Colha com a enxada: sai a semente da própria flor ou a híbrida (8%; 2% na geração 2). Baixe `hybrid_chance` para testar rápido.
4. Cruze até a flor arco-íris. Depois do número de coletas, a flor murcha.

## 7. Config e desempenho (parte 10)
1. Estrague um JSON de propósito: `/jardinagem validar` lista o erro e `recarregar` não aplica nada.
2. Conserte e use `recarregar`: os novos valores valem sem reiniciar.
3. Com muitas plantas (até 2.000), rode `/jardinagem desempenho` por alguns minutos: a média da varredura deve ficar bem abaixo de 10 ms.
