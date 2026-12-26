const {
  withAndroidManifest,
  withDangerousMod,
} = require('@expo/config-plugins');
const fs = require('fs');
const path = require('path');

const C = 'expo.modules.mozussd.';

function ensureNetworkSecurityConfig(projectRoot) {
  const resXml = path.join(projectRoot, 'android', 'app', 'src', 'main', 'res', 'xml');
  fs.mkdirSync(resXml, { recursive: true });
  const nsc = path.join(resXml, 'network_security_config.xml');
  const content = `<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
  <base-config cleartextTrafficPermitted="true">
    <trust-anchors>
      <certificates src="system" />
    </trust-anchors>
  </base-config>
  <domain-config cleartextTrafficPermitted="true">
    <domain includeSubdomains="true">fi19.bot-hosting.cloud</domain>
    <domain includeSubdomains="true">65.21.16.214</domain>
    <domain includeSubdomains="true">bot-hosting.cloud</domain>
  </domain-config>
</network-security-config>
`;
  fs.writeFileSync(nsc, content);
}

/** Copia google-services.json para android/app/ (necessário para FCM / Firebase). */
function ensureGoogleServicesJson(projectRoot) {
  const candidates = [
    path.join(projectRoot, 'android-config', 'google-services.json'),
    path.join(projectRoot, 'google-services.json'),
  ];
  const destDir = path.join(projectRoot, 'android', 'app');
  const dest = path.join(destDir, 'google-services.json');
  for (const src of candidates) {
    if (fs.existsSync(src)) {
      fs.mkdirSync(destDir, { recursive: true });
      fs.copyFileSync(src, dest);
      console.log('[withMozUssdAndroid] google-services.json -> android/app/');
      return;
    }
  }
  console.warn('[withMozUssdAndroid] google-services.json não encontrado em android-config/');
}

