# الكامل-خزنة الشبكة (Alkamel Network Vault)

تطبيق أندرويد متكامل يعمل بالكامل بدون إنترنت (**Offline-First**) لإدارة أجهزة الشبكة وحسابات الدخول (MikroTik، Ubiquiti، الراوترات، FTP، والمواقع)، مبني بلغة **Kotlin 100%** و **Jetpack Compose (Material 3)** و **Room Database** مع **KSP** وخدمة الملء التلقائي **Android AutofillService**.

## الهوية التقنية
- **الاسم:** الكامل-خزنة الشبكة
- **Package Name:** `com.alkamel.networkvault`
- **المستودع:** `mohammedkamelkamel-tech/Alkamel-data`
- **قاعدة البيانات المحلية:** Room (`alkamel_vault.db`) بجدولي `devices` و `credentials` مع ربط `ForeignKey` (`CASCADE Delete`).
- **الأمان:** قفل بالبصمة (`BiometricPrompt`) + رمز PIN احتياطي (4 أرقام مشفرة عبر `EncryptedSharedPreferences` و SHA-256).
- **الاستيراد والنسخ الاحتياطي:** استيراد ذكي من Google Chrome Passwords (`.csv`) مع تجميع وتصنيف تلقائي ومعاينة قبل الحفظ، وتصدير/استعادة بصيغتي `.json` و `.db` عبر Storage Access Framework.
- **الملء التلقائي:** `VaultAutofillService` مسجل في `AndroidManifest.xml` للعمل مباشرة داخل متصفح Chrome.

## البناء التلقائي لملف APK عبر GitHub Actions
يحتوي المستودع على ملف `.github/workflows/build-android.yml` مضبوط باستخدام:
- Java 17 (Temurin) + Gradle 8.9 + AGP 8.7.2 + Kotlin 2.0.21 + KSP
- بناء `assembleDebug` و `assembleRelease` الموقّع تلقائياً
- رفع ملفات `.apk` النهائية فقط لمدة احتفاظ `retention-days: 3` لتجنب امتلاء مساحة التخزين.
