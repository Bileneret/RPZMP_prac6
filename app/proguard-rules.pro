# Правила R8 для release-збірки (ПЗ27).

# Retrofit описує інтерфейси через рефлексію та анотації.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# DTO для Gson: поля читаються за назвами, тому їх не можна перейменовувати.
-keep class ua.kpi.iot_lighting.prac6.data.remote.dto.** { *; }
-keep class ua.kpi.iot_lighting.prac6.domain.model.** { *; }

# Room генерує реалізації DAO у тому ж пакеті.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }

# Coil 3 використовує ServiceLoader для декодерів.
-keep class coil3.** { *; }
-dontwarn coil3.**

# MPAndroidChart малює через рефлексію ValueFormatter у деяких режимах.
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# Google Maps SDK підключається через Play Services.
-keep class com.google.android.gms.maps.** { *; }
-dontwarn com.google.android.gms.**

# WorkManager створює Worker за іменем класу.
-keep class ua.kpi.iot_lighting.prac6.data.notification.AlertReminderWorker { *; }
