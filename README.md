# Pixel Goo

Mod para Minecraft **1.21.1 NeoForge** (Java 21). Você vira uma gosma feita de cubinhos/pixels.

## Como usar
| Tecla / comando | O que faz |
|---|---|
| **G** (ou `/goo`) | Vira gosma / volta ao normal |
| **V** | Impulso: lança a gosma pra frente (recarga de ~1,25 s) |
| **B** (ou `/pixelskin`) | Mantém sua skin normal com pixels texturizados se soltando ao redor |
| **W contra uma parede** | Escala a parede (**Shift** gruda e segura) |
| Cair de altura | Quica como gelatina (segure **Shift** pra não quicar) |

As teclas podem ser trocadas em Opções > Controles > Pixel Goo.

## Habilidades da gosma
- **Passagem pela cerca:** fora da cerca, a gosma mantém tamanho e hitbox normais. Ao se aproximar de uma cerca, a hitbox e a malha se comprimem temporariamente para passar por baixo da travessa inferior e entre os postes; ao sair, recuperam o tamanho normal. Não usa no-clip e continua colidindo com postes e blocos sólidos.
- **Pulo mais alto** e **sem dano de queda**, com quique.
- **Escalar paredes**, **impulso** e **rastro de gosminha**.
- **Recomposição:** regenera meio coração a cada 3 s; ao desfazer a forma, só volta se houver espaço pro corpo inteiro.
- **Física/efeitos:** quique processado no servidor, squash & stretch visual, partículas de gosma no chão ao aterrissar e malha otimizada que desenha apenas as faces visíveis dos voxels.
- **Modo skin pixelada:** sua skin vanilla permanece e recebe fragmentos de pixels texturizados que se desprendem ao redor. Os dois modos são separados e sincronizados no multiplayer.

## Compilar / rodar
1. Instale Java 21 e abra a pasta no IntelliJ IDEA (ou Eclipse) com suporte a Gradle.
2. Aguarde o Gradle baixar as dependências (primeira vez demora).
3. Rodar no jogo: tarefa Gradle `runClient`. Gerar o `.jar`: tarefa `build` (sai em `build/libs/`).
   Pelo terminal, se tiver Gradle: `gradle runClient` / `gradle build`.
4. Coloque o `.jar` na pasta `mods` de um Minecraft 1.21.1 com NeoForge 21.1.x **e a GeckoLib 4.9.2** (obrigatória).

## Limitações conhecidas
- Em servidor dedicado, escalar parede por mais de ~4 s pode ser barrado pelo anti-fly do vanilla
  (`allow-flight=true` no `server.properties` resolve).
- Na forma de gosma, nome flutuante e armadura não aparecem porque o modelo humano é substituído. O modo skin pixelada mantém o modelo e a skin vanilla.
- O estado de gosma não persiste ao sair do mundo (você volta humano ao relogar).

## Gerar o .jar sem instalar nada (GitHub)
1. Crie um repositório no GitHub e envie o conteúdo desta pasta (incluindo `.github`).
2. Vá na aba **Actions**, abra o workflow **build** e espere terminar.
3. Baixe o artefato **PixelGoo-jar** no fim da página: é o `.jar` do mod.
