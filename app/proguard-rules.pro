# ProGuard / R8 rules for Honda H'ness Companion
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class com.achudh.hnesscompanion.data.entity.** { *; }
-keep class com.achudh.hnesscompanion.data.dao.** { *; }

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# Navigation arguments & ViewBinding
-keepnames class * extends androidx.fragment.app.Fragment
-keepclassmembers class * implements androidx.viewbinding.ViewBinding {
    public static *** inflate(...);
    public static *** bind(...);
}
