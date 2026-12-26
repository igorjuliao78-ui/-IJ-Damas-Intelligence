# IJ Damas Intelligence

Aplicativo Android nativo para auxiliar partidas no Quick Checkers.

## Configuração inicial
- Tabuleiro 8×8.
- Peças do usuário: verdes com bandeira do Brasil, sempre na parte inferior.
- Adversário: peças laranjas, na parte superior.
- Android nativo com Kotlin.

## Estado atual
Este commit cria a estrutura inicial do aplicativo e uma tela com atalhos para solicitar as permissões de captura de tela e janela flutuante.

**Ainda não é uma versão funcional de análise de partidas.** Faltam o serviço MediaProjection em primeiro plano, o reconhecimento visual das casas e peças, a validação das regras exatas usadas no Quick Checkers e o motor de análise de jogadas. Não instale como versão final.

## Compilação
Abra o projeto no Android Studio com JDK 17 e compile o módulo `app` usando `assembleDebug`.

## Permissões
A captura de tela exige consentimento explícito do Android via MediaProjection. A janela flutuante exige autorização do usuário nas configurações do Android.
