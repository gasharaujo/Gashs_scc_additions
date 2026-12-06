# Gash's SCC Additions

Addon de Gasharaujo para usar com [Gash's Super Pylons](https://github.com/gasharaujo/gash_super_pylons) e [Super Cool Calculator](https://www.curseforge.com/minecraft/mc-mods/scc-super-cool-calculator).

## Instalação

| Minecraft | Loader | Java |
| --- | --- | --- |
| 1.21.1 | NeoForge 21.1.267 ou posterior | 21 |
| 26.1.2 | NeoForge 26.1.2.109 ou posterior | 25 |

Baixe o JAR correspondente à sua versão na [página de releases](https://github.com/Gasharaujo/Gashs_scc_additions/releases). Instale o addon no cliente e no servidor para usar receitas personalizadas com tags e gases em multiplayer.

SCC, JEI, Mekanism e Super Pylons são integrações opcionais. As receitas personalizadas precisam do SCC 1.6.5 ou posterior. Os pedidos pelo visualizador usam JEI. As entradas de gás aparecem quando o SCC consegue acessar a API química do Mekanism.

## Como usar

- **Pedir líquidos no JEI.** Com o terminal do SCC aberto, segure **Ctrl** e clique com o botão esquerdo no líquido que deseja pedir. O atalho funciona também na visualização de receitas que foi aberta a partir do terminal. A janela de pedidos usa as mesmas receitas que o terminal do SCC, inclusive transformações de líquidos quando disponíveis.
- **Pedir gases.** Use o mesmo atalho no gás, ou abra o pedido pelo terminal do SCC. A rede precisa de uma receita e de um Processing Calculator ligado à máquina adequada.
- **Configurar gases em uma receita personalizada.** Os dois slots de entrada de gás ficam ao lado dos slots de líquidos. Clique para escolher um gás, use um tanque preenchido no cursor ou arraste o gás do JEI. O botão de transferência de receita do JEI também importa gases. Para produzir um gás, coloque-o no slot principal de saída. Use a roda ou o clique do meio para informar a quantidade em mB.
- **Usar tags de itens.** Preencha um slot de entrada com um item e use **Ctrl + clique do meio** para alternar entre as tags desse item e a seleção exata. A rede pode usar qualquer item que pertença à tag. A transferência do JEI preserva a tag quando ela está disponível no slot da receita.

## Armazenamento do SCC

O Item Storage abre outro slot para a mesma variante do item ao chegar a 2.147.483.647 unidades no slot atual. O Chemical Storage também passa para outro tanque disponível quando atinge a capacidade do tanque atual. A expansão respeita a capacidade configurada de cada nível e o descarte por tipo. O armazenamento de líquidos usa o mesmo comportamento com os tanques do SCC.

## Compilação

Em cada diretório de versão, execute `gradlew.bat build` com o JDK da tabela. Os JARs são gerados em `build/libs`. Para compilar usando os JARs locais do SCC e do JEI, passe `-PsccJar=<caminho>` e `-PjeiJar=<caminho>`.

As sondas em `tests/` rodam como mods de verificação separados. Compile `SccRecipeProbe.java` junto com `SccStorageChecks.java` para o servidor. Compile `SccClientProbe.java` separadamente para o cliente. Use o classpath da versão, o addon e o SCC, com a API do JEI na sonda de cliente. As sondas verificam receitas, interface e armazenamento.
