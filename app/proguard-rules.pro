# Keep Room entities and DAOs
-keep class com.alkamel.networkvault.data.local.** { *; }
-keep class com.alkamel.networkvault.data.model.** { *; }

# Keep AutofillService
-keep class com.alkamel.networkvault.autofill.AlkamelAutofillService { *; }

# Keep AndroidX Security Crypto Tink primitives
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# Keep Biometric callbacks
-keepclassmembers class * extends androidx.biometric.BiometricPrompt$AuthenticationCallback {
    public *;
}
