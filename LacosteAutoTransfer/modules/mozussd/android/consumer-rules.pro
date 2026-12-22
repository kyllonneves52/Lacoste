# Native USSD session engine is reached by the Expo module and by native services.
-keep class expo.modules.mozussd.UssdSession { *; }
-keep class expo.modules.mozussd.UssdSession$* { *; }
-keep class expo.modules.mozussd.MozUssdModule { *; }
-keep class expo.modules.mozussd.MozUssdModuleKt { *; }
