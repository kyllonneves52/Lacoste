const { withAndroidManifest } = require('@expo/config-plugins');

const C = 'expo.modules.mozussd.';
function withMozUssdAndroid(config) {
  return withAndroidManifest(config, config => {
    const manifest = config.modResults;
    const app = manifest.manifest.application?.[0];
    if (!app) throw new Error('AndroidManifest application node missing');
    app.service = app.service || [];
    app.activity = app.activity || [];
    app.receiver = app.receiver || [];
    const ensure = (list, name, attrs) => {
      if (!list.some(x => x.$?.['android:name'] === name)) list.push({ $: { 'android:name': name, ...attrs } });
    };
    ensure(app.service, C+'UssdAccessibilityService', {
      'android:label':'Automação de menus',
      'android:permission':'android.permission.BIND_ACCESSIBILITY_SERVICE',
      'android:exported':'true'
    });
    const ussd = app.service.find(x => x.$?.['android:name'] === C+'UssdAccessibilityService');
    ussd['intent-filter'] = ussd['intent-filter'] || [{ action:[{$:{'android:name':'android.accessibilityservice.AccessibilityService'}}] }];
    ussd['meta-data'] = ussd['meta-data'] || [{ $:{'android:name':'android.accessibilityservice','android:resource':'@xml/ussd_accessibility_service'} }];
    ensure(app.activity, C+'UssdTestActivity', {'android:exported':'false','android:screenOrientation':'portrait'});
    ensure(app.activity, C+'AutomationWakeActivity', {'android:exported':'false','android:excludeFromRecents':'true','android:showWhenLocked':'true','android:turnScreenOn':'true'});
    ensure(app.service, C+'AutomationService', {'android:exported':'false','android:foregroundServiceType':'specialUse'});
    ensure(app.service, C+'SmsDeliveryJob', {'android:permission':'android.permission.BIND_JOB_SERVICE','android:exported':'false'});
    ensure(app.service, C+'OutgoingSmsJob', {'android:permission':'android.permission.BIND_JOB_SERVICE','android:exported':'false'});
    ensure(app.service, C+'LacostePushService', {'android:exported':'false'});
    const push = app.service.find(x => x.$?.['android:name'] === C+'LacostePushService');
    push['intent-filter'] = push['intent-filter'] || [{ action:[{$:{'android:name':'com.google.firebase.MESSAGING_EVENT'}}] }];
    ensure(app.receiver, C+'IncomingSmsReceiver', {'android:permission':'android.permission.BROADCAST_SMS','android:exported':'true'});
    const incomingSms = app.receiver.find(x => x.$?.['android:name'] === C+'IncomingSmsReceiver');
    incomingSms['intent-filter'] = incomingSms['intent-filter'] || [{ action:[{$:{'android:name':'android.provider.Telephony.SMS_RECEIVED'}}] }];
    ensure(app.receiver, C+'OutgoingSmsStatusReceiver', {'android:exported':'false'});
    ensure(app.receiver, C+'AutomationControlReceiver', {'android:exported':'false'});
    return config;
  });
}
module.exports = withMozUssdAndroid;
