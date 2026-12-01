# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep references to view binding generated classes
-dontwarn androidx.databinding.**
-keep class androidx.databinding.** { *; }

# Keep BottomNavigationView
-keep class com.google.android.material.bottomnavigation.** { *; }

# Keep CardView
-keep class androidx.cardview.widget.** { *; }

# Keep Coroutines
-keep class kotlinx.coroutines.** { *; }