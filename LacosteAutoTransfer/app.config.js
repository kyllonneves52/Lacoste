export default {
  expo: {
    name: 'LACOSTE AUTO', slug: 'lacoste-auto', version: '0.9.4',
    icon: './assets/icon.png',
    splash: { image: './assets/icon.png', resizeMode: 'contain', backgroundColor: '#000000' },
    orientation: 'portrait', userInterfaceStyle: 'dark', scheme: 'lacosteauto',
    sdkVersion: '54.0.0',
    android: {
      adaptiveIcon: { foregroundImage: './assets/adaptive-icon.png', backgroundColor: '#000000' },
      package: 'com.lacoste.auto', versionCode: 23, usesCleartextTraffic: true,
      minSdkVersion: 24,
      permissions: [
        'android.permission.CALL_PHONE','android.permission.READ_PHONE_STATE',
        'android.permission.READ_PHONE_NUMBERS',
        'android.permission.POST_NOTIFICATIONS','android.permission.INTERNET',
        'android.permission.RECEIVE_SMS','android.permission.RECEIVE_BOOT_COMPLETED',
        'android.permission.WAKE_LOCK','android.permission.ACCESS_NETWORK_STATE',
        'android.permission.FOREGROUND_SERVICE','android.permission.FOREGROUND_SERVICE_SPECIAL_USE',
        'android.permission.SEND_SMS','android.permission.SYSTEM_ALERT_WINDOW','android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS'
      ]
    },
    plugins: [
      'expo-router',
      './plugins/withMozUssdAndroid' // mantém os serviços nativos; o novo index é a primeira tela
    ],
    experiments: { typedRoutes: true },
    extra: { router: {} },
    backgroundColor: '#000000',
    androidStatusBar: { barStyle: 'light-content', backgroundColor: '#000000' },
    androidNavigationBar: { barStyle: 'light-content', backgroundColor: '#000000' }
  }
};
