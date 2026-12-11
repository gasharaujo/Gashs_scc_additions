# Gash's SCC Additions

Addon de Gasharaujo para usar com [Gash's Super Pylons](https://github.com/gasharaujo/gash_super_pylons) e [Super Cool Calculator](https://www.curseforge.com/minecraft/mc-mods/scc-super-cool-calculator).

## Instalação

| Minecraft | Loader | Java |
| --- | --- | --- |
| 1.21.1 | NeoForge 21.1.267 ou posterior | 21 |
| 26.1.2 | NeoForge 26.1.2.109 ou posterior | 25 |

Baixe o JAR correspondente à sua versão na [página de releases](https://github.com/Gasharaujo/Gashs_scc_additions/releases). Instale o addon no cliente e no servidor para usar receitas personalizadas com tags e gases em multiplayer.

SCC, JEI, EMI, Curios, Mekanism e Super Pylons são integrações opcionais. Os recursos do SCC usam a versão 1.6.5 ou posterior. As entradas de gás aparecem quando o SCC consegue acessar a API química do Mekanism.

## Como usar

- **Usar o terminal wireless pelo JEI ou EMI.** Vincule um terminal wireless do SCC e leve-o no inventário ou em um slot do Curios. Em uma tela de inventário, use **Shift + clique esquerdo** sobre um item da lista ou dos favoritos para retirar até uma pilha, ou **Shift + clique direito** para retirar uma unidade. Se não houver estoque livre, o atalho abre a janela de pedido do SCC. Use **Ctrl + clique do meio** para abrir a janela de pedido diretamente.
- **Configurar o atalho de retirada.** Abra o menu do SCC com **F7**. Em **Modificadores da retirada wireless**, marque qualquer combinação de **Shift**, **Ctrl** e **Alt**. Segure exatamente as teclas marcadas ao clicar. Com as três caixas desmarcadas, o clique sozinho retira o item.
- **Ver o estoque SCC.** A quantidade armazenada aparece nos ícones da lista e dos favoritos enquanto o terminal tem acesso à rede. Em multiplayer, instale o addon no cliente e no servidor. No Minecraft 26.1.2, use o [EMI Port Forward](https://www.curseforge.com/minecraft/mc-mods/pf-emi/files/9587229) para a integração com EMI.

- **Pedir líquidos no JEI.** Com o terminal do SCC aberto, segure **Ctrl** e clique com o botão esquerdo no líquido que deseja pedir. O atalho funciona também na visualização de receitas que foi aberta a partir do terminal. A janela de pedidos usa as mesmas receitas que o terminal do SCC, inclusive transformações de líquidos quando disponíveis.
- **Pedir gases.** Use o mesmo atalho no gás, ou abra o pedido pelo terminal do SCC. A rede precisa de uma receita e de um Processing Calculator ligado à máquina adequada.
- **Configurar gases em uma receita personalizada.** Os dois slots de entrada de gás ficam ao lado dos slots de líquidos. Clique para escolher um gás, use um tanque preenchido no cursor ou arraste o gás do JEI. O botão de transferência de receita do JEI também importa gases. Para produzir um gás, coloque-o no slot principal de saída. Use a roda ou o clique do meio para informar a quantidade em mB.
- **Usar tags de itens.** Preencha um slot de entrada com um item e use **Ctrl + clique do meio** para alternar entre as tags desse item e a seleção exata. A rede pode usar qualquer item que pertença à tag. A transferência do JEI preserva a tag quando ela está disponível no slot da receita.

## Armazenamento do SCC

O Item Storage abre outro slot para a mesma variante do item ao chegar a 2.147.483.647 unidades no slot atual. O Chemical Storage também passa para outro tanque disponível quando atinge a capacidade do tanque atual. A expansão respeita a capacidade configurada de cada nível e o descarte por tipo. O armazenamento de líquidos usa o mesmo comportamento com os tanques do SCC.

## Compilação

Em cada diretório de versão, execute `gradlew.bat build` com o JDK da tabela. Os JARs são gerados em `build/libs`. Para usar JARs locais durante a compilação, passe `-PsccJar=<caminho>`, `-PjeiJar=<caminho>` ou `-PemiJar=<caminho>`.

As sondas em `tests/` rodam como mods de verificação separados. Compile `SccRecipeProbe.java` junto com `SccStorageChecks.java` para o servidor. Compile `SccClientProbe.java` separadamente para testar o editor e a integração com JEI. A sonda `SccWirelessProbe.java` usa o classpath da versão, o addon, SCC, JEI, EMI e Curios na compilação. Rode-a em um mundo descartável com SCC, Curios e um visualizador por vez para testar a lista, os favoritos, a contagem de estoque, a retirada e a janela de pedido.
