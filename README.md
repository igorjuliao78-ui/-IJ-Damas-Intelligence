# IJ Damas Intelligence

Aplicativo Android nativo para analisar posições do Quick Checkers.

## Regras e orientação

- Tabuleiro 8×8, com 12 peças por lado.
- Peças verdes com bandeira do Brasil: jogador, sempre na parte inferior.
- Peças laranjas: adversário, na parte superior.
- Motor atual: **Damas Brasileiras** (captura obrigatória, lei da maioria, captura para frente e para trás com pedras e dama voadora).
- A página do Quick Checkers informa suporte a Damas Brasileiras e Americanas, entre outras variantes.

## Funcionalidades já implementadas no código

- Tabuleiro interativo 8×8.
- Posição inicial e edição manual da posição (toque longo alterna casa vazia/peça verde/laranja/damas).
- Geração de jogadas legais para as regras brasileiras.
- Busca de melhor jogada com minimax e poda alfa-beta.
- Classificação de até três alternativas legais.
- Previsão da melhor resposta adversária para cada alternativa.
- Notação de casas em coordenadas (A1–H8).
- Destaque visual do caminho recomendado.
- Serviço de janela flutuante para exibir a recomendação sobre outro aplicativo (após autorização Android).
- Workflow do GitHub Actions para compilar APK debug e publicar como artefato de build.

## O que ainda falta para a versão completa

- Validação do reconhecimento em capturas reais do Quick Checkers, incluindo diferentes skins, efeitos e fases avançadas.
- Ajuste de desempenho da busca e do reconhecimento em aparelhos Android de entrada.
- Testes extensivos das regras brasileiras e teste de instalação/uso em aparelho Android real.
- Desenho de setas diretamente sobre o tabuleiro capturado e painel de análise com alternativas.

**Estado:** versão de desenvolvimento. O código já contém captura de tela via MediaProjection, reconhecimento experimental do tabuleiro, análise automática e exibição de até três alternativas com respostas prováveis. O reconhecimento e a precisão das sugestões ainda precisam ser validados em partidas reais no aparelho. Não considerar o app como versão final até essa validação.

## Compilação

O workflow em `.github/workflows/android-apk.yml` executa `:app:assembleDebug` com JDK 17 e Gradle 8.9. O APK é disponibilizado como artefato do GitHub Actions quando a compilação termina com sucesso.

## Permissões

A janela flutuante exige autorização do usuário em Configurações do Android. A captura de tela, quando implementada, exigirá consentimento explícito do Android via MediaProjection.

## Referências

- Quick Checkers / GamoVation: https://play.google.com/store/apps/details?id=com.gamovation.quickcheckers
- Regras oficiais brasileiras (CBJD): https://midiasstoragesec.blob.core.windows.net/001/2019/04/cbjd-regras-damas-010113.pdf
