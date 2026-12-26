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
- Destaque visual do caminho recomendado.
- Serviço de janela flutuante para exibir a recomendação sobre outro aplicativo (após autorização Android).
- Workflow do GitHub Actions para compilar APK debug e publicar como artefato de build.

## O que ainda falta para a versão completa

- Captura automática da tela do Quick Checkers via MediaProjection.
- Calibração e reconhecimento automático das casas/peças (incluindo skins e efeitos visuais).
- Validação do reconhecimento em capturas reais do jogo e testes extensivos do motor.
- Teste de instalação e uso em aparelho Android real.

**Estado:** versão de desenvolvimento. A análise manual do tabuleiro está implementada no código; a leitura automática do jogo ainda não está pronta. Não considerar o app como versão final até a validação em aparelho.

## Compilação

O workflow em `.github/workflows/android-apk.yml` executa `:app:assembleDebug` com JDK 17 e Gradle 8.9. O APK é disponibilizado como artefato do GitHub Actions quando a compilação termina com sucesso.

## Permissões

A janela flutuante exige autorização do usuário em Configurações do Android. A captura de tela, quando implementada, exigirá consentimento explícito do Android via MediaProjection.

## Referências

- Quick Checkers / GamoVation: https://play.google.com/store/apps/details?id=com.gamovation.quickcheckers
- Regras oficiais brasileiras (CBJD): https://midiasstoragesec.blob.core.windows.net/001/2019/04/cbjd-regras-damas-010113.pdf
