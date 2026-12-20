package expo.modules.mozussd;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import androidx.tracing.Trace;
import expo.modules.kotlin.Promise;
import expo.modules.kotlin.events.BasicEventListener;
import expo.modules.kotlin.events.EventName;
import expo.modules.kotlin.functions.AsyncFunctionWithPromiseComponent;
import expo.modules.kotlin.functions.BoolAsyncFunctionComponent;
import expo.modules.kotlin.functions.DoubleAsyncFunctionComponent;
import expo.modules.kotlin.functions.FloatAsyncFunctionComponent;
import expo.modules.kotlin.functions.IntAsyncFunctionComponent;
import expo.modules.kotlin.functions.Queues;
import expo.modules.kotlin.functions.StringAsyncFunctionComponent;
import expo.modules.kotlin.functions.UntypedAsyncFunctionComponent;
import expo.modules.kotlin.modules.Module;
import expo.modules.kotlin.modules.ModuleDefinitionBuilder;
import expo.modules.kotlin.modules.ModuleDefinitionData;
import expo.modules.kotlin.types.AnyType;
import expo.modules.kotlin.types.AnyTypeProvider;
import expo.modules.kotlin.types.LazyKType;
import expo.modules.kotlin.types.TypeConverterProvider;
import expo.modules.mozussd.SmsStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Reflection;
import kotlin.reflect.KType;
import kotlin.reflect.KTypeProjection;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: MozUssdModule.kt */
@Metadata(d1 = {"\u0000\u0012\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\b\u0010\u0004\u001a\u00020\u0005H\u0016¨\u0006\u0006"}, d2 = {"Lexpo/modules/mozussd/MozUssdModule;", "Lexpo/modules/kotlin/modules/Module;", "<init>", "()V", "definition", "Lexpo/modules/kotlin/modules/ModuleDefinitionData;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class MozUssdModule extends Module {
    @Override // expo.modules.kotlin.modules.Module
    public ModuleDefinitionData definition() {
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent2;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent2;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent3;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent4;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent5;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent6;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent3;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent7;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent4;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent8;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent5;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent9;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent6;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent10;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent7;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent11;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent8;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent12;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent9;
        UntypedAsyncFunctionComponent untypedAsyncFunctionComponent13;
        AsyncFunctionWithPromiseComponent asyncFunctionWithPromiseComponent10;
        MozUssdModule mozUssdModule = this;
        Trace.beginSection("[ExpoModulesCore] " + (mozUssdModule.getClass() + ".ModuleDefinition"));
        try {
            ModuleDefinitionBuilder moduleDefinitionBuilder = new ModuleDefinitionBuilder(mozUssdModule);
            moduleDefinitionBuilder.Name("MozUssd");
            moduleDefinitionBuilder.getEventListeners().put(EventName.MODULE_CREATE, new BasicEventListener(EventName.MODULE_CREATE, new Function0<Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$OnCreate$1
                @Override // kotlin.jvm.functions.Function0
                public /* bridge */ /* synthetic */ Unit invoke() {
                    invoke2();
                    return Unit.INSTANCE;
                }

                /* renamed from: invoke, reason: avoid collision after fix types in other method */
                public final void invoke2() {
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        LacostePushService.sync(reactContext);
                        UssdSession.INSTANCE.restoreInterrupted(reactContext);
                        AutomationService.Companion.reconcile(reactContext);
                        if (SmsSettings.INSTANCE.enabled(reactContext)) {
                            SmsForwarder.kick$default(SmsForwarder.INSTANCE, reactContext, null, 2, null);
                        }
                    }
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getSimCards", new UntypedAsyncFunctionComponent("getSimCards", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$1
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    if (reactContext.checkSelfPermission("android.permission.READ_PHONE_STATE") != 0) {
                        return CollectionsKt.emptyList();
                    }
                    Object systemService = reactContext.getSystemService("telephony_subscription_service");
                    Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.SubscriptionManager");
                    List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) systemService).getActiveSubscriptionInfoList();
                    if (activeSubscriptionInfoList == null) {
                        activeSubscriptionInfoList = CollectionsKt.emptyList();
                    }
                    List<SubscriptionInfo> sortedWith = CollectionsKt.sortedWith(activeSubscriptionInfoList, new Comparator() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$lambda$4$$inlined$sortedBy$1
                        /* JADX WARN: Multi-variable type inference failed */
                        @Override // java.util.Comparator
                        public final int compare(T t, T t2) {
                            return ComparisonsKt.compareValues(Integer.valueOf(((SubscriptionInfo) t).getSimSlotIndex()), Integer.valueOf(((SubscriptionInfo) t2).getSimSlotIndex()));
                        }
                    });
                    ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(sortedWith, 10));
                    for (SubscriptionInfo subscriptionInfo : sortedWith) {
                        arrayList.add(MapsKt.mapOf(TuplesKt.to("slotIndex", Integer.valueOf(subscriptionInfo.getSimSlotIndex())), TuplesKt.to("subscriptionId", Integer.valueOf(subscriptionInfo.getSubscriptionId())), TuplesKt.to("carrierName", subscriptionInfo.getCarrierName().toString()), TuplesKt.to("displayName", subscriptionInfo.getDisplayName().toString())));
                    }
                    return arrayList;
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getServiceStatus", new UntypedAsyncFunctionComponent("getServiceStatus", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$2
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    Pair[] pairArr = new Pair[6];
                    pairArr[0] = TuplesKt.to("accessibilityEnabled", Boolean.valueOf(UssdAccessibilityService.Companion.isEnabled(reactContext)));
                    pairArr[1] = TuplesKt.to("accessibilityConnected", Boolean.valueOf(UssdAccessibilityService.Companion.getInstance() != null));
                    pairArr[2] = TuplesKt.to("callPermission", Boolean.valueOf(reactContext.checkSelfPermission("android.permission.CALL_PHONE") == 0));
                    pairArr[3] = TuplesKt.to("active", Boolean.valueOf(UssdSession.INSTANCE.active()));
                    pairArr[4] = TuplesKt.to("requireExpectedText", false);
                    pairArr[5] = TuplesKt.to("executionMode", "SEQUENCE_ONLY");
                    return MapsKt.mapOf(pairArr);
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder2 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(Boolean.class, Promise.class)) {
                asyncFunctionWithPromiseComponent = new AsyncFunctionWithPromiseComponent("setRequireExpectedText", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$1
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        ((Boolean) promise).booleanValue();
                        if (UssdSession.INSTANCE.active()) {
                            throw new IllegalStateException("Não é possível alterar a proteção durante uma sessão".toString());
                        }
                        UssdStorage ussdStorage = UssdStorage.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        ussdStorage.prefs(reactContext).edit().putBoolean("requireExpectedText", false).commit();
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters = moduleDefinitionBuilder2.getConverters();
                AnyType[] anyTypeArr = new AnyType[1];
                AnyType anyType = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Boolean.class), false));
                if (anyType == null) {
                    anyType = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Boolean.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$2
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(Boolean.TYPE);
                        }
                    }), converters);
                }
                anyTypeArr[0] = anyType;
                Function1<Object[], Boolean> function1 = new Function1<Object[], Boolean>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$3
                    @Override // kotlin.jvm.functions.Function1
                    public final Boolean invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        ((Boolean) objArr[0]).booleanValue();
                        if (UssdSession.INSTANCE.active()) {
                            throw new IllegalStateException("Não é possível alterar a proteção durante uma sessão".toString());
                        }
                        UssdStorage ussdStorage = UssdStorage.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        ussdStorage.prefs(reactContext).edit().putBoolean("requireExpectedText", false).commit();
                        return false;
                    }
                };
                if (!Intrinsics.areEqual(Boolean.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Boolean.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Boolean.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Boolean.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Boolean.class, String.class)) {
                                    untypedAsyncFunctionComponent = new StringAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                                } else {
                                    untypedAsyncFunctionComponent = new UntypedAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                                }
                            } else {
                                untypedAsyncFunctionComponent = new FloatAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                            }
                        } else {
                            untypedAsyncFunctionComponent = new DoubleAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                        }
                    } else {
                        untypedAsyncFunctionComponent = new BoolAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                    }
                } else {
                    untypedAsyncFunctionComponent = new IntAsyncFunctionComponent("setRequireExpectedText", anyTypeArr, function1);
                }
                asyncFunctionWithPromiseComponent = untypedAsyncFunctionComponent;
            }
            moduleDefinitionBuilder2.getAsyncFunctions().put("setRequireExpectedText", asyncFunctionWithPromiseComponent);
            asyncFunctionWithPromiseComponent.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder3 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(Integer.class, Promise.class)) {
                asyncFunctionWithPromiseComponent2 = new AsyncFunctionWithPromiseComponent("getDiagnostics", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$4
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        int intValue = ((Integer) promise).intValue();
                        UssdSession ussdSession = UssdSession.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        ussdSession.diagnostics(reactContext, intValue);
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters2 = moduleDefinitionBuilder3.getConverters();
                AnyType[] anyTypeArr2 = new AnyType[1];
                AnyType anyType2 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Integer.class), false));
                if (anyType2 == null) {
                    anyType2 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Integer.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$5
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(Integer.TYPE);
                        }
                    }), converters2);
                }
                anyTypeArr2[0] = anyType2;
                Function1<Object[], Map<String, ? extends Object>> function12 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$6
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        int intValue = ((Number) objArr[0]).intValue();
                        UssdSession ussdSession = UssdSession.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return ussdSession.diagnostics(reactContext, intValue);
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent2 = new StringAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                                } else {
                                    untypedAsyncFunctionComponent2 = new UntypedAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                                }
                            } else {
                                untypedAsyncFunctionComponent2 = new FloatAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                            }
                        } else {
                            untypedAsyncFunctionComponent2 = new DoubleAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                        }
                    } else {
                        untypedAsyncFunctionComponent2 = new BoolAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                    }
                } else {
                    untypedAsyncFunctionComponent2 = new IntAsyncFunctionComponent("getDiagnostics", anyTypeArr2, function12);
                }
                asyncFunctionWithPromiseComponent2 = untypedAsyncFunctionComponent2;
            }
            moduleDefinitionBuilder3.getAsyncFunctions().put("getDiagnostics", asyncFunctionWithPromiseComponent2);
            UntypedAsyncFunctionComponent untypedAsyncFunctionComponent14 = new UntypedAsyncFunctionComponent("openAccessibilitySettings", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$3
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    final Activity currentActivity = MozUssdModule.this.getAppContext().getCurrentActivity();
                    if (currentActivity == null) {
                        throw new IllegalStateException("Abra o LACOSTE AUTO para configurar a Acessibilidade".toString());
                    }
                    return new AlertDialog.Builder(currentActivity).setTitle("Automação USSD por Acessibilidade").setMessage("O LACOSTE AUTO usa a Acessibilidade para ler o texto das janelas USSD da operadora, preencher as respostas configuradas e clicar em Enviar, OK ou Cancelar.\n\nOs menus e registos da operação são guardados no telefone e podem ser enviados à sua integração/ClientesMB para verificar a transferência.\n\nA função só deve ser ativada se autorizar estas operações. Pode desligá-la nas definições do Android a qualquer momento.").setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).setNeutralButton("Privacidade", new DialogInterface.OnClickListener() { // from class: expo.modules.mozussd.MozUssdModule$definition$1$6$1
                        @Override // android.content.DialogInterface.OnClickListener
                        public final void onClick(DialogInterface dialogInterface, int i) {
                            currentActivity.startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://mozchats.com/mozusd/privacidade")));
                        }
                    }).setPositiveButton("Aceitar e abrir definições", new DialogInterface.OnClickListener() { // from class: expo.modules.mozussd.MozUssdModule$definition$1$6$2
                        @Override // android.content.DialogInterface.OnClickListener
                        public final void onClick(DialogInterface dialogInterface, int i) {
                            currentActivity.startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
                        }
                    }).show();
                }
            });
            moduleDefinitionBuilder.getAsyncFunctions().put("openAccessibilitySettings", untypedAsyncFunctionComponent14);
            untypedAsyncFunctionComponent14.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder4 = moduleDefinitionBuilder;
            TypeConverterProvider converters3 = moduleDefinitionBuilder4.getConverters();
            AnyType[] anyTypeArr3 = new AnyType[5];
            AnyType anyType3 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType3 == null) {
                anyType3 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$7
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters3);
            }
            anyTypeArr3[0] = anyType3;
            AnyType anyType4 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Integer.class), false));
            if (anyType4 == null) {
                anyType4 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Integer.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$8
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(Integer.TYPE);
                    }
                }), converters3);
            }
            anyTypeArr3[1] = anyType4;
            AnyType anyType5 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType5 == null) {
                anyType5 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$9
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters3);
            }
            anyTypeArr3[2] = anyType5;
            AnyType anyType6 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType6 == null) {
                anyType6 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$10
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters3);
            }
            anyTypeArr3[3] = anyType6;
            AnyType anyType7 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Boolean.class), false));
            if (anyType7 == null) {
                anyType7 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Boolean.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$11
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(Boolean.TYPE);
                    }
                }), converters3);
            }
            anyTypeArr3[4] = anyType7;
            Function1<Object[], Unit> function13 = new Function1<Object[], Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$12
                @Override // kotlin.jvm.functions.Function1
                public final Unit invoke(Object[] objArr) {
                    Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                    Object obj = objArr[0];
                    Object obj2 = objArr[1];
                    Object obj3 = objArr[2];
                    Object obj4 = objArr[3];
                    ((Boolean) objArr[4]).booleanValue();
                    String str = (String) obj4;
                    String str2 = (String) obj3;
                    int intValue = ((Number) obj2).intValue();
                    String str3 = (String) obj;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    reactContext.startActivity(new Intent(reactContext, (Class<?>) UssdTestActivity.class).addFlags(268435456).putExtra("code", str3).putExtra("slot", intValue).putExtra("steps", str2).putExtra("transport", str).putExtra("requireExpectedText", false));
                    return Unit.INSTANCE;
                }
            };
            if (!Intrinsics.areEqual(Unit.class, Integer.TYPE)) {
                if (!Intrinsics.areEqual(Unit.class, Boolean.TYPE)) {
                    if (!Intrinsics.areEqual(Unit.class, Double.TYPE)) {
                        if (!Intrinsics.areEqual(Unit.class, Float.TYPE)) {
                            if (Intrinsics.areEqual(Unit.class, String.class)) {
                                untypedAsyncFunctionComponent3 = new StringAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
                            } else {
                                untypedAsyncFunctionComponent3 = new UntypedAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
                            }
                        } else {
                            untypedAsyncFunctionComponent3 = new FloatAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
                        }
                    } else {
                        untypedAsyncFunctionComponent3 = new DoubleAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
                    }
                } else {
                    untypedAsyncFunctionComponent3 = new BoolAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
                }
            } else {
                untypedAsyncFunctionComponent3 = new IntAsyncFunctionComponent("openTestScreen", anyTypeArr3, function13);
            }
            moduleDefinitionBuilder4.getAsyncFunctions().put("openTestScreen", untypedAsyncFunctionComponent3);
            untypedAsyncFunctionComponent3.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder5 = moduleDefinitionBuilder;
            TypeConverterProvider converters4 = moduleDefinitionBuilder5.getConverters();
            AnyType[] anyTypeArr4 = new AnyType[4];
            AnyType anyType8 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType8 == null) {
                anyType8 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$13
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters4);
            }
            anyTypeArr4[0] = anyType8;
            AnyType anyType9 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Integer.class), false));
            if (anyType9 == null) {
                anyType9 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Integer.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$14
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(Integer.TYPE);
                    }
                }), converters4);
            }
            anyTypeArr4[1] = anyType9;
            AnyType anyType10 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(List.class), false));
            if (anyType10 == null) {
                anyType10 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(List.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$15
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(List.class, KTypeProjection.Companion.invariant(Reflection.typeOf(String.class)));
                    }
                }), converters4);
            }
            anyTypeArr4[2] = anyType10;
            AnyType anyType11 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType11 == null) {
                anyType11 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$16
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters4);
            }
            anyTypeArr4[3] = anyType11;
            Function1<Object[], Map<String, ? extends Object>> function14 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$17
                /* JADX WARN: Multi-variable type inference failed */
                @Override // kotlin.jvm.functions.Function1
                public final Map<String, ? extends Object> invoke(Object[] objArr) {
                    Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                    Object obj = objArr[0];
                    Object obj2 = objArr[1];
                    int i = 2;
                    Object obj3 = objArr[2];
                    String str = (String) objArr[3];
                    List list = (List) obj3;
                    int intValue = ((Number) obj2).intValue();
                    String str2 = (String) obj;
                    UssdSession ussdSession = UssdSession.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    List list2 = list;
                    ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(list2, 10));
                    Iterator it = list2.iterator();
                    while (it.hasNext()) {
                        arrayList.add(new UssdStep((String) it.next(), null, i, 0 == true ? 1 : 0));
                    }
                    return UssdSession.start$default(ussdSession, reactContext, str2, intValue, arrayList, str, null, false, null, null, null, 992, null);
                }
            };
            if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                            if (Intrinsics.areEqual(Map.class, String.class)) {
                                untypedAsyncFunctionComponent4 = new StringAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
                            } else {
                                untypedAsyncFunctionComponent4 = new UntypedAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
                            }
                        } else {
                            untypedAsyncFunctionComponent4 = new FloatAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
                        }
                    } else {
                        untypedAsyncFunctionComponent4 = new DoubleAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
                    }
                } else {
                    untypedAsyncFunctionComponent4 = new BoolAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
                }
            } else {
                untypedAsyncFunctionComponent4 = new IntAsyncFunctionComponent("executeTest", anyTypeArr4, function14);
            }
            moduleDefinitionBuilder5.getAsyncFunctions().put("executeTest", untypedAsyncFunctionComponent4);
            untypedAsyncFunctionComponent4.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder6 = moduleDefinitionBuilder;
            TypeConverterProvider converters5 = moduleDefinitionBuilder6.getConverters();
            AnyType[] anyTypeArr5 = new AnyType[3];
            AnyType anyType12 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType12 == null) {
                anyType12 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$18
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters5);
            }
            anyTypeArr5[0] = anyType12;
            AnyType anyType13 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Integer.class), false));
            if (anyType13 == null) {
                anyType13 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Integer.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$19
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(Integer.TYPE);
                    }
                }), converters5);
            }
            anyTypeArr5[1] = anyType13;
            AnyType anyType14 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
            if (anyType14 == null) {
                anyType14 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$20
                    @Override // kotlin.jvm.functions.Function0
                    public final KType invoke() {
                        return Reflection.typeOf(String.class);
                    }
                }), converters5);
            }
            anyTypeArr5[2] = anyType14;
            Function1<Object[], Map<String, ? extends Object>> function15 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$21
                @Override // kotlin.jvm.functions.Function1
                public final Map<String, ? extends Object> invoke(Object[] objArr) {
                    Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                    Object obj = objArr[0];
                    Object obj2 = objArr[1];
                    String str = (String) objArr[2];
                    int intValue = ((Number) obj2).intValue();
                    String str2 = (String) obj;
                    UssdSession ussdSession = UssdSession.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return UssdSession.start$default(ussdSession, reactContext, str2, intValue, MozUssdModuleKt.parseSteps(new JSONArray(str)), "DIALER", null, false, null, null, null, 992, null);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            };
            if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                            if (Intrinsics.areEqual(Map.class, String.class)) {
                                untypedAsyncFunctionComponent5 = new StringAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
                            } else {
                                untypedAsyncFunctionComponent5 = new UntypedAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
                            }
                        } else {
                            untypedAsyncFunctionComponent5 = new FloatAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
                        }
                    } else {
                        untypedAsyncFunctionComponent5 = new DoubleAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
                    }
                } else {
                    untypedAsyncFunctionComponent5 = new BoolAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
                }
            } else {
                untypedAsyncFunctionComponent5 = new IntAsyncFunctionComponent("executeFlow", anyTypeArr5, function15);
            }
            moduleDefinitionBuilder6.getAsyncFunctions().put("executeFlow", untypedAsyncFunctionComponent5);
            untypedAsyncFunctionComponent5.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder7 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(Boolean.class, Promise.class)) {
                asyncFunctionWithPromiseComponent3 = new AsyncFunctionWithPromiseComponent("confirmActiveResponse", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$22
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        UssdSession.INSTANCE.confirm(((Boolean) promise).booleanValue());
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters6 = moduleDefinitionBuilder7.getConverters();
                AnyType[] anyTypeArr6 = new AnyType[1];
                AnyType anyType15 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(Boolean.class), false));
                if (anyType15 == null) {
                    anyType15 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(Boolean.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$23
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(Boolean.TYPE);
                        }
                    }), converters6);
                }
                anyTypeArr6[0] = anyType15;
                Function1<Object[], Map<String, ? extends Object>> function16 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$24
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        return UssdSession.INSTANCE.confirm(((Boolean) objArr[0]).booleanValue());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent6 = new StringAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                                } else {
                                    untypedAsyncFunctionComponent6 = new UntypedAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                                }
                            } else {
                                untypedAsyncFunctionComponent6 = new FloatAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                            }
                        } else {
                            untypedAsyncFunctionComponent6 = new DoubleAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                        }
                    } else {
                        untypedAsyncFunctionComponent6 = new BoolAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                    }
                } else {
                    untypedAsyncFunctionComponent6 = new IntAsyncFunctionComponent("confirmActiveResponse", anyTypeArr6, function16);
                }
                asyncFunctionWithPromiseComponent3 = untypedAsyncFunctionComponent6;
            }
            moduleDefinitionBuilder7.getAsyncFunctions().put("confirmActiveResponse", asyncFunctionWithPromiseComponent3);
            asyncFunctionWithPromiseComponent3.runOnQueue(Queues.MAIN);
            UntypedAsyncFunctionComponent untypedAsyncFunctionComponent15 = new UntypedAsyncFunctionComponent("cancelActive", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$4
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    UssdSession.INSTANCE.cancel("Cancelado pelo utilizador");
                    return Unit.INSTANCE;
                }
            });
            moduleDefinitionBuilder.getAsyncFunctions().put("cancelActive", untypedAsyncFunctionComponent15);
            untypedAsyncFunctionComponent15.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getActiveResult", new UntypedAsyncFunctionComponent("getActiveResult", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$5
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    return UssdSession.INSTANCE.snapshot();
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getHistory", new UntypedAsyncFunctionComponent("getHistory", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$6
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    UssdStorage ussdStorage = UssdStorage.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return ussdStorage.history(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getRemoteConfig", new UntypedAsyncFunctionComponent("getRemoteConfig", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$7
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    UssdRemoteAgent ussdRemoteAgent = UssdRemoteAgent.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return ussdRemoteAgent.config(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder8 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent4 = new AsyncFunctionWithPromiseComponent("configureRemote", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$25
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        UssdRemoteAgent ussdRemoteAgent = UssdRemoteAgent.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        ussdRemoteAgent.configure(reactContext, new JSONObject(str));
                        LacostePushService.sync(reactContext);
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters7 = moduleDefinitionBuilder8.getConverters();
                AnyType[] anyTypeArr7 = new AnyType[1];
                AnyType anyType16 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType16 == null) {
                    anyType16 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$26
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters7);
                }
                anyTypeArr7[0] = anyType16;
                Function1<Object[], Map<String, ? extends Object>> function17 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$27
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        UssdRemoteAgent ussdRemoteAgent = UssdRemoteAgent.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            Map<String, Object> result = ussdRemoteAgent.configure(reactContext, new JSONObject(str));
                            LacostePushService.sync(reactContext);
                            return result;
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent7 = new StringAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                                } else {
                                    untypedAsyncFunctionComponent7 = new UntypedAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                                }
                            } else {
                                untypedAsyncFunctionComponent7 = new FloatAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                            }
                        } else {
                            untypedAsyncFunctionComponent7 = new DoubleAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                        }
                    } else {
                        untypedAsyncFunctionComponent7 = new BoolAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                    }
                } else {
                    untypedAsyncFunctionComponent7 = new IntAsyncFunctionComponent("configureRemote", anyTypeArr7, function17);
                }
                asyncFunctionWithPromiseComponent4 = untypedAsyncFunctionComponent7;
            }
            moduleDefinitionBuilder8.getAsyncFunctions().put("configureRemote", asyncFunctionWithPromiseComponent4);
            moduleDefinitionBuilder.getAsyncFunctions().put("getRemoteStatus", new UntypedAsyncFunctionComponent("getRemoteStatus", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$8
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    return UssdRemoteAgent.INSTANCE.status();
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getClientesMbConfig", new UntypedAsyncFunctionComponent("getClientesMbConfig", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$9
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    ClientesMbAgent clientesMbAgent = ClientesMbAgent.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return clientesMbAgent.config(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder9 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent5 = new AsyncFunctionWithPromiseComponent("configureClientesMb", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$28
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        ClientesMbAgent.INSTANCE.configure(reactContext, new JSONArray(str));
                        AutomationService.Companion.reconcile(reactContext);
                        if (UssdAccessibilityService.Companion.getInstance() != null) {
                            UssdRemoteAgent.attach$default(UssdRemoteAgent.INSTANCE, reactContext, null, 2, null);
                        }
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters8 = moduleDefinitionBuilder9.getConverters();
                AnyType[] anyTypeArr8 = new AnyType[1];
                AnyType anyType17 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType17 == null) {
                    anyType17 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$29
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters8);
                }
                anyTypeArr8[0] = anyType17;
                Function1<Object[], List<? extends Map<String, ? extends Object>>> function18 = new Function1<Object[], List<? extends Map<String, ? extends Object>>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$30
                    @Override // kotlin.jvm.functions.Function1
                    public final List<? extends Map<String, ? extends Object>> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        List<Map<String, Object>> configure = ClientesMbAgent.INSTANCE.configure(reactContext, new JSONArray(str));
                        AutomationService.Companion.reconcile(reactContext);
                        if (UssdAccessibilityService.Companion.getInstance() != null) {
                            UssdRemoteAgent.attach$default(UssdRemoteAgent.INSTANCE, reactContext, null, 2, null);
                        }
                        return configure;
                    }
                };
                if (!Intrinsics.areEqual(List.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(List.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(List.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(List.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(List.class, String.class)) {
                                    untypedAsyncFunctionComponent8 = new StringAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                                } else {
                                    untypedAsyncFunctionComponent8 = new UntypedAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                                }
                            } else {
                                untypedAsyncFunctionComponent8 = new FloatAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                            }
                        } else {
                            untypedAsyncFunctionComponent8 = new DoubleAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                        }
                    } else {
                        untypedAsyncFunctionComponent8 = new BoolAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                    }
                } else {
                    untypedAsyncFunctionComponent8 = new IntAsyncFunctionComponent("configureClientesMb", anyTypeArr8, function18);
                }
                asyncFunctionWithPromiseComponent5 = untypedAsyncFunctionComponent8;
            }
            moduleDefinitionBuilder9.getAsyncFunctions().put("configureClientesMb", asyncFunctionWithPromiseComponent5);
            asyncFunctionWithPromiseComponent5.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getClientesMbStatus", new UntypedAsyncFunctionComponent("getClientesMbStatus", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$10
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    ClientesMbAgent clientesMbAgent = ClientesMbAgent.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return clientesMbAgent.status(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getVoiceSettings", new UntypedAsyncFunctionComponent("getVoiceSettings", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$11
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    ReceiptVoiceSettings receiptVoiceSettings = ReceiptVoiceSettings.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return receiptVoiceSettings.view(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder10 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent6 = new AsyncFunctionWithPromiseComponent("configureVoiceSettings", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$31
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        ReceiptVoiceSettings receiptVoiceSettings = ReceiptVoiceSettings.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        receiptVoiceSettings.configure(reactContext, new JSONObject(str));
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters9 = moduleDefinitionBuilder10.getConverters();
                AnyType[] anyTypeArr9 = new AnyType[1];
                AnyType anyType18 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType18 == null) {
                    anyType18 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$32
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters9);
                }
                anyTypeArr9[0] = anyType18;
                Function1<Object[], Map<String, ? extends Object>> function19 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$33
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        ReceiptVoiceSettings receiptVoiceSettings = ReceiptVoiceSettings.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return receiptVoiceSettings.configure(reactContext, new JSONObject(str));
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent9 = new StringAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                                } else {
                                    untypedAsyncFunctionComponent9 = new UntypedAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                                }
                            } else {
                                untypedAsyncFunctionComponent9 = new FloatAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                            }
                        } else {
                            untypedAsyncFunctionComponent9 = new DoubleAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                        }
                    } else {
                        untypedAsyncFunctionComponent9 = new BoolAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                    }
                } else {
                    untypedAsyncFunctionComponent9 = new IntAsyncFunctionComponent("configureVoiceSettings", anyTypeArr9, function19);
                }
                asyncFunctionWithPromiseComponent6 = untypedAsyncFunctionComponent9;
            }
            moduleDefinitionBuilder10.getAsyncFunctions().put("configureVoiceSettings", asyncFunctionWithPromiseComponent6);
            asyncFunctionWithPromiseComponent6.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getNotificationStatus", new UntypedAsyncFunctionComponent("getNotificationStatus", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$12
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return nativeNotifications.status(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getNotificationHistory", new UntypedAsyncFunctionComponent("getNotificationHistory", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$13
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return nativeNotifications.history(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder11 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent7 = new AsyncFunctionWithPromiseComponent("configureNotificationAccount", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$34
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        nativeNotifications.account(reactContext, new JSONObject(str));
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters10 = moduleDefinitionBuilder11.getConverters();
                AnyType[] anyTypeArr10 = new AnyType[1];
                AnyType anyType19 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType19 == null) {
                    anyType19 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$35
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters10);
                }
                anyTypeArr10[0] = anyType19;
                Function1<Object[], Map<String, ? extends Object>> function110 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$36
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return nativeNotifications.account(reactContext, new JSONObject(str));
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent10 = new StringAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                                } else {
                                    untypedAsyncFunctionComponent10 = new UntypedAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                                }
                            } else {
                                untypedAsyncFunctionComponent10 = new FloatAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                            }
                        } else {
                            untypedAsyncFunctionComponent10 = new DoubleAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                        }
                    } else {
                        untypedAsyncFunctionComponent10 = new BoolAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                    }
                } else {
                    untypedAsyncFunctionComponent10 = new IntAsyncFunctionComponent("configureNotificationAccount", anyTypeArr10, function110);
                }
                asyncFunctionWithPromiseComponent7 = untypedAsyncFunctionComponent10;
            }
            moduleDefinitionBuilder11.getAsyncFunctions().put("configureNotificationAccount", asyncFunctionWithPromiseComponent7);
            asyncFunctionWithPromiseComponent7.runOnQueue(Queues.MAIN);
            UntypedAsyncFunctionComponent untypedAsyncFunctionComponent16 = new UntypedAsyncFunctionComponent("clearNotificationAccount", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$14
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    nativeNotifications.logout(reactContext);
                    return Unit.INSTANCE;
                }
            });
            moduleDefinitionBuilder.getAsyncFunctions().put("clearNotificationAccount", untypedAsyncFunctionComponent16);
            untypedAsyncFunctionComponent16.runOnQueue(Queues.MAIN);
            ModuleDefinitionBuilder moduleDefinitionBuilder12 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent8 = new AsyncFunctionWithPromiseComponent("configureNotifications", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$37
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        nativeNotifications.configure(reactContext, new JSONObject(str));
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters11 = moduleDefinitionBuilder12.getConverters();
                AnyType[] anyTypeArr11 = new AnyType[1];
                AnyType anyType20 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType20 == null) {
                    anyType20 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$38
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters11);
                }
                anyTypeArr11[0] = anyType20;
                Function1<Object[], Map<String, ? extends Object>> function111 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$39
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        NativeNotifications nativeNotifications = NativeNotifications.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return nativeNotifications.configure(reactContext, new JSONObject(str));
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent11 = new StringAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                                } else {
                                    untypedAsyncFunctionComponent11 = new UntypedAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                                }
                            } else {
                                untypedAsyncFunctionComponent11 = new FloatAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                            }
                        } else {
                            untypedAsyncFunctionComponent11 = new DoubleAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                        }
                    } else {
                        untypedAsyncFunctionComponent11 = new BoolAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                    }
                } else {
                    untypedAsyncFunctionComponent11 = new IntAsyncFunctionComponent("configureNotifications", anyTypeArr11, function111);
                }
                asyncFunctionWithPromiseComponent8 = untypedAsyncFunctionComponent11;
            }
            moduleDefinitionBuilder12.getAsyncFunctions().put("configureNotifications", asyncFunctionWithPromiseComponent8);
            asyncFunctionWithPromiseComponent8.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getOutgoingSmsStatus", new UntypedAsyncFunctionComponent("getOutgoingSmsStatus", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$15
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    OutgoingSmsAgent outgoingSmsAgent = OutgoingSmsAgent.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return outgoingSmsAgent.view(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("getOutgoingSmsHistory", new UntypedAsyncFunctionComponent("getOutgoingSmsHistory", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$16
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    OutgoingSmsAgent outgoingSmsAgent = OutgoingSmsAgent.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return outgoingSmsAgent.history(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder13 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent9 = new AsyncFunctionWithPromiseComponent("configureOutgoingSms", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$40
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        OutgoingSmsAgent outgoingSmsAgent = OutgoingSmsAgent.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        outgoingSmsAgent.configure(reactContext, new JSONObject(str));
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters12 = moduleDefinitionBuilder13.getConverters();
                AnyType[] anyTypeArr12 = new AnyType[1];
                AnyType anyType21 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType21 == null) {
                    anyType21 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$41
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters12);
                }
                anyTypeArr12[0] = anyType21;
                Function1<Object[], Map<String, ? extends Object>> function112 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$42
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        OutgoingSmsAgent outgoingSmsAgent = OutgoingSmsAgent.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return outgoingSmsAgent.configure(reactContext, new JSONObject(str));
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent12 = new StringAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                                } else {
                                    untypedAsyncFunctionComponent12 = new UntypedAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                                }
                            } else {
                                untypedAsyncFunctionComponent12 = new FloatAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                            }
                        } else {
                            untypedAsyncFunctionComponent12 = new DoubleAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                        }
                    } else {
                        untypedAsyncFunctionComponent12 = new BoolAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                    }
                } else {
                    untypedAsyncFunctionComponent12 = new IntAsyncFunctionComponent("configureOutgoingSms", anyTypeArr12, function112);
                }
                asyncFunctionWithPromiseComponent9 = untypedAsyncFunctionComponent12;
            }
            moduleDefinitionBuilder13.getAsyncFunctions().put("configureOutgoingSms", asyncFunctionWithPromiseComponent9);
            asyncFunctionWithPromiseComponent9.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getSmsConfig", new UntypedAsyncFunctionComponent("getSmsConfig", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$17
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    SmsSettings smsSettings = SmsSettings.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return smsSettings.view(reactContext);
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            ModuleDefinitionBuilder moduleDefinitionBuilder14 = moduleDefinitionBuilder;
            if (Intrinsics.areEqual(String.class, Promise.class)) {
                asyncFunctionWithPromiseComponent10 = new AsyncFunctionWithPromiseComponent("configureSms", new AnyType[0], new Function2<Object[], Promise, Unit>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$43
                    /* JADX WARN: Multi-variable type inference failed */
                    /* renamed from: invoke, reason: avoid collision after fix types in other method */
                    public final void invoke2(Object[] objArr, Promise promise) {
                        Intrinsics.checkNotNullParameter(objArr, "<unused var>");
                        Intrinsics.checkNotNullParameter(promise, "promise");
                        String str = (String) promise;
                        SmsSettings smsSettings = SmsSettings.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext == null) {
                            throw new IllegalStateException("Android context unavailable".toString());
                        }
                        smsSettings.configure(reactContext, new JSONObject(str));
                    }

                    @Override // kotlin.jvm.functions.Function2
                    public /* bridge */ /* synthetic */ Unit invoke(Object[] objArr, Promise promise) {
                        invoke2(objArr, promise);
                        return Unit.INSTANCE;
                    }
                });
            } else {
                TypeConverterProvider converters13 = moduleDefinitionBuilder14.getConverters();
                AnyType[] anyTypeArr13 = new AnyType[1];
                AnyType anyType22 = AnyTypeProvider.INSTANCE.getTypesMap().get(new Pair(Reflection.getOrCreateKotlinClass(String.class), false));
                if (anyType22 == null) {
                    anyType22 = new AnyType(new LazyKType(Reflection.getOrCreateKotlinClass(String.class), false, new Function0<KType>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$44
                        @Override // kotlin.jvm.functions.Function0
                        public final KType invoke() {
                            return Reflection.typeOf(String.class);
                        }
                    }), converters13);
                }
                anyTypeArr13[0] = anyType22;
                Function1<Object[], Map<String, ? extends Object>> function113 = new Function1<Object[], Map<String, ? extends Object>>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunction$45
                    @Override // kotlin.jvm.functions.Function1
                    public final Map<String, ? extends Object> invoke(Object[] objArr) {
                        Intrinsics.checkNotNullParameter(objArr, "<destruct>");
                        String str = (String) objArr[0];
                        SmsSettings smsSettings = SmsSettings.INSTANCE;
                        Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                        if (reactContext != null) {
                            return smsSettings.configure(reactContext, new JSONObject(str));
                        }
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                };
                if (!Intrinsics.areEqual(Map.class, Integer.TYPE)) {
                    if (!Intrinsics.areEqual(Map.class, Boolean.TYPE)) {
                        if (!Intrinsics.areEqual(Map.class, Double.TYPE)) {
                            if (!Intrinsics.areEqual(Map.class, Float.TYPE)) {
                                if (Intrinsics.areEqual(Map.class, String.class)) {
                                    untypedAsyncFunctionComponent13 = new StringAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                                } else {
                                    untypedAsyncFunctionComponent13 = new UntypedAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                                }
                            } else {
                                untypedAsyncFunctionComponent13 = new FloatAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                            }
                        } else {
                            untypedAsyncFunctionComponent13 = new DoubleAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                        }
                    } else {
                        untypedAsyncFunctionComponent13 = new BoolAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                    }
                } else {
                    untypedAsyncFunctionComponent13 = new IntAsyncFunctionComponent("configureSms", anyTypeArr13, function113);
                }
                asyncFunctionWithPromiseComponent10 = untypedAsyncFunctionComponent13;
            }
            moduleDefinitionBuilder14.getAsyncFunctions().put("configureSms", asyncFunctionWithPromiseComponent10);
            asyncFunctionWithPromiseComponent10.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("getSmsHistory", new UntypedAsyncFunctionComponent("getSmsHistory", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$18
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    SmsStore.Companion companion = SmsStore.Companion;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext != null) {
                        return companion.get(reactContext).history();
                    }
                    throw new IllegalStateException("Android context unavailable".toString());
                }
            }));
            UntypedAsyncFunctionComponent untypedAsyncFunctionComponent17 = new UntypedAsyncFunctionComponent("processPendingSms", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$19
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    if (!SmsSettings.INSTANCE.enabled(reactContext)) {
                        throw new IllegalArgumentException("Ative o encaminhamento ou confirmação SMS em Configurar; a fila está conservada".toString());
                    }
                    if (!SmsSettings.INSTANCE.smsPermission(reactContext)) {
                        throw new IllegalArgumentException("Conceda a permissão SMS nas definições do aplicativo".toString());
                    }
                    AutomationService.Companion.reconcile(reactContext);
                    SmsForwarder.kick$default(SmsForwarder.INSTANCE, reactContext, null, 2, null);
                    return SmsSettings.INSTANCE.view(reactContext);
                }
            });
            moduleDefinitionBuilder.getAsyncFunctions().put("processPendingSms", untypedAsyncFunctionComponent17);
            untypedAsyncFunctionComponent17.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("clearSmsHistory", new UntypedAsyncFunctionComponent("clearSmsHistory", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$20
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    SmsStore.Companion companion = SmsStore.Companion;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    companion.get(reactContext).clearFinished();
                    return Unit.INSTANCE;
                }
            }));
            UntypedAsyncFunctionComponent untypedAsyncFunctionComponent18 = new UntypedAsyncFunctionComponent("pauseAutomation", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$21
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    SmsSettings smsSettings = SmsSettings.INSTANCE;
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    smsSettings.pause(reactContext);
                    return Unit.INSTANCE;
                }
            });
            moduleDefinitionBuilder.getAsyncFunctions().put("pauseAutomation", untypedAsyncFunctionComponent18);
            untypedAsyncFunctionComponent18.runOnQueue(Queues.MAIN);
            moduleDefinitionBuilder.getAsyncFunctions().put("openBatterySettings", new UntypedAsyncFunctionComponent("openBatterySettings", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$22
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    reactContext.startActivity(new Intent("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS").addFlags(268435456));
                    return Unit.INSTANCE;
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("openAppSettings", new UntypedAsyncFunctionComponent("openAppSettings", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$23
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    reactContext.startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + reactContext.getPackageName())).addFlags(268435456));
                    return Unit.INSTANCE;
                }
            }));
            moduleDefinitionBuilder.getAsyncFunctions().put("openNotificationSettings", new UntypedAsyncFunctionComponent("openNotificationSettings", new AnyType[0], new Function1<Object[], Object>() { // from class: expo.modules.mozussd.MozUssdModule$definition$lambda$45$$inlined$AsyncFunctionWithoutArgs$24
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object[] it) {
                    Intent intent;
                    Intrinsics.checkNotNullParameter(it, "it");
                    Context reactContext = MozUssdModule.this.getAppContext().getReactContext();
                    if (reactContext == null) {
                        throw new IllegalStateException("Android context unavailable".toString());
                    }
                    if (Build.VERSION.SDK_INT >= 26) {
                        intent = new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", reactContext.getPackageName());
                    } else {
                        intent = new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + reactContext.getPackageName()));
                    }
                    Intrinsics.checkNotNull(intent);
                    reactContext.startActivity(intent.addFlags(268435456));
                    return Unit.INSTANCE;
                }
            }));
            return moduleDefinitionBuilder.buildModule();
        } finally {
            Trace.endSection();
        }
    }
}
