<div dir="rtl" lang="ar">

# تثبيت واجهة ORBIT والرجوع إلى واجهة المصنع

[نزّل التطبيق الموقّع مباشرة](https://github.com/Mustafaiq1998x/orbit-newal/releases/download/orbit-v1.0.0/ORBIT-Newal-1.0.apk) · [بصمة الملف](https://github.com/Mustafaiq1998x/orbit-newal/releases/download/orbit-v1.0.0/ORBIT-Newal-1.0.apk.sha256) · [English guide](English.md)

تحتاج إلى أندرويد 14 أو أحدث. انقل الملف إلى فلاشة وافتحها من التلفزيون. احتفظ بالمشغّل الأصلي حتى تتأكد من قدرتك على فتح الواجهتين والتبديل بينهما. إذا أردت تعديل الكود، راجع [دليل البناء](Development.md).

إذا طلب النظام إذن التثبيت من مصادر غير معروفة، امنحه لمدير الملفات المستخدم فقط وألغِه بعد التثبيت. لا تحتاج إلى تشغيل تصحيح الأخطاء للتثبيت من الفلاشة.

تستخدم الحزمة العامة المعرّف <span dir="ltr">org.newalcommunity.orbit</span> وتوقيعاً مستقلاً عن نسخة قسم المنتج البحثية. إذا ظهر تعارض في التوقيع، توقّف وتحقّق من النسخة المثبّتة. لا تحذف مشغّل النظام لحلّ التعارض.

## تثبيت الواجهة واختبارها

1. افتح ملف التطبيق من مدير الملفات على التلفزيون واختر **تثبيت**.
2. شغّل ORBIT واختبر التنقّل بالريموت والصوت والمداخل التي تستخدمها.
3. اختر ORBIT من قائمة **التطبيقات الرئيسية** إذا أتاح النظام هذا الخيار. قد تحتاج إلى هذه الخطوة حتى بعد نجاح التثبيت.
4. افتح تطبيقاً آخر واضغط زر **Home**. كرّر الاختبار مرتين، ثم أعد تشغيل التلفزيون بعد التأكد من أن لديك واجهة بديلة تعمل.

## الرجوع إلى واجهة المصنع

إذا ظهرت واجهة المصنع ضمن خيارات الشاشة الرئيسية، اخترها واضغط زر **Home** للتأكد من عودتها. إذا سبق أن أزلت تسجيلها للمستخدم الحالي فقط، اتبع الخطوات التالية.

**قبل البدء** تأكد من أن أندرويد يقلع بصورة طبيعية، وأن الحاسبة متصلة بتلفزيون واحد عبر [أداة تصحيح أخطاء أندرويد (ADB)](https://developer.android.com/tools/adb). لا تنطبق هذه الخطوات على جهاز عالق عند شعار الإقلاع.

### ١. تحقّق من المستخدم وحزمة المشغّل

</div>

<div dir="ltr">

```sh
adb shell am get-current-user
adb shell pm list packages -u com.cvte.tv.launcher.haumea
```

</div>

<div dir="rtl" lang="ar">

تابع فقط إذا كان رقم المستخدم `0` وظهرت الحزمة `com.cvte.tv.launcher.haumea` في نتيجة الأمر الثاني.

### ٢. أعد تسجيل المشغّل وافتحه

</div>

<div dir="ltr">

```sh
adb shell cmd package install-existing --user 0 com.cvte.tv.launcher.haumea
adb shell pm default-state --user 0 com.cvte.tv.launcher.haumea
adb shell am start -W -n com.cvte.tv.launcher.haumea/.ui.home.HomeActivity
```

</div>

<div dir="rtl" lang="ar">

انتظر حتى ترى واجهة المصنع على التلفزيون. إذا لم تظهر، توقّف هنا واحتفظ بالواجهة التي تعمل.

### ٣. عيّن واجهة المصنع بوصفها الشاشة الرئيسية

</div>

<div dir="ltr">

```sh
adb shell cmd package set-home-activity --user 0 com.cvte.tv.launcher.haumea
adb shell cmd role get-role-holders android.app.role.HOME
adb shell input keyevent 3
```

</div>

<div dir="rtl" lang="ar">

تأكّد من أن الأمر الثاني يعرض اسم حزمة المصنع وأن الأمر الأخير يعيدك إلى واجهتها. لا تتطلّب هذه الخطوات مسح البيانات أو تعديل أقسام النظام.

**عند الانتهاء، أوقف تصحيح الأخطاء من إعدادات التلفزيون.**

---

[العودة إلى صفحة المشروع](README.md)

</div>
