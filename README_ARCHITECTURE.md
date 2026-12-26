# X Clone Pro — المعمارية التقنية ودليل التوافق والبناء

## 1. المعمارية المختارة لنظام Android 12–15 وواجهة Infinix XOS (دون Root)

بعد تقييم قيود Android 14/15 الأمنية (حظر Dynamic Code Loading القابل للتعديل، قيود Hidden APIs، وفحص Play Integrity)، تم اختيار معمارية هجينة رسمية وآمنة بالكامل لا تتطلب Root أو خدمات XOS الخاصة:

1. **مساحات الويب المعزولة متعددة العمليات (`WEB_SANDBOX`)**:
   - 8 عمليات Android مستقلة (`:clone_slot_1` .. `:clone_slot_8`) معرّفة في `AndroidManifest.xml`.
   - كل عملية تُفعّل `WebView.setDataDirectorySuffix("xclone_slot_N")` داخل `XCloneApplication.onCreate()`.
   - النتيجة: عزل فعلي على مستوى مجلدات النظام للـ Cookies وLocalStorage وIndexedDB والكاش، مع بطاقات مستقلة لكل نسخة داخل قائمة التطبيقات الأخيرة (Recents)، وقناة إشعارات مستقلة (`NotificationChannel`) لكل نسخة، وإمكانية قفل كل نسخة برمز PIN (مشفّر بـ SHA-256 محلياً).
2. **ملف العمل الرسمي من Android (`MANAGED_PROFILE`)**:
   - يستخدم `DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE` مع `XCloneDeviceAdminReceiver` لإنشاء مساحة مستخدم منفصلة على مستوى نواة Android لتشغيل التطبيقات الأصلية (مثل واتساب، الألعاب، والتطبيقات البنكية) بحساب ثانٍ دون أي تعديل على ملف APK الأصلي.
   - يستخدم `UserManager` و`LauncherApps` لاكتشاف وتشغيل التطبيقات داخل ملف العمل أو أي ملف مستخدم ثانوي موجود مسبقاً على الجهاز.

## 2. حدود التوافق الموثقة بشفافية

- **التطبيقات المدعومة بالكامل (مساحات ويب متعددة + ملف العمل)**: WhatsApp Web، Telegram Web، Instagram، Facebook، Messenger، X، Gmail، Outlook، Discord، Reddit، TikTok، YouTube، LinkedIn، GitHub، Notion، وأي خدمة ويب HTTPS مخصصة.
- **التطبيقات الأصلية الأخرى**: عبر ملف العمل الرسمي (حساب ثانٍ واحد إضافي لكل جهاز حسب قيود نظام Android بدون Root).
- **التطبيقات المحمية والمصنفة كمقيدة**: التطبيقات البنكية والمحافظ وتطبيقات المصادقة والألعاب ذات مكافحة الغش (Play Integrity / Hardware Attestation) يتم وسمها بوضوح لتجنب تعطل الحسابات أو حظرها.

## 3. الخصوصية والأمان

- تخزين محلي بالكامل عبر **Room SQLite** و**DataStore Preferences**.
- **صفر خوادم خارجية**: لا تُرسل أي كلمات مرور أو جلسات أو تحليلات خارج الجهاز.
- تعطيل النسخ السحابي التلقائي (`android:allowBackup="false"` وقواعد `data_extraction_rules.xml` / `backup_rules.xml`) لمنع رفع ملفات الجلسات المعزولة.
- عدم قبول شهادات SSL غير الموثقة داخل الحاويات المعزولة.

## 4. البناء والاختبار

```bash
# بناء نسخة Debug APK
./gradlew :app:assembleDebug

# تشغيل اختبارات Robolectric المحلية للتحقق من العزل والمنطق الأساسي
./gradlew :app:testDebugUnitTest
```

لأفضل ثبات على هواتف **Infinix XOS**، افتح تبويب **الإعدادات ← تحسين البطارية والأداء (XOS)** واستثنِ `X Clone Pro` لمنع إيقاف العمليات المعزولة في الخلفية.
