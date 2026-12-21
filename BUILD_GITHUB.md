# LACOSTE AUTO — compilação Android corrigida

## Correção do erro “Unable to load script”

O workflow anterior compilava `assembleDebug`. Uma APK Debug de React Native/Expo
normalmente espera que o Metro esteja disponível em `localhost:8081`; instalada
fora do ambiente de desenvolvimento, mostra o ecrã vermelho da imagem.

O workflow atualizado compila `assembleRelease`. A variante Release gera e
empacota o bundle JavaScript/Hermes dentro do APK, por isso não precisa de Metro,
USB, Wi-Fi nem computador para abrir.

## Redução do tamanho

A compilação está limitada a `arm64-v8a`, ativa a otimização ProGuard/R8 e a
remoção de recursos não utilizados. Isto reduz bastante o tamanho em comparação
com uma APK Debug universal que inclui bibliotecas de várias arquiteturas.
A APK resultante destina-se a Android ARM de 64 bits. Não instalar em aparelhos
que só suportam ARM de 32 bits.

## Como compilar

1. Coloca o conteúdo desta pasta na raiz do repositório GitHub (a pasta
   `LacosteAutoTransfer` deve ficar diretamente na raiz).
2. Abre **Actions → Build LACOSTE AUTO - Release APK → Run workflow**.
3. Espera que todas as etapas fiquem verdes.
4. Em **Artifacts**, descarrega `LACOSTE-AUTO-RELEASE-arm64`.
5. Extrai o ZIP do artifact e instala `app-release.apk`.

O workflow verifica se o APK contém o bundle JS e a biblioteca Hermes antes de
publicar o artifact. Se essa verificação falhar, a compilação termina como erro
em vez de entregar uma APK que abre no Metro e falha no telemóvel.

## Nota de validação

A correção do workflow e das configurações foi aplicada ao código-fonte. A
compilação final deve ser executada no GitHub Actions, que descarrega as
dependências Expo/Android. Não afirmo que uma APK foi compilada ou testada neste
ambiente.
