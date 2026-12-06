# Gash's SCC Additions

Addon de Gasharaujo para usar com [Gash's Super Pylons](https://github.com/gasharaujo/gash_super_pylons) e [Super Cool Calculator](https://www.curseforge.com/minecraft/mc-mods/scc-super-cool-calculator).

## InstalaÃ§Ã£o

| Minecraft | Loader | Java |
| --- | --- | --- |
| 1.21.1 | NeoForge 21.1.267 ou posterior | 21 |
| 26.1.2 | NeoForge 26.1.2.109 ou posterior | 25 |

Baixe o JAR correspondente Ã  sua versÃ£o na [pÃ¡gina de releases](https://github.com/Gasharaujo/Gashs_scc_additions/releases). Instale o addon no cliente e no servidor para usar receitas personalizadas com tags e gases em multiplayer.

SCC, JEI, Mekanism e Super Pylons sÃ£o integraÃ§Ãµes opcionais. As receitas personalizadas precisam do SCC 1.6.5 ou posterior. Os pedidos pelo visualizador usam JEI. As entradas de gÃ¡s aparecem quando o SCC consegue acessar a API quÃ­mica do Mekanism.

## Como usar

- **Pedir lÃ­quidos no JEI.** Com o terminal do SCC aberto, segure **Ctrl** e clique com o botÃ£o esquerdo no lÃ­quido que deseja pedir. O atalho funciona tambÃ©m na visualizaÃ§Ã£o de receitas que foi aberta a partir do terminal. A janela de pedidos usa as mesmas receitas que o terminal do SCC, inclusive transformaÃ§Ãµes de lÃ­quidos quando disponÃ­veis.
- **Pedir gases.** Use o mesmo atalho no gÃ¡s, ou abra o pedido pelo terminal do SCC. A rede precisa de uma receita e de um Processing Calculator ligado Ã  mÃ¡quina adequada.
- **Configurar gases em uma receita personalizada.** Os dois slots de entrada de gÃ¡s ficam ao lado dos slots de lÃ­quidos. Clique para escolher um gÃ¡s, use um tanque preenchido no cursor ou arraste o gÃ¡s do JEI. O botÃ£o de transferÃªncia de receita do JEI tambÃ©m importa gases. Para produzir um gÃ¡s, coloque-o no slot principal de saÃ­da. Use a roda ou o clique do meio para informar a quantidade em mB.
- **Usar tags de itens.** Preencha um slot de entrada com um item e use **Ctrl + clique do meio** para alternar entre as tags desse item e a seleÃ§Ã£o exata. A rede pode usar qualquer item que pertenÃ§a Ã  tag. A transferÃªncia do JEI preserva a tag quando ela estÃ¡ disponÃ­vel no slot da receita.

## CompilaÃ§Ã£o

Em cada diretÃ³rio de versÃ£o, execute `gradlew.bat build` com o JDK da tabela. Os JARs sÃ£o gerados em `build/libs`. Para compilar usando os JARs locais do SCC e do JEI, passe `-PsccJar=<caminho>` e `-PjeiJar=<caminho>`.

Os arquivos Java em `tests/` sÃ£o sondas para carregar como mods separados em um cliente ou servidor de teste. Compile-os com o classpath da versÃ£o, incluindo o addon, o SCC e, para a sonda de cliente, a API do JEI. Eles exercitam a persistÃªncia do padrÃ£o, o plano com tags, a inserÃ§Ã£o quÃ­mica e a integraÃ§Ã£o da interface.
