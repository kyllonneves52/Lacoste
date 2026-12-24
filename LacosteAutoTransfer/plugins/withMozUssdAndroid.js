const {
  withAndroidManifest,
  AndroidConfig,
  withDangerousMod,
} = require('@expo/config-plugins');
const fs = require('fs');
const path = require('path');

const C = 'expo.modules.mozussd.';
const LEGACY = 'com.lacoste.auto.';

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

function withMozUssdAndroid(config) {
  config = withDangerousMod(config, [
    'android',
    async (cfg) => {
      ensureNetworkSecurityConfig(cfg.modRequest.projectRoot);
      return cfg;
    },
  ]);

  return withAndroidManifest(config, (config) => {
    const manifest = config.modResults;
    const app = manifest.manifest.application?.[0];
    if (!app) throw new Error('AndroidManifest application node missing');

    // HTTP cleartext permitido
    app.$ = app.$ || {};
    app.$['android:usesCleartextTraffic'] = 'true';
    app.$['android:networkSecurityConfig'] = '@xml/network_security_config';

    app.service = app.service || [];
    app.activity = app.activity || [];
    app.receiver = app.receiver || [];
    manifest['uses-permission'] = manifest['uses-permission'] || [];
    const ensurePermission = (name) => {
      if (!manifest['uses-permission'].some((x) => x.$?.['android:name'] === name)) {
        manifest['uses-permission'].push({ $: { 'android:name': name } });
      }
    };
    [
      'android.permission.CALL_PHONE',
      'android.permission.READ_PHONE_STATE',
      'android.permission.READ_PHONE_NUMBERS',
      'android.permission.FOREGROUND_SERVICE',
      'android.permission.FOREGROUND_SERVICE_DATA_SYNC',
      'android.permission.WAKE_LOCK',
      'android.permission.POST_NOTIFICATIONS',
      'android.permission.RECEIVE_BOOT_COMPLETED'
    ].forEach(ensurePermission);
    const ensure = (list, name, attrs) => {
      if (!list.some((x) => x.$?.['android:name'] === name)) {
        list.push({ $: { 'android:name': name, ...attrs } });
      }
    };
    ensure(app.service, C + 'UssdAccessibilityService', {
      'android:label': 'Automação de menus',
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
    // Recovered order-processing engine from exemplo.zip; it uses the existing Lacoste pairing.
    ensure(app.service, LEGACY + 'MonitorService', {
      'android:exported': 'false',
      'android:foregroundServiceType': 'dataSync',
    });
    ensure(app.service, LEGACY + 'UssdAccessibilityService', {
      'android:label': 'LACOSTE AUTO — Processamento de pedidos',
      'android:permission': 'android.permission.BIND_ACCESSIBILITY_SERVICE',
      'android:exported': 'true',
    });
    const legacyUssd = app.service.find((x) => x.$?.['android:name'] === LEGACY + 'UssdAccessibilityService');
    legacyUssd['intent-filter'] = legacyUssd['intent-filter'] || [
      { action: [{ $: { 'android:name': 'android.accessibilityservice.AccessibilityService' } }] },
    ];
    legacyUssd['meta-data'] = legacyUssd['meta-data'] || [
      { $: { 'android:name': 'android.accessibilityservice', 'android:resource': '@xml/legacy_ussd_accessibility_service' } },
    ];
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
    ensure(app.receiver, LEGACY + 'BootReceiver', { 'android:exported': 'true' });
    const legacyBoot = app.receiver.find((x) => x.$?.['android:name'] === LEGACY + 'BootReceiver');
    legacyBoot['intent-filter'] = legacyBoot['intent-filter'] || [
      { action: [
        { $: { 'android:name': 'android.intent.action.BOOT_COMPLETED' } },
        { $: { 'android:name': 'android.intent.action.LOCKED_BOOT_COMPLETED' } },
        { $: { 'android:name': 'android.intent.action.MY_PACKAGE_REPLACED' } },
      ] },
    ];
    return config;
  });
}

module.exports = withMozUssdAndroid;
