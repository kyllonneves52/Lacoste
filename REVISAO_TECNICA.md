LACOSTE AUTO — REVISÃO TÉCNICA

Base: Lacoste.zip original + logs_137152146364.zip

Correções aplicadas nesta revisão:
- Removidos métodos getter duplicados reportados pelo javac em ScreenNode, UssdPopup, UssdStep e SmsHttpResult.
- Removido getter duplicado de Capture em UssdAccessibilityService.
- Removidas referências a pacotes internos React Native que não fazem parte da API pública/disponível do projeto.
- Substituídos símbolos de bibliotecas ausentes usados apenas como constantes por valores equivalentes.
- Corrigidos tipos Iterator<T> inválidos provenientes de código Java descompilado.
- Corrigidas referências a classes sintéticas de lambdas inexistentes para Runnable.
- Corrigida referência ao BuildConfig do módulo/app em UssdModalRecognizer.
- Corrigida inferência de coleções Set<String> e listas de Strings.
- Corrigido acesso à instância do serviço de acessibilidade.
- Reescrito o método HTTP request de UssdRemoteAgent usando OutputStream/BufferedReader corretamente, com fecho de streams e desconexão.
- Corrigidas chamadas Kotlin substringAfterLast$default não acessíveis como API Java.

Limitação de validação:
A compilação Android integral não foi executada neste ambiente: a instalação das dependências npm expirou por timeout e o ambiente não dispõe de uma instalação Android SDK/Gradle equivalente ao GitHub Actions. Por isso, este ZIP contém correções aplicadas aos erros observados e revisão estática, mas não é certificado como BUILD SUCCESSFUL. É necessário executar o workflow Android para confirmar eventuais erros seguintes que estavam ocultos pelo limite de 100 erros do javac.
