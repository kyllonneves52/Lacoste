export default {
  expo: {
    name: 'LACOSTE AUTO', slug: 'lacoste-auto', version: '0.9.4',
    orientation: 'portrait', userInterfaceStyle: 'dark', scheme: 'lacosteauto',
    sdkVersion: '54.0.0',
    icon: './assets/icons/icon-512.png',
    android: {
      package: 'com.lacoste.auto', versionCode: 24, usesCleartextTraffic: true,
      minSdkVersion: 24,
      adaptiveIcon: {
        foregroundImage: './assets/icons/adaptive-foreground.png',
        backgroundImage: './assets/icons/adaptive-background.png',
        backgroundColor: '#0a1a0a'
      },
      permissions: [
        'android.permission.CALL_PHONE','android.permission.READ_PHONE_STATE',
        'android.permission.READ_PHONE_NUMBERS',
        'android.permission.POST_NOTIFICATIONS','android.permission.INTERNET',
        'android.permission.RECEIVE_SMS','android.permission.READ_SMS','android.permission.RECEIVE_BOOT_COMPLETED',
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

