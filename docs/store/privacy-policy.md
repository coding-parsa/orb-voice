# Orb Voice privacy policy / سیاست حریم خصوصی

> Host this document at a public URL (for example GitHub Pages or any static
> site) and paste the URL into Google Play, Myket and Cafe Bazaar. Keep the
> English and Persian versions together or publish both.

Last updated / آخرین به‌روزرسانی: 2026-12-27

## English

Orb Voice ("the app", "we") is an offline, on-device keyboard (IME) and voice
dictation app developed by the open-source coding-parsa/orb-voice project. We
do not have accounts, servers that receive your content, advertising or
analytics. This policy explains what the app does with your data.

### What we collect
**We do not collect, store or share any personal data.** We do not collect
names, email addresses, phone numbers, contacts, location, device identifiers,
advertising IDs, usage analytics or crash reports. There is no account or login
and no cloud sync.

### Microphone and voice
- The app requests the `RECORD_AUDIO` permission only for voice dictation when
  you hold or tap the voice bar.
- Audio is processed in memory on your device by the local TinyASR speech
  engine. Audio is never written to storage, never uploaded, and never sent to
  us or any third party.
- Speech recognition and all keyboard features run locally on your device's
  CPU. The app contains no speech models; it downloads only the official
  language model packs you choose.

### Network access
- The app requests `INTERNET` and `ACCESS_NETWORK_STATE` only to download
  official TinyASR model packs (and the Silero VAD helper) that you select in
  the Model Library.
- Downloads use HTTPS from pinned GitHub URLs and are verified on-device by
  size and SHA-256 checksum. Cleartext HTTP traffic is disabled.
- Like any HTTPS download, the hosting provider (GitHub) may receive standard
  connection information such as your IP address under GitHub's own privacy
  statement. The app sends no account or personal identifiers.
- Touch typing, layouts, emoji, suggestions, swipe typing, themes and quotes
  work fully offline without any network requests.

### Data stored on your device
- Settings, personal keyboard learning (typed words, word pairs and ignored
  hints), emoji recents and download state are stored in the app's private
  storage.
- Downloaded models are stored in the app's private storage. You can remove
  them in Settings or by uninstalling the app.
- A custom keyboard background is read only from the image you choose with
  Android Photo Picker; it is not uploaded or copied elsewhere.
- Android backup is disabled (`allowBackup="false"` and data extraction rules),
  so this data is not backed up to Google or transferred to another device.
- Password fields disable suggestions, autocorrect hints and emoji recents.
- If the text field disappears in the middle of dictation, the final transcript
  is copied to the system clipboard with a visible "Copied" notice so your
  words are not lost; clipboard content stays on your device.

### Permissions
The app requests only:
- Microphone (`RECORD_AUDIO`) — voice dictation, processed in memory only.
- Network (`INTERNET`, `ACCESS_NETWORK_STATE`) — model downloads from HTTPS.

It does not request storage, location, contacts, camera or phone permissions,
and uses no accessibility service, overlay or notification-listener service.

### Third-party components
The app bundles open-source libraries and offline keyboard data (see
Settings → About Orb → Licenses & notices). It contains no advertising,
analytics or tracking SDK. Model downloads are fetched from GitHub; GitHub's
privacy statement applies to that hosting service.

### Children's privacy
The app is not directed to children under 13 and collects no personal data from
any user, including children.

### Changes
If this policy changes, we will update this page and its "Last updated" date.

### Contact
For privacy questions, open an issue at
https://github.com/coding-parsa/orb-voice/issues or contact the developer email
listed on the app's store page.

## فارسی

Orb Voice («برنامه») یک کیبورد (IME) آفلاین و روی‌دستگاه با قابلیت تایپ صوتی
است که توسط پروژهٔ متن‌باز coding-parsa/orb-voice توسعه داده می‌شود. ما حساب
کاربری، سروری برای دریافت محتوای شما، تبلیغات یا ابزار تحلیل نداریم. این سیاست
توضیح می‌دهد برنامه با داده‌های شما چه می‌کند.

### چه داده‌ای جمع‌آوری می‌کنیم
**ما هیچ داده شخصی را جمع‌آوری، ذخیره یا به اشتراک نمی‌گذاریم.** نام، ایمیل،
شماره تلفن، مخاطبین، موقعیت مکانی، شناسهٔ دستگاه، شناسهٔ تبلیغاتی، تحلیل استفاده
یا گزارش خطا جمع‌آوری نمی‌شود. حساب کاربری، ورود و همگام‌سازی ابری وجود ندارد.

### میکروفون و صدا
- برنامه مجوز `RECORD_AUDIO` را فقط هنگام دیکته صوتی (نگه‌داشتن یا زدن نوار
  صوتی) درخواست می‌کند.
