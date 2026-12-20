# ميدان

## الاتصال بأودو
- يدخل الموظف رابط أودو واسم المستخدم ومفتاح API مرة واحدة، ويُحفظ مشفرًا على الهاتف. يتصل التطبيق بأودو مباشرة (JSON-2) بصلاحيات المستخدم نفسه.
- العملاء من res.partner، والصندوق لكل عملة من اليوميات النقدية.
- سند التحصيل: سطر في دفعة سندات القبض (x_payment_bulk_receipt_line) داخل مسودة يومية لكل موظف ويوم وعملة.
- توريد المعلقات: x_pending_bulk_deposit_line في نفس الدفعة. صورة الإخلاء: مرفق على الدفعة. الإيداع والمصروف والمتابعة: ملاحظات على الدفعة.
- كل سجل يحمل "ميدان <uuid>" فلا يتكرر عند إعادة الإرسال. لا ترحيل محاسبي، كل شيء مسودة.

## التحديث من جيت هاب
- كل دفع إلى main برقم إصدار جديد (versionCode و versionName في AndroidManifest.xml) يبني التطبيق ويوقّعه وينشره في Releases مع latest.json.
- التطبيق يفحص التحديثات تلقائيًا عند فتحه ومن زر "التحديثات"، ينزّل الملف ويتحقق من بصمته وتوقيعه ثم يفتح المثبّت. السجلات تبقى.
- سر واحد في المستودع: MIDAN_SIGNING_KEY (المفتاح الخاص، 64 حرفًا). الشهادة العامة midan-cert.pem مرفوعة ويُبنى منها ملف التوقيع أثناء البناء. لا ترفع المفتاح الخاص أبدًا.
- بصمة شهادة التوقيع الجديدة (SHA-256): 9C:83:31:4F:EA:58:1E:6B:47:D7:D2:86:0F:07:9E:01:0C:97:26:07:1B:59:6A:64:A0:08:A8:39:91:B9:A8:5A

1.7.0: التحديث من إصدارات جيت هاب بدل Supabase، وفحص تلقائي عند الفتح. توقيع جديد، يتطلب حذف النسخة القديمة مرة واحدة.

نسخة تجربة. لا تستخدم بيانات فعلية. الحركات والصور محفوظة على الهاتف في SQLite بمحتوى مشفّر بمفتاح Android Keystore. حذف التطبيق أو بياناته يفقد السجلات المحلية. تحديث التطبيق بنفس الحزمة والتوقيع يحافظ على المخزن. دخول التجربة يستمر سبعة أيام. احتفظ بملف التفعيل الخاص بك.
عند المزامنة يستورد التطبيق سجلات الاختبار السابقة مرة واحدة ويستبعدها من إجمالي اليوم. لا يرسل الحركات إلا بعد فحص جاهزية الوجهة. يظل السجل معلقًا حتى يصل رقم مسودة من أودو مطابق لمعرف الحركة. لا يوجد ترحيل محاسبي.
## Build
Linux JRE 21, zip, ECJ 3.39 as SDK/ecj.jar, Android platform 35 in SDK/android-35 and build tools 35 in SDK/android-15. Run SIGN_DIR=/private/path SDK=/tmp/sdk bash build.sh with private midan.p12 and pass. Verify SHA256 signing certificate shown above. Never publish signing secrets. Run python test_report.py with org.json 20240303 in /tmp/sdk/json.jar.
## Deployment
schema.sql and test.sql describe historical v1 only. migration.sql replaces the writer with read-only legacy access. Do not reapply v1. bridge.ts is the midan-bridge function with its own ticket validation. No operational payload persistence. Release metadata and APK, test access digest and two legacy samples remain on Supabase.
MIDAN_TEST_ENDPOINT and MIDAN_TEST_SECRET remain unset. Before enabling check/submit, implement and test the Odoo test receiver (HTTPS, employee-scoped, company 1, verified account and journal, unique UUID, duplicate checks, draft only, authorized attachments). Expected response environment=odoo_test, employee, ready or uuid, odoo_id and state=draft. gateway.py is a historical prototype, incompatible with this contract. Never point test tickets at live Odoo.
Multi-customer receipt and settlement batches use a single SQLite transaction. FIFO and specific references cover local balances only. Run python test_batch.py to exercise calculation methods with stub views.
Version 1.3.0: fixed navigation, currency dashboard, collapsible customer rows and inline validation. Native UI requires device checks.
1.4.0: test screens allow screenshots after activation. Report, pending settlement, attachments, history filtering. Test calculations with python test_interior.py. No production integration.
1.5.0: responsive panes, resizable windows, customer selection and batch review dialogs. test_adaptive.py checks sizing logic only.

1.6.0: نافذة سند واحدة، تحصيل جماعي مستقل، سجل العميل وتنزيل CSV محليًا. المورّد من هذا السند يساوي قيمة السند ناقص المعلّق؛ توريد المعلّقات السابقة يظل حركة منفصلة. لا تغييرات في بروتوكول المزامنة أو قاعدة الإنتاج.
