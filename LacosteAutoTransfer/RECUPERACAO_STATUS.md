# VENDA AUTO 0.9.1 — recuperação e reconstrução

## Proveniência
Este projeto foi montado a partir de `a.zip`, fornecido pelo utilizador. O ZIP continha 47 ficheiros `.java` descompilados, `index.android.bundle` Hermes bytecode v96, `app.config`, um AndroidManifest XML decodificado e relatórios. Não continha o repositório original, package-lock/yarn.lock, Gradle wrapper, plugin original, árvore `app/` nem recursos Android completos.

## O que foi recuperado diretamente
- 47 fontes Java descompiladas, preservadas sem reescrever, no módulo `modules/mozussd`.
- Bundle Hermes original, preservado em `assets/index.android.bundle.hermes` (1,795,704 bytes; bytecode v96, não JavaScript legível).
- `app.config` original arquivado em `recovery/evidence`.
- AndroidManifest decodificado arquivado em `recovery/evidence`.
- Relatório de recuperação original arquivado em `recovery/evidence`.
- Nome, slug, versão, package name, versionCode, SDK Expo e permissões observados no app.config/manifest.

## O que foi reconstruído (não recuperado do original)
- `package.json`: dependências aproximadas compatíveis com Expo SDK 54; não é o package.json original e não há lockfile original.
- `plugins/withMozUssdAndroid.js`: plugin novo, reconstruído a partir dos componentes declarados no Manifest.
- `modules/mozussd/expo-module.config.json` e `build.gradle`: configuração local reconstruída para tentar registar o módulo nativo.
- XML de acessibilidade: configuração reconstruída; o XML binário original não foi extraído.
- Rotas `app/`: navegação mínima reconstruída com base em rótulos/strings identificados; não corresponde à navegação original e os ecrãs são pontos de integração, não funcionalidades completas.

## Estado dos seis itens solicitados
| Item | Estado real | Importância |
|---|---|---|
| JavaScript legível | Não recuperado; bytecode Hermes v96 preservado | Muito alta para restaurar a UI e lógica JS original |
| package.json original | Não encontrado; criado package.json aproximado | Alta para reproduzir versões e dependências exatas |
| Projeto Gradle completo | Não encontrado; módulo Gradle local reconstruído | Alta para compilar e validar código nativo |
| withMozUssdAndroid.js original | Não encontrado; plugin reconstruído | Alta porque injeta componentes e configurações Android |
| Recursos XML completos | Não recuperados; Manifest decodificado e XML de acessibilidade reconstruído | Alta para serviços, temas e recursos Android |
| Navegação original | Não recuperada; rotas básicas reconstruídas | Muito alta para restaurar a experiência original |

## Limitações e riscos
- Não foi possível descompilar o bundle Hermes v96 neste ambiente; extração de strings não reconstrói módulos, JSX nem lógica executável.
- Fontes Java são saída de decompilador, podem conter artefactos e não têm compilação confirmada.
- O `package.json` e o plugin são inferidos/reconstruídos, não cópias do projeto original.
- O projeto ainda não foi compilado; não declarar APK recompilado.
- Operações de SMS/USSD não devem ser testadas com transferências reais. Validar primeiro em ambiente controlado e com confirmação explícita.

## Próxima validação técnica
1. Executar `npm install` e `npx expo prebuild --platform android` numa máquina com Internet, Node 20+, JDK 17 e Android SDK.
2. Corrigir os erros de integração Expo Modules/Gradle encontrados pelo compilador.
3. Recuperar/decompilar o Hermes v96 com ferramenta que suporte exatamente essa versão e reconstruir as rotas reais.
4. Comparar recursos Android com o APK base e reconstruir XML faltantes.
5. Executar `npx expo run:android` e testes em dispositivo sem operações financeiras reais.
