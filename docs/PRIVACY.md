# Privacy Policy — Update Radar

**Effective date:** 9 December 2026 (updated for version 1.3.0) · **App:** Update Radar (`ma.bosaj.updateradar`) · **Developer:** Oussama EL HADJI ([@Bosaj](https://github.com/Bosaj))

[English](#english) · [Français](#français) · [العربية](#العربية)

---

## English

Update Radar shows which apps on your phone have not been updated for a while and opens the store page where you can update them. It is built so that your data stays on your phone.

### What the app reads
To build the radar, the app asks Android for the apps installed on the phone, including those without a launcher icon (fonts, voices, keyboards, Good Lock modules, updated system apps), because the stores update those too. For each one it reads:
- the app's name, package name, version and icon;
- the dates of its first install and its last update;
- which store or installer put it on the phone.

Listing installed apps is the app's purpose, so it uses Android's `QUERY_ALL_PACKAGES` permission. The list stays on the phone.

### What the app stores
On the phone only, in the app's private storage:
- your settings: thresholds, reminder choices, the apps you chose to ignore, and your language;
- the previous scan, which is used to find apps that updated between two scans;
- what the stores last said about each app (newer version, latest version, or no longer in the store).

### What leaves the phone
**Nothing, unless you turn on the online check.** It has no account, no ads, no analytics, no crash reporting and no third-party SDKs that collect data.

When you tap a store or web link, Android opens that store or your browser, and their own privacy policies apply from then on.

### Online check (optional, off by default)
If you turn on **Check online for updates** (on the home screen or in Settings, after an explanation), Update Radar asks the stores, over Wi-Fi, which of your apps have a newer version or were removed:
- **Galaxy Store** (`vas.samsungapps.com`, `galaxystore.samsung.com`) receives the package name and version of each app it installed, and of Samsung's own apps, together with your phone model, Android version and mobile network code (country and operator), as Galaxy Store itself sends them.
- **Google Play** (`play.google.com`) receives the package name of each app it installed, and of apps you installed by hand, to see whether its store page exists. Play is asked at most once a week per app version.
- Nothing else is sent: not your name, account, phone number, device ID, location, or the list of apps as a whole to one place. Galaxy Store and Google Play see these requests as they see any visit to their pages, and their privacy policies apply to them.
- It runs when you open Update Radar (at most every 6 hours), when you tap "Check now", and with the reminders. Turn it off in Settings at any time.

### One-tap updates (optional accessibility helper)
If you turn on one-tap updates, Update Radar uses Android's accessibility service to press the Update and "Update all" buttons in Play Store and Galaxy Store for you.
- It receives screen information **only from Play Store, Galaxy Store and Settings** (it is configured for those three apps only). Settings is there for one job: waking apps the system put to sleep (see below).
- It ignores everything unless **you started a run** ("Update everything", "Check all", "Update N apps" or "Open apps one by one"), and stops when the run ends or you tap Stop.
- It reads only the stores' **button labels and view ids** to find the Update button, and remembers which apps the store showed as up to date or as no longer available. It does not read or keep anything else.
- **Open apps one by one** opens each app in the list for 6 seconds, so the app's own update check can run, as you would do by hand. The helper reads nothing on those apps' screens.
- **Asleep apps.** Samsung turns off apps you rarely open ("deep sleeping"); stores do not update them and other apps cannot open them. When a run reaches such an app, or you tap **Wake N apps**, the helper opens that app's App info page in Settings and presses **Enable**, as you would. It reads only that page's app name and button labels, presses Enable only when the page shows that app and Android still reports it asleep, and leaves the page as soon as the app is awake.
- Nothing the helper reads is sent anywhere.
- It is off by default. You turn it on in Android's accessibility settings after an in-app explanation, and can turn it off there at any time.

### Backups
If Android backup is on, your **settings** can be included in your own Google backup, and only when that backup is end-to-end encrypted. The scan of your apps is not backed up.

### Permissions
| Permission | Why |
|---|---|
| Notifications (`POST_NOTIFICATIONS`) | Optional reminders about stale apps. You can refuse or turn them off at any time. |
| Run at startup, wake lock, network state | Used by Android's WorkManager to run the reminder check on Wi-Fi. |
| Internet (`INTERNET`) | Only for the optional online check described above. Nothing is sent while it is off. |
| See all apps (`QUERY_ALL_PACKAGES`) | To list every installed app, including apps without a launcher icon. The list stays on the phone. |

### Children
The app is not directed at children and collects no personal data from anyone.

### Your rights
All the data is on your phone. Clearing the app's storage or uninstalling the app deletes it completely. Because nothing is collected, there is nothing for us to access, export or delete on a server.

### Changes and contact
Changes to this policy are published in this file, with a new effective date. Questions: open an issue at <https://github.com/Bosaj/android-update-checker/issues>, or report a security problem privately through [GitHub security advisories](https://github.com/Bosaj/android-update-checker/security/advisories/new).

---

## Français

Update Radar montre les applications de votre téléphone qui n’ont pas été mises à jour depuis un moment et ouvre la page du store où vous pouvez les mettre à jour. Il est conçu pour que vos données restent sur votre téléphone.

**Ce que l’appli lit :** pour chaque application installée, y compris celles sans icône dans le lanceur (polices, voix, claviers, modules Good Lock, applis système mises à jour) : son nom, son nom de paquet, sa version, son icône, ses dates de première installation et de dernière mise à jour, et le store ou l’installateur qui l’a installée. Lister les applis installées est le but de l’appli : elle utilise donc l’autorisation `QUERY_ALL_PACKAGES`. La liste reste sur le téléphone.

**Ce que l’appli enregistre :** uniquement sur le téléphone, dans son stockage privé : vos réglages (seuils, rappels, applis ignorées, langue) et le scan précédent.

**Ce qui quitte le téléphone :** **rien, sauf si vous activez la vérification en ligne.** Elle n’a ni compte, ni publicité, ni statistiques, ni rapport de plantage, ni SDK tiers qui collecte des données. Quand vous touchez un lien vers un store ou une page web, la politique de confidentialité de ce store ou de votre navigateur s’applique.

**Vérification en ligne (facultative, désactivée par défaut) :** si vous l’activez, Update Radar demande en Wi-Fi aux stores quelles applis ont une version plus récente ou ont été retirées. Le Galaxy Store reçoit le nom de paquet et la version de chaque appli qu’il a installée et des applis Samsung, avec le modèle du téléphone, la version d’Android et le code du réseau mobile, comme le Galaxy Store lui-même. Google Play reçoit le nom de paquet des applis qu’il a installées et de celles installées à la main, pour voir si leur page existe (au plus une fois par semaine par version). Rien d’autre n’est envoyé. Désactivable à tout moment dans les Paramètres.

**Sauvegardes :** si la sauvegarde Android est activée, seuls vos **réglages** peuvent être inclus dans votre propre sauvegarde Google, et seulement si elle est chiffrée de bout en bout.

**Mises à jour en un geste (facultatif) :** si vous les activez, Update Radar utilise le service d’accessibilité d’Android pour toucher à votre place les boutons Mettre à jour et « Tout mettre à jour » du Play Store et du Galaxy Store. Il ne reçoit des informations que de ces deux stores et des Paramètres, n’agit que pendant un passage que vous lancez, ne lit que les boutons, et n’envoie rien de ce qu’il lit. Si le système a mis une appli en veille profonde (Samsung), il ouvre sa page Infos sur l’application et appuie sur Activer pour la réveiller, car les stores ne mettent pas à jour une appli en veille. « Ouvrir les applis une par une » ouvre chaque appli 6 secondes pour qu’elle cherche sa propre mise à jour, sans lire son écran. Désactivable à tout moment dans les réglages d’accessibilité.

**Autorisations :** notifications (rappels facultatifs, désactivables à tout moment) ; démarrage, maintien en éveil et état du réseau (utilisés par WorkManager pour la vérification en Wi-Fi) ; Internet (uniquement pour la vérification en ligne facultative) ; voir toutes les applis (`QUERY_ALL_PACKAGES`, pour lister aussi les applis sans icône).

**Enfants et droits :** l’appli ne s’adresse pas aux enfants et ne collecte aucune donnée personnelle. Vider le stockage de l’appli ou la désinstaller supprime toutes ses données.

**Contact :** <https://github.com/Bosaj/android-update-checker/issues>

---

## العربية

<div dir="rtl">

يعرض «رادار التحديثات» التطبيقات التي لم تُحدَّث على هاتفك منذ مدة، ويفتح صفحة المتجر التي يمكنك تحديثها منها. وقد صُمِّم لتبقى بياناتك على هاتفك.

**ما يقرؤه التطبيق:** لكل تطبيق مثبّت، بما فيها التطبيقات التي ليس لها أيقونة (الخطوط، والأصوات، ولوحات المفاتيح، ووحدات Good Lock، وتطبيقات النظام المحدَّثة): اسمه، واسم حزمته، وإصداره، وأيقونته، وتاريخا أول تثبيت وآخر تحديث، والمتجر أو المُثبِّت الذي ثبّته. عرض التطبيقات المثبّتة هو غاية التطبيق، لذا يستخدم إذن `QUERY_ALL_PACKAGES`. تبقى القائمة على الهاتف.

**ما يحفظه التطبيق:** على الهاتف فقط، في مساحته الخاصة: إعداداتك (الحدود، والتذكيرات، والتطبيقات المتجاهَلة، واللغة) والفحص السابق.

**ما يغادر الهاتف:** **لا شيء، إلا إذا فعّلت الفحص عبر الإنترنت.** لا حساب، ولا إعلانات، ولا إحصاءات، ولا تقارير أعطال، ولا مكتبات خارجية تجمع البيانات. عند فتح رابط متجر أو صفحة ويب تنطبق سياسة خصوصية ذلك المتجر أو المتصفح.

**الفحص عبر الإنترنت (اختياري، متوقف افتراضيًا):** إذا فعّلته، يسأل التطبيق المتاجر عبر الواي فاي عن التطبيقات التي لها إصدار أحدث أو التي أُزيلت. يتلقى متجر Galaxy اسم حزمة كل تطبيق ثبّته وتطبيقات سامسونج وإصدارها، مع طراز الهاتف وإصدار أندرويد ورمز شبكة الهاتف، كما يفعل متجر Galaxy نفسه. ويتلقى Google Play اسم حزمة التطبيقات التي ثبّتها والتي ثُبّتت يدويًا، ليعرف إن كانت صفحتها موجودة (مرة في الأسبوع على الأكثر لكل إصدار). لا يُرسَل أي شيء آخر. يمكن إيقافه من الإعدادات في أي وقت.

**النسخ الاحتياطي:** إذا كان النسخ الاحتياطي في أندرويد مفعّلًا، قد تُضمَّن **إعداداتك** فقط في نسختك الاحتياطية على Google، وبشرط أن تكون مشفّرة من طرف إلى طرف.

**التحديث بضغطة واحدة (اختياري):** إذا فعّلته، يستخدم التطبيق خدمة إمكانية الوصول في أندرويد ليضغط عنك زرَّي «تحديث» و«تحديث الكل» في متجر Play ومتجر Galaxy. لا يتلقى معلومات إلا من هذين المتجرين ومن الضبط، ولا يعمل إلا أثناء جولة تبدؤها أنت، ولا يقرأ إلا الأزرار، ولا يرسل شيئًا مما يقرؤه. وإذا وضع النظام تطبيقًا في السكون العميق (Samsung)، يفتح صفحة معلومات ذلك التطبيق ويضغط على «التفعيل» لإيقاظه، لأن المتاجر لا تحدّث التطبيق النائم. وميزة «افتح التطبيقات واحدًا تلو الآخر» تفتح كل تطبيق 6 ثوانٍ ليبحث عن تحديثه بنفسه، دون قراءة شاشته. يمكن إيقافه في أي وقت من إعدادات إمكانية الوصول.

**الأذونات:** الإشعارات (تذكيرات اختيارية يمكن إيقافها في أي وقت)؛ والتشغيل عند الإقلاع وإبقاء الجهاز نشطًا وحالة الشبكة (يستخدمها WorkManager للفحص عبر الواي فاي)؛ والإنترنت (للفحص الاختياري عبر الإنترنت فقط)؛ ورؤية كل التطبيقات (`QUERY_ALL_PACKAGES`، لعرض التطبيقات التي ليس لها أيقونة أيضًا).

**الأطفال والحقوق:** التطبيق غير موجّه للأطفال ولا يجمع أي بيانات شخصية. مسح بيانات التطبيق أو إلغاء تثبيته يحذف كل بياناته.

**التواصل:** <https://github.com/Bosaj/android-update-checker/issues>

</div>
