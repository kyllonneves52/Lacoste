# ---------------------------------------------------------------------------
# ProGuard / R8 keep rules — módulo mozussd
# Muitas classes são carregadas por reflexão (MozUssdFacade.instance / Class.forName).
# Sem -keep, o R8 remove-as do APK de release → ClassNotFoundException em runtime
# (ex.: expo.modules.mozussd.LacosteOrderExecutor).
# ---------------------------------------------------------------------------

# Pacote inteiro do módulo Expo (Java + Kotlin)
-keep class expo.modules.mozussd.** { *; }
-keepclassmembers class expo.modules.mozussd.** { *; }
-keep class expo.modules.mozussd.**$** { *; }

# Motor legado / serviços em com.lacoste.auto (MonitorService, BootReceiver, etc.)
-keep class com.lacoste.auto.** { *; }
-keepclassmembers class com.lacoste.auto.** { *; }

# Firebase Messaging service (intent-filter MESSAGING_EVENT)
-keep class expo.modules.mozussd.VendaPushService { *; }
-keep class expo.modules.mozussd.LacostePushService { *; }
-keep class expo.modules.mozussd.LacosteFirebase { *; }

# Campos INSTANCE (singletons usados via reflection)
-keepclassmembers class * {
    public static ** INSTANCE;
}

# Métodos públicos invocados por reflexão a partir do JS / Facade
-keepclassmembers class expo.modules.mozussd.LacosteOrderExecutor {
    public <methods>;
    public static <fields>;
}
-keepclassmembers class expo.modules.mozussd.UssdRemoteAgent {
    public <methods>;
    public static <fields>;
}
-keepclassmembers class expo.modules.mozussd.UssdSession {
    public <methods>;
    public static <fields>;
}
-keepclassmembers class expo.modules.mozussd.ClientesMbAgent {
    public <methods>;
    public static <fields>;
}

# Não ofuscar nomes usados em Class.forName
-keepnames class expo.modules.mozussd.**
-keepnames class com.lacoste.auto.**
