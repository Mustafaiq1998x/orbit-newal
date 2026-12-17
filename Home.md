# تثبيت الواجهة والرجوع

يخص هذا الدليل من يملك نسخة ORBIT الموقعة على نفس الجهاز. يفضّل الاحتفاظ بنسخة المشغّل الأصلي وتجربة العودة إليه قبل اعتماد واجهة بديلة. التثبيت العادي من مدير الملفات يضيف تطبيقاً، وقد يبقى اختيار Home منفصلاً.

1. افتح التطبيق واختبر التنقل بالريموت والصوت والمداخل التي تستخدمها.
2. اختر الواجهة من قائمة التطبيقات الرئيسية إذا وفرها النظام.
3. اختبر العودة من تطبيق آخر مرتين. أعد التشغيل بعد التأكد من وجود واجهة بديلة عاملة.
4. لإرجاع واجهة المصنع اخترها من قائمة Home. إذا كانت حزمة المصنع أزيلت للمستخدم الحالي فقط، يمكن إعادة تسجيلها بالأوامر أدناه.

## الاسترجاع على الشاشة المختبرة

تحتاج الأوامر إلى اتصال [ADB](https://developer.android.com/tools/adb) مصرح به بجهاز واحد. تأكد أن المستخدم هو 0 وأن حزمة المشغّل الأصلي على جهازك هي نفسها قبل المتابعة. إذا كان النظام لا يقلع، هذه الخطوات لا تنطبق.

```sh
adb shell am get-current-user
adb shell pm list packages -u com.cvte.tv.launcher.haumea
```

إذا كانت الحزمة موجودة بالنظام، أعد تسجيلها وافتحها.

```sh
adb shell cmd package install-existing --user 0 com.cvte.tv.launcher.haumea
adb shell pm default-state --user 0 com.cvte.tv.launcher.haumea
adb shell am start -W -n com.cvte.tv.launcher.haumea/.ui.home.HomeActivity
```

بعد ظهور واجهة المصنع فعلياً، عيّنها وتحقق من اسم الحزمة عند الرجوع.

```sh
adb shell cmd package set-home-activity --user 0 com.cvte.tv.launcher.haumea
adb shell cmd role get-role-holders android.app.role.HOME
adb shell input keyevent 3
```

احتفظ بالمشغّل العامل إذا فشل أي اختبار. لا تحتاج إلى مسح البيانات أو تغيير أقسام النظام. أطفئ تصحيح الأخطاء من التلفزيون عند الانتهاء.
