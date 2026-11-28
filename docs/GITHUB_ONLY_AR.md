# البناء بدون حاسوب (GitHub فقط)

الفكرة: ترفع المشروع إلى GitHub، فيبنيه **GitHub Actions** تلقائيًا ويعطيك ملف APK تنزّله وتثبّته على هاتفك.
لا تحتاج Android Studio ولا حاسوبًا.

## 1) أنشئ المستودع
من متصفح الهاتف: github.com → **New repository** → اسمه `MeloFlow` → **بدون** README → Create.
(خاص أو عام، كلاهما يعمل مع Actions.)

## 2) ارفع المشروع (اختر طريقة واحدة)

### أ) Codespaces (أي هاتف، من المتصفح)
1. في صفحة المستودع: **Code → Codespaces → Create codespace on main** (فعّل "Desktop site" في المتصفح لتسهيل الاستخدام).
2. في المحرر: اسحب/ارفع الملف `MeloFlow-final.zip` إلى قائمة الملفات (Upload).
3. افتح Terminal ونفّذ:
```
find . -mindepth 1 -maxdepth 1 ! -name .git ! -name MeloFlow-final.zip -exec rm -rf {} +
unzip -q MeloFlow-final.zip -d /tmp/m
cp -a /tmp/m/MeloFlow/. .
rm MeloFlow-final.zip
git add -A && git commit -m "MeloFlow" && git push
```

### ب) Termux (أندرويد فقط)
1. ثبّت Termux من F-Droid، ثم:
```
pkg install -y git unzip
termux-setup-storage
git config --global user.name "اسمك"
git config --global user.email "بريدك"
git clone https://github.com/USERNAME/MeloFlow.git
cd MeloFlow
```
2. نزّل `MeloFlow-final.zip` إلى مجلد Downloads في الهاتف، ثم:
```
find . -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +
unzip -q ~/storage/downloads/MeloFlow-final.zip -d $HOME/m
cp -a $HOME/m/MeloFlow/. .
git add -A && git commit -m "MeloFlow" && git push
```
(عند طلب كلمة المرور استخدم **Personal Access Token**: GitHub → Settings → Developer settings → Fine-grained tokens → صلاحية Contents: Read and write.)

## 3) شاهد البناء
تبويب **Actions** → آخر تشغيل باسم "Android CI". يستغرق نحو 10 إلى 15 دقيقة في المرة الأولى.

- **نجح:** من صفحة المستودع افتح **Releases → MeloFlow debug build** ونزّل `app-debug.apk` ثم ثبّته (اسمح بالتثبيت من مصادر غير معروفة).
- **فشل:** افتح التشغيل → **Summary** → ستجد كتلة "Build errors". انسخها وأرسلها لي، وأعيد لك الملفات مصححة.

اختبارات الوحدة وlint لا توقف الـ APK؛ مشاكلها تظهر في Summary أيضًا.

## 4) بعد أن أرسل لك نسخة محدّثة
كرّر الخطوة 2 نفسها (أوامر الحذف ثم unzip ثم cp ثم commit وpush). حذف الملفات القديمة أولًا يضمن عدم بقاء ملفات ملغاة.
