# LumaLAN TV installation — English | العربية | Türkçe

**Status:** no public APK downloads or stable release signer. V6b receiver-only internal ephemeral QA was verified; no V6b phone QA or completed device test. Earlier V4 initial-screen captures are real generic Android emulator screenshots, not physical-TV or transfer evidence. The instructions below apply when approved matching APKs become available; minimum API levels are configured limits, not universal device certification. The logo and architecture diagram are illustrations.

**الحالة:** لا توجد حزم APK عامة أو مفتاح إصدار مستقر. حزمة المستقبِل الداخلية المؤقتة V6b متحققة، لكن اختبار الجهاز لم يكتمل ولا توجد حزمة هاتف V6b. صور V4 من محاكي Android حقيقي وليست دليل اختبار تلفاز فعلي أو نقل. التعليمات أدناه عند اعتماد الحزم المتطابقة؛ الحد الأدنى للإصدار لا يثبت توافق كل الأجهزة.

**Durum:** açık APK veya kararlı yayın imzası yok. V6b yalnız alıcı iç geçici QA doğrulandı; telefon QA ve tamamlanmış cihaz testi yok. V4 ilk ekran görüntüleri gerçek genel Android emülatöründen, fiziksel TV/aktarım kanıtı değildir. Aşağıdaki adımlar onaylı eşleşen APK'lar için; minimum API tüm cihazların doğrulandığı anlamına gelmez.

![Architecture](images/architecture.svg)

## English
1. Download the verified TV and phone APKs (release links will be added only after authorization and tests). Verify the published SHA-256 and signing-certificate digest.
2. Install the TV app using a trusted local APK installer. Enable install-from-this-source only if required; disable it afterward. Android TV 10+, no ADB or root. Open LumaLAN TV and select **Start local receiver**.
3. Install and open the phone app on Android 8+. Both devices must be on the same private Wi-Fi/Ethernet LAN, no VPN or cellular fallback.
4. On the TV, select the permissions you want: Files, Save/show media, or supported volume and built-in player controls. Open one-time pairing.
5. Enter the numeric TV address, displayed TV ID and eight-digit code on the phone, then confirm. No automatic trust. Credentials stay scoped; TV can revoke a single pairing ID or all.
6. Select local files or share from a supported local Android provider. Files saves to Downloads without playback; Show saves, verifies and displays supported media when the TV receiver screen is visible. Wait for verified completion.
7. After reboot, restart the receiver manually. If the IP changes, re-pair manually. No third-party player, system-power or full-system control guarantee. No iOS. A 100% byte indicator alone does not establish verified save.

## العربية
1. بعد اعتماد الإصدار، نزّل ملفَي APK الرسميين للهاتف والتلفاز وتحقق من بصمة SHA-256 وبصمة شهادة التوقيع المعلنة.
2. على التلفاز ثبّت التطبيق عبر مثبّت موثوق محلياً، وفعّل إذن التثبيت لهذا المصدر فقط إذا طلبه النظام ثم أوقفه. Android TV 10 فأحدث، بلا روت أو ADB. افتح LumaLAN TV واضغط **تشغيل المستقبِل المحلي**.
3. ثبّت تطبيق الهاتف (Android 8 فأحدث)، واتصل بالشبكة المحلية نفسها عبر Wi-Fi أو Ethernet. لا تحويل إلى VPN أو بيانات الهاتف.
4. على التلفاز اختر الصلاحيات المطلوبة: حفظ الملفات، حفظ وعرض الصور/الفيديو، أو الصوت والتحكم بالمشغل المدمج. افتح الاقتران لمرة واحدة.
5. أدخل عنوان التلفاز الرقمي ومعرّف التلفاز ورمز الاقتران الثماني الظاهر عليه، ثم أكّد. لا ثقة تلقائية. يمكنك إلغاء اقتران هاتف محدد أو الجميع من التلفاز.
6. اختر ملفات محلية أو استخدم المشاركة من مزوّد محلي مدعوم. خيار الملفات يحفظ في التنزيلات فقط؛ العرض يحفظ ويتحقق ثم يعرض الوسائط المدعومة عندما تكون صفحة المستقبِل ظاهرة على التلفاز. انتظر تأكيد الحفظ والتحقق.
7. بعد إعادة تشغيل التلفاز شغّل المستقبِل يدويًا. تغيّر عنوان الشبكة يتطلب اقترانًا يدويًا جديدًا. لا ندّعي التحكم في النظام أو الطاقة أو المشغلات الخارجية. لا يدعم iOS. بلوغ 100% لا يعني تأكيد سلامة الملف وحفظه.

## Türkçe
1. Yayın onaylandıktan sonra TV ve telefon APK'larını doğrulanmış resmi kaynaktan indirin. SHA-256 ve imza sertifikası özetini doğrulayın.
2. TV uygulamasını güvenilir yerel bir APK yükleyicisiyle kurun. Gerekirse yalnızca o kaynağa yükleme izni verin ve sonrasında kapatın. Android TV 10+, ADB veya root gerekmez. LumaLAN TV'yi açıp **Yerel alıcıyı başlat** seçeneğine dokunun.
3. Android 8+ telefona uygulamayı kurun. İki cihaz aynı özel Wi-Fi/Ethernet yerel ağında olmalı; VPN veya hücresel ağ üzerinden geçiş yok.
4. TV'de izin kapsamlarını seçin: dosya kaydetme, medya kaydet/göster veya ses ve yerleşik oynatıcı kumandası. Tek kullanımlık eşleştirmeyi açın.
5. Telefona TV'nin sayısal ağ adresini, ekranda gösterilen TV kimliğini ve sekiz haneli kodu girin, onaylayın. Otomatik güven yok. TV'de tek eşleştirmeyi veya hepsini iptal edebilirsiniz.
6. Yerel dosyaları seçin veya desteklenen yerel sağlayıcıdan paylaşın. Dosyalar yalnızca İndirilenler'e kaydedilir; Göster önce kaydeder, doğrular ve TV alıcı ekranı görünürken desteklenen medyayı gösterir. Doğrulanmış tamamlanmayı bekleyin.
7. TV yeniden başlatıldığında yerel alıcıyı elle başlatın. Ağ adresi değişirse elle yeniden eşleştirin. Üçüncü taraf oynatıcı, sistem gücü veya tüm sistemi kumanda garantisi yok. iOS desteklenmez. %100 aktarım, dosyanın doğrulanıp kaydedildiği anlamına gelmez.

Network ports / منافذ الشبكة / Ağ bağlantı noktaları: TCP 18080 (read-only signed identity / إثبات الهوية للقراءة فقط / salt-okunur kimlik kanıtı), TCP 18443 (pinned TLS / TLS محدد الشهادة / sabitlenmiş TLS). Matching builds only; no legacy fallback / دون رجوع لمنافذ أخرى / eski bağlantı noktasına geçiş yok.
