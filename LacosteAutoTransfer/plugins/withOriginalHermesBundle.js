const { withDangerousMod } = require('@expo/config-plugins');
const fs = require('fs');
const path = require('path');

/**
 * Força a UI original (bytecode Hermes do Venda Auto) a ser usada em todo build.
 * - Copia assets/index.android.bundle.hermes → android/app/src/main/assets/index.android.bundle
 * - Adiciona tarefa Gradle que re-copia o ficheiro DEPOIS do Metro tentar gerar o bundle
 * Não altera nome, package nem configuração da app.
 */
function withOriginalHermesBundle(config) {
  return withDangerousMod(config, [
    'android',
    async (config) => {
      const projectRoot = config.modRequest.projectRoot;
      const src = path.join(projectRoot, 'assets', 'index.android.bundle.hermes');
      const destDir = path.join(projectRoot, 'android', 'app', 'src', 'main', 'assets');
      const dest = path.join(destDir, 'index.android.bundle');

      if (!fs.existsSync(src)) {
        console.warn('[withOriginalHermesBundle] Aviso: assets/index.android.bundle.hermes não encontrado.');
        return config;
      }

      // 1. Cópia imediata
      fs.mkdirSync(destDir, { recursive: true });
      fs.copyFileSync(src, dest);
      console.log('[withOriginalHermesBundle] ✓ Bundle Hermes original copiado (prebuild)');

      // 2. Patch no android/app/build.gradle para re-copiar depois de qualquer tarefa de bundle
      const gradlePath = path.join(projectRoot, 'android', 'app', 'build.gradle');
      if (fs.existsSync(gradlePath)) {
        let gradle = fs.readFileSync(gradlePath, 'utf8');
        const marker = '// withOriginalHermesBundle';
        if (!gradle.includes(marker)) {
          const snippet = `
${marker}
// Força o bytecode Hermes original (UI Venda Auto) depois de qualquer geração de bundle
tasks.configureEach { task ->
    if (task.name.contains("createBundle") || task.name.contains("bundle") && task.name.contains("JsAndAssets")) {
        task.doLast {
            def srcFile = file("\${rootProject.projectDir}/../assets/index.android.bundle.hermes")
            def destFile = file("\${projectDir}/src/main/assets/index.android.bundle")
            if (srcFile.exists()) {
                destFile.parentFile.mkdirs()
                destFile.bytes = srcFile.bytes
                println "[withOriginalHermesBundle] Bundle original re-aplicado após \${task.name}"
            }
        }
    }
}
`;
          gradle = gradle + '\n' + snippet;
          fs.writeFileSync(gradlePath, gradle);
          console.log('[withOriginalHermesBundle] ✓ Patch Gradle adicionado (re-copia automática)');
        }
      }

      return config;
    },
  ]);
}

module.exports = withOriginalHermesBundle;