- صدا فقط در حافظه و روی دستگاه شما توسط موتور محلی TinyASR پردازش می‌شود؛
  صدا هرگز ذخیره، بارگذاری یا به ما یا شخص سومی ارسال نمی‌شود.
- تشخیص گفتار و همهٔ امکانات کیبورد به‌صورت محلی روی پردازندهٔ دستگاه اجرا
  می‌شوند. برنامه هیچ مدل گفتاری از پیش ندارد و فقط بسته‌های رسمی زبانی را که
  خودتان انتخاب می‌کنید دانلود می‌کند.

### دسترسی به اینترنت
- برنامه مجوزهای `INTERNET` و `ACCESS_NETWORK_STATE` را فقط برای دانلود بسته‌های
  رسمی مدل TinyASR (و کمک‌پردازندهٔ Silero VAD) که در کتابخانهٔ مدل انتخاب
  می‌کنید درخواست می‌کند.
- دانلودها از نشانی‌های HTTPS مشخص‌شده در GitHub انجام و روی دستگاه با اندازه و
  SHA-256 بررسی می‌شوند. ترافیک HTTP ناامن غیرفعال است.
- مانند هر دانلود HTTPS، میزبان (GitHub) ممکن است اطلاعات استاندارد اتصال مانند
  نشانی IP را طبق سیاست حریم خصوصی خود دریافت کند؛ برنامه هیچ شناسهٔ حساب یا
  اطلاعات شخصی ارسال نمی‌کند.
- تایپ لمسی، چیدمان‌ها، ایموجی، پیشنهادها، تایپ کشویی، پوسته‌ها و نقل‌قول‌ها
  کاملاً آفلاین و بدون هیچ درخواست شبکه کار می‌کنند.

### داده‌های ذخیره‌شده روی دستگاه شما
- تنظیمات، یادگیری شخصی کیبورد (واژه‌ها، جفت‌واژه‌ها و راهنماهای نادیده‌گرفته‌شده)،
  اخیرهای ایموجی و وضعیت دانلود در حافظهٔ خصوصی برنامه ذخیره می‌شوند.
- مدل‌های دانلودشده در حافظهٔ خصوصی برنامه هستند و با حذف از تنظیمات یا حذف
  برنامه پاک می‌شوند.
- پس‌زمینهٔ دلخواه فقط از تصویری که با انتخابگر عکس اندروید برمی‌گزینید خوانده
  می‌شود و بارگذاری یا جای دیگری کپی نمی‌شود.
- پشتیبان‌گیری اندروید خاموش است (`allowBackup="false"` و قواعد استخراج داده)،
  بنابراین این داده‌ها در Google پشتیبان‌گیری یا به دستگاه دیگری منتقل نمی‌شوند.
- در فیلدهای رمز عبور، پیشنهاد واژه، راهنمای تصحیح و اخیرهای ایموجی غیرفعال‌اند.
- اگر هنگام دیکته فیلد متنی از بین برود، متن نهایی با اعلان قابل‌مشاهدهٔ «Copied»
  در کلیپ‌بورد سیستم کپی می‌شود تا از بین نرود؛ محتوای کلیپ‌بورد روی دستگاه
  می‌ماند.

### مجوزها
برنامه فقط این مجوزها را می‌خواهد:
- میکروفون (`RECORD_AUDIO`) — دیکته صوتی، فقط پردازش در حافظه.
- شبکه (`INTERNET`، `ACCESS_NETWORK_STATE`) — دانلود مدل از HTTPS.

هیچ مجوز حافظه، موقعیت مکانی، مخاطبین، دوربین یا تلفن درخواست نمی‌شود و سرویس
دسترس‌پذیری، روی‌هم‌گذاری یا شنوندهٔ اعلان‌ها وجود ندارد.

### اجزای شخص ثالث
برنامه کتابخانه‌های متن‌باز و داده‌های آفلاین کیبورد را همراه دارد (بخش
تنظیمات ← دربارهٔ Orb ← مجوزها و اطلاعیه‌ها). هیچ SDK تبلیغاتی، تحلیلی یا ردیابی
ندارد. مدل‌ها از GitHub دانلود می‌شوند و سیاست حریم خصوصی GitHub بر آن سرویس
میزبانی حاکم است.

### حریم خصوصی کودکان
برنامه برای کودکان زیر ۱۳ سال طراحی نشده و از هیچ کاربری از جمله کودکان داده
شخصی جمع‌آوری نمی‌کند.

### تغییرات
در صورت تغییر این سیاست، همین صفحه و تاریخ به‌روزرسانی آن تغییر می‌کند.

### تماس
برای پرسش‌های حریم خصوصی در
https://github.com/coding-parsa/orb-voice/issues مسئله ثبت کنید یا با ایمیل
توسعه‌دهنده در صفحهٔ فروشگاه برنامه تماس بگیرید.
