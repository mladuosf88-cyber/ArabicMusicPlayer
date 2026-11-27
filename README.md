# مشغل الموسيقى العربي

تطبيق Android أصلي بـ Kotlin وJetpack Compose مع تخطيط RTL. يطلب إذن قراءة الصوت المناسب لإصدار Android، ثم يبحث في MediaStore عن ملفات MP3 على الجهاز في الخلفية ويعرضها في قائمة محلية. تشغيل الملفات والتنقل بينها يتم عبر AndroidX Media3 ExoPlayer. لا يطلب التطبيق إذن الإنترنت ولا يستخدم روابط صوتية خارجية.

## الإصدار 1.2

تتضمن الواجهة وجهات مستقلة للأغاني والمفضلة والإعدادات. تُحفظ المفضلة محلياً باستخدام Room، ويمكن تشغيل الأغاني أو إزالتها من شاشة المفضلة. كما تشمل الإعدادات أربعة أنماط بصرية وألواناً أساسية قابلة للتغيير ومفتاحاً للمظهر الفاتح/الداكن. واجهة Windows 11 تحتفظ بزواياها المستديرة الحالية مع طبقات شفافة وضبابية مستوحاة من Acrylic.

اتجاهات أزرار السابق/التالي متوافقة مع تخطيط RTL: «التالي» على اليمين و«السابق» على اليسار. يتعامل زر الرجوع مع الانتقال من المفضلة والإعدادات إلى الأغاني. تدعم الواجهة الرسم edge-to-edge مع إبعاد المحتوى عن مناطق أشرطة النظام. يتضمن المشروع معاينات Compose وأيقونة adaptive.

## التشغيل

افتح المشروع في Android Studio بإصدار يدعم Android Gradle Plugin 8.10.1، ثم شغّله على محاكي أو جهاز Android 7.0 (API 24) أو أحدث. يحتاج التطبيق إلى ملفات MP3 محفوظة على الجهاز كي تظهر في المكتبة. تشغيل ملف يتطلب منح إذن قراءة الصوت عند أول فتح.

## البناء والتنزيل

يعمل GitHub Actions تلقائياً عند الدفع إلى الفرع `main`، أو يمكن بدء البناء يدوياً من تبويب Actions عبر `Build Android APK and publish v1.2`. يرفع الـWorkflow نسخة Artifact للبناء، ثم ينشئ أو يحدّث GitHub Release بالوسم `v1.2` ويرفق `app-debug.apk` مباشرةً دون ضغط.

صفحة الإصدارات: https://github.com/mladuosf88-cyber/ArabicMusicPlayer/releases/tag/v1.2

## مراجع التصميم

- [إرشادات Material 3 لشريط التنقل](https://m3.material.io/components/navigation-bar/guidelines)
- [إرشادات Material 3 للكثافة وأهداف اللمس](https://m3.material.io/foundations/layout/grids-spacing/density)
- [إرشادات Windows Fluent للهندسة الهندسية للعناصر](https://learn.microsoft.com/en-us/windows/apps/design/signature-experiences/geometry)
- [إرشادات Windows Acrylic](https://learn.microsoft.com/en-us/windows/apps/design/style/acrylic)
- [أيقونات Android التكيفية في Compose](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive)