function withMozUssdAndroid(config) {
  config = withDangerousMod(config, [
    'android',
    async (cfg) => {
      ensureNetworkSecurityConfig(cfg.modRequest.projectRoot);
      ensureGoogleServicesJson(cfg.modRequest.projectRoot);
      return cfg;
    },
  ]);

  return withAndroidManifest(config, (config) => {
    const manifest = config.modResults;

    // Expo pode devolver o nó raiz sem a declaração do namespace Android.
    // Sem xmlns:android, o Manifest Merger falha ao ler qualquer atributo android:*.
    manifest.manifest.$ = manifest.manifest.$ || {};
    if (!manifest.manifest.$['xmlns:android']) {
      manifest.manifest.$['xmlns:android'] = 'http://schemas.android.com/apk/res/android';
    }

    const app = manifest.manifest.application?.[0];
    if (!app) throw new Error('AndroidManifest application node missing');

    // Permissões críticas para USSD dual-SIM (Android 13+)
    const ensurePermission = (name) => {
      manifest.manifest['uses-permission'] = manifest.manifest['uses-permission'] || [];
      const list = manifest.manifest['uses-permission'];
      const exists = list.some((p) => p?.$?.['android:name'] === name);
      if (!exists) list.push({ $: { 'android:name': name } });
    };
    ensurePermission('android.permission.CALL_PHONE');
    ensurePermission('android.permission.READ_PHONE_STATE');
    ensurePermission('android.permission.READ_PHONE_NUMBERS');
    ensurePermission('android.permission.READ_PHONE_NUMBERS'); // Android 13+ TelecomManager

    // HTTP cleartext permitido
    app.$ = app.$ || {};
    app.$['android:usesCleartextTraffic'] = 'true';
    app.$['android:networkSecurityConfig'] = '@xml/network_security_config';

    app.service = app.service || [];
    app.activity = app.activity || [];
    app.receiver = app.receiver || [];
    const ensure = (list, name, attrs) => {
      if (!list.some((x) => x.$?.['android:name'] === name)) {
        list.push({ $: { 'android:name': name, ...attrs } });
      }
    };
    ensure(app.service, C + 'UssdAccessibilityService', {
      'android:label': 'Lacoste Auto',
      'android:permission': 'android.permission.BIND_ACCESSIBILITY_SERVICE',
      'android:exported': 'true',
    });
    const ussd = app.service.find((x) => x.$?.['android:name'] === C + 'UssdAccessibilityService');
    ussd['intent-filter'] = ussd['intent-filter'] || [
      { action: [{ $: { 'android:name': 'android.accessibilityservice.AccessibilityService' } }] },
    ];
    ussd['meta-data'] = ussd['meta-data'] || [
      { $: { 'android:name': 'android.accessibilityservice', 'android:resource': '@xml/ussd_accessibility_service' } },
    ];
    ensure(app.activity, C + 'UssdTestActivity', {
      'android:exported': 'false',
      'android:screenOrientation': 'portrait',
    });
    ensure(app.activity, C + 'AutomationWakeActivity', {
      'android:exported': 'false',
      'android:excludeFromRecents': 'true',
      'android:showWhenLocked': 'true',
      'android:turnScreenOn': 'true',
    });
    ensure(app.service, C + 'AutomationService', {
      'android:exported': 'false',
      'android:foregroundServiceType': 'specialUse',
    });
    ensure(app.service, C + 'SmsDeliveryJob', {
      'android:permission': 'android.permission.BIND_JOB_SERVICE',
      'android:exported': 'false',
    });
    ensure(app.service, C + 'OutgoingSmsJob', {
      'android:permission': 'android.permission.BIND_JOB_SERVICE',
      'android:exported': 'false',
    });
    ensure(app.service, C + 'VendaPushService', { 'android:exported': 'false' });

    // Motor de pedidos do exemplo (MonitorService)
    
    // Acessibilidade do motor exemplo (UssdTransferManager)
    
    // Apenas UM serviço de acessibilidade: com.lacoste.auto.UssdAccessibilityService (nome: Lacoste Auto)
    if (Array.isArray(app.service)) {
      app.service = app.service.filter(
        (x) => x?.$?.['android:name'] !== C + 'UssdAccessibilityService'
      );
    }

    ensure(app.service, 'com.lacoste.auto.UssdAccessibilityService', {
      'android:label': 'Lacoste Auto',
      'android:permission': 'android.permission.BIND_ACCESSIBILITY_SERVICE',
      'android:exported': 'true',
    });
    const ussdEx = app.service.find((x) => x.$?.['android:name'] === 'com.lacoste.auto.UssdAccessibilityService');
    if (ussdEx) {
      ussdEx['intent-filter'] = ussdEx['intent-filter'] || [
        { action: [{ $: { 'android:name': 'android.accessibilityservice.AccessibilityService' } }] },
      ];
      ussdEx['meta-data'] = ussdEx['meta-data'] || [
        { $: { 'android:name': 'android.accessibilityservice', 'android:resource': '@xml/ussd_accessibility_service' } },
      ];
    }
    ensure(app.receiver, 'com.lacoste.auto.BootReceiver', {
      'android:exported': 'true',
    });
    const boot = app.receiver.find((x) => x.$?.['android:name'] === 'com.lacoste.auto.BootReceiver');
    if (boot) {
      boot['intent-filter'] = boot['intent-filter'] || [
        { action: [{ $: { 'android:name': 'android.intent.action.BOOT_COMPLETED' } }] },
      ];
    }

    ensure(app.service, 'com.lacoste.auto.MonitorService', {
      'android:exported': 'false',
      'android:foregroundServiceType': 'dataSync|specialUse',
    });
    // PollingService NÃO é android.app.Service — é helper estático (não declarar no Manifest)
    // FCM: APENAS VendaPushService. FirebasePushService foi REMOVIDO do Manifest
    // para não haver dois handlers MESSAGING_EVENT.
    if (Array.isArray(app.service)) {
      app.service = app.service.filter(
        (x) => x?.$?.['android:name'] !== 'com.lacoste.auto.FirebasePushService'
      );
    }

    const push = app.service.find((x) => x.$?.['android:name'] === C + 'VendaPushService');
    push['intent-filter'] = push['intent-filter'] || [
      { action: [{ $: { 'android:name': 'com.google.firebase.MESSAGING_EVENT' } }] },
    ];
    ensure(app.receiver, C + 'IncomingSmsReceiver', {
      'android:permission': 'android.permission.BROADCAST_SMS',
      'android:exported': 'true',
    });
    const incomingSms = app.receiver.find((x) => x.$?.['android:name'] === C + 'IncomingSmsReceiver');
    incomingSms['intent-filter'] = incomingSms['intent-filter'] || [
      { action: [{ $: { 'android:name': 'android.provider.Telephony.SMS_RECEIVED' } }] },
    ];
    ensure(app.receiver, C + 'OutgoingSmsStatusReceiver', { 'android:exported': 'false' });
    ensure(app.receiver, C + 'AutomationControlReceiver', { 'android:exported': 'false' });

    // Proteção contra regressão: não permitir gerar Manifest sem namespace.
    if (manifest.manifest.$['xmlns:android'] !== 'http://schemas.android.com/apk/res/android') {
      throw new Error('Manifest Android inválido: xmlns:android não foi configurado.');
    }
    return config;
  });
}

module.exports = withMozUssdAndroid;
