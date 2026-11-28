<div align="center">

<img src="app/src/main/res/drawable/ic_aswaqi_launcher_1795813580910.jpg" width="128" height="128" alt="Markets App Icon" />

# Markets — أسواقي

---

![Release](https://img.shields.io/badge/RELEASE-V1.0.0-0EA5E9?style=for-the-badge)
![Platform](https://img.shields.io/badge/PLATFORM-ANDROID-10B981?style=for-the-badge)
![Design](https://img.shields.io/badge/DESIGN-LIQUID%20GLASS-6366F1?style=for-the-badge)
![Stack](https://img.shields.io/badge/KOTLIN-JETPACK%20COMPOSE-F97316?style=for-the-badge)

</div>

<br/>

**Market inventory, reimagined. Different by design. Smooth by nature.**

**A complete store inventory & accounting hub, all in one app:** Smart expiry tracking for shelves, instant camera barcode scanning, FEFO batch control, customer debts, and net profit tracking — one tap away.

No clutter. No complexity. Just a gorgeous **Liquid Glass** interface built for RTL Arabic with crystal-clear Light & Dark themes, automatic daily Iraqi USD exchange rate sync, and seamless **Cloud + Offline** persistence.

**A fresh way to manage your market.**

<br/>

<div align="center">
  <img src="app/src/main/res/drawable/img_store_hero.jpg" width="100%" alt="Markets Store Showcase" />
</div>

<br/>

<table>
  <tr>
    <td width="25%" valign="top">
      <sub><b>Expiry Radar</b></sub><br/>
      <h3>Two-stage alerts.<br/>Zero dead stock.</h3>
      <p>Automatic warnings <b>14 days</b> before expiry and urgent final alerts <b>7 days</b> before, with system notifications.</p>
    </td>
    <td width="50%" valign="top" colspan="2">
      <sub><b>Liquid Glass + Inline Departments</b></sub><br/>
      <h3>Every department,<br/>right on Home.</h3>
      <p>Tap any market section — Sweets, Dairy, Cheese, Meats, Frozen, Soft & Natural Drinks, Cleaning, Household — to reveal its live items immediately with quick <b>+1 / -1</b> stock controls.</p>
    </td>
    <td width="25%" valign="top">
      <sub><b>CameraX + ML Kit</b></sub><br/>
      <h3>Scan barcodes<br/>in an instant.</h3>
      <p>Fast barcode scanning with torch toggle for adding items, searching inventory, and stocktaking.</p>
    </td>
  </tr>
  <tr>
    <td width="25%" valign="top">
      <sub><b>FEFO Tracking</b></sub><br/>
      <h3>Multi-batch<br/>sell priority.</h3>
      <p>Group products by item and highlight the earliest expiring batch (<b>FEFO</b>) automatically.</p>
    </td>
    <td width="25%" valign="top">
      <sub><b>Debts + WhatsApp</b></sub><br/>
      <h3>One-tap payment<br/>reminders.</h3>
      <p>Track customer & supplier balances, partial payments, and send ready WhatsApp reminders.</p>
    </td>
    <td width="25%" valign="top">
      <sub><b>Expenses & Profit</b></sub><br/>
      <h3>Know your true<br/>net profit.</h3>
      <p>Log daily store expenses across 7 categories and calculate real net profit after costs.</p>
    </td>
    <td width="25%" valign="top">
      <sub><b>Security & FX</b></sub><br/>
      <h3>PIN, Biometrics<br/>& Daily USD.</h3>
      <p>Protect sensitive ledgers with 4-digit PIN & fingerprint lock, plus daily auto-synced Iraqi USD rates.</p>
    </td>
  </tr>
</table>

---

<div dir="rtl">

## نبذة عن التطبيق (أسواقي — Markets)

**إدارة وجرد الأسواق، بأسلوب جديد كلياً. تصميم زجاجي عصري، وسلاسة فائقة.**

تطبيق متكامل لإدارة السوبرماركت والمحلات التجارية في مكان واحد:

- **رادار الصلاحية والتنبيهات:** تحذير مبكر قبل انتهاء الصلاحية بأسبوعين، وإنذار أخير قبل الانتهاء بأسبوع مع إشعارات فورية.
- **ماسح الباركود بالكاميرا:** مسح فوري مع الفلاش لإضافة الأصناف والبحث والجرد الفعلي.
- **تتبع الدفعات المتعددة (FEFO):** تجميع دفعات الصنف الواحد مع تمييز الدفعة الأقرب انتهاءً لأولوية البيع.
- **أقسام الأسواق التفاعلية:** تصفح منتجات كل قسم مباشرة أسفل شريط الأقسام في الصفحة الرئيسية.
- **دفتر الديون وتذكير واتساب:** متابعة ديون الزبائن والموردين مع الدفعات الجزئية وإرسال تذكير جاهز عبر واتساب.
- **المصروفات وصافي الربح:** تسجيل المصروفات اليومية وحساب صافي الربح الفعلي مع تقارير قابلة للمشاركة.
- **سعر صرف الدولار اليومي:** تحديث تلقائي عند الدخول للتطبيق مع عرض سعر الدولار وسعر الـ 100 دولار وحاسبة تحويل سريعة.
- **الحماية والخصوصية:** قفل التطبيق أو الأقسام الحساسة برمز سري وبصمة الإصبع أو الوجه.
- **سحابي ومحلي:** مزامنة سحابية عبر حساب Google مع Firebase Firestore، أو عمل محلي دون إنترنت بوضع الضيف عبر Room.

</div>

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin • Jetpack Compose • Material Design 3 (Liquid Glass) |
| **Architecture** | MVVM • StateFlow • Kotlin Coroutines |
| **Cloud & Auth** | Firebase Firestore • Firebase Auth (Google Sign-In via Credential Manager) |
| **Offline & Prefs** | Room Database (Guest Mode) • DataStore Preferences |
| **Scanner & Security** | CameraX • Google ML Kit Barcode Scanning • AndroidX Biometric |
| **Networking** | OkHttp |
