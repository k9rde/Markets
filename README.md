# Markets — تطبيق أسواقي لإدارة وجرد الأسواق

تطبيق أندرويد متكامل لإدارة وجرد السوبرماركت والمتاجر بواجهة **Liquid Glass** عصرية تدعم اللغة العربية (RTL) والوضعين النهاري والليلي.

---

## المميزات الرئيسية

- **تتبع الصلاحية والتنبيهات الذكية:** متابعة تواريخ الإنتاج والانتهاء مع تحذير مبكر (قبل أسبوعين) وإنذار أخير عاجل (قبل أسبوع)، قابلة للتخصيص من الإعدادات مع إشعارات النظام.
- **تتبع الدفعات المتعددة (FEFO):** تجميع الدفعات لنفس الصنف وتمييز الدفعة الأقرب انتهاءً بأولوية البيع.
- **ماسح الباركود بالكاميرا:** مسح فوري عبر الكاميرا مع دعم الفلاش للإضافة السريعة، البحث في المخزون، والجرد الفعلي.
- **أقسام الأسواق والتصفح السريع:** تنظيم المنتجات عبر أقسام السوبرماركت (الحلويات، الألبان، الأجبان، اللحوم، المثلجات، المشروبات الغازية والطبيعية، المنظفات، المواد المنزلية...) مع عرض منتجات كل قسم مباشرة في الصفحة الرئيسية.
- **الجرد الفعلي وسجل الحركات:** مطابقة الكميات الفعلية مع المسجلة وحساب الفروقات وتوثيق جميع حركات التوريد والصرف والإتلاف.
- **دفتر الديون مع التذكير عبر واتساب:** تسجيل ديون الزبائن ومستحقات الموردين، الدفعات الجزئية، وإرسال تذكير جاهز عبر واتساب بضغطة زر.
- **المصروفات وصافي الربح:** تسجيل المصروفات التشغيلية وحساب صافي الربح التقديري مع تصدير ومشاركة التقارير.
- **سعر صرف الدولار اليومي (السوق العراقي):** تحديث تلقائي عند الدخول للتطبيق مع عرض سعر الدولار وسعر الـ 100 دولار وحاسبة تحويل فورية.
- **الحماية والخصوصية:** قفل التطبيق أو الأقسام الحساسة برمز سري من 4 أرقام أو بالبصمة / الوجه.
- **العمل السحابي والمحلي:** تسجيل الدخول بحساب Google للمزامنة السحابية عبر Firebase Firestore، أو العمل محلياً بوضع الضيف دون إنترنت عبر Room.

---

## التقنيات المستخدمة (Tech Stack)

- **اللغة والواجهة:** Kotlin • Jetpack Compose • Material Design 3
- **المعمارية:** MVVM + StateFlow + Coroutines
- **قاعدة البيانات والمصادقة:** Firebase Firestore • Firebase Auth (Google Sign-In via Credential Manager) • Room (Guest/Offline Mode) • DataStore Preferences
- **الكاميرا والماسح الضوئي:** CameraX • Google ML Kit Barcode Scanning
- **الأمان:** AndroidX Biometric • SHA-256 PIN Hashing
- **الشبكة:** OkHttp

---

## Overview (English)

**Markets (أسواقي)** is a modern Android supermarket inventory and store management application built with **Kotlin** and **Jetpack Compose** using a **Liquid Glass** design system.

### Key Capabilities
- **Inventory & Expiry Tracking:** Production/expiration date tracking with configurable early (14-day) and final (7-day) warnings and system notifications.
- **FEFO Multi-Batch Support:** Group product batches and prioritize soonest-to-expire stock.
- **Camera Barcode Scanner:** Fast scanning with torch support via CameraX and ML Kit.
- **Debts & WhatsApp Reminders:** Customer/supplier debt ledger with partial settlements and one-tap WhatsApp reminders.
- **Expenses & Net Profit:** Expense categorization, net profit calculation, and shareable text/CSV reports.
- **Daily USD Exchange Rate & App Lock:** Automatic daily rate updates with quick converter, plus 4-digit PIN and Biometric lock protection.
- **Dual Persistence:** Google Sign-In with Cloud Firestore sync and offline Guest mode backed by Room.
