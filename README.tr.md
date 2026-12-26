<p align="center"><img src="docs/images/prototype-logo.png" width="116" alt="LumaLAN TV logosu"></p>

# LumaLAN TV

**Telefonunuz. TV'niz. Yerel ağınız.**

Telefondan kapsamlı TV kumandasını hedefleyen yerel ağ projesi: gezinme, medya, canlı görüntü, USB depolama ve duvar kâğıdı. Mevcut LumaLAN kaynak önizlemesi güvenli yerel dosya/video/fotoğraf aktarımı, doğrulanmış İndirilenler, yerleşik oynatıcı ve Android medya sesi kontrolünü içerir. Daha geniş kumanda özellikleri planlanıyor; henüz mevcut değil. Mevcut önizlemede hesap, bulut, İnternet aktarıcısı veya root gerekmez.

[English](README.md) · [العربية](README.ar.md) · [Kurulum](docs/INSTALL-THREE-LANGUAGES.md) · [Güvenlik](docs/SECURITY.md) · [Derleme](docs/BUILD.md)

## Telefon kumandası ve gerçek TV — orijinal özel prototip

**Sahibinin yayımlanmasını onayladığı orijinal özel TV Remote prototipinin gerçek ekran görüntüleri.** İlk satır telefon kumandasını gerçek TV ana ekranının yanında, alt satır ise medya ve ek kumanda araçlarını gösterir. Bunlar tasarım referansıdır; mevcut açık LumaLAN kaynak önizlemesine ait değildir. Buradaki güç/yeniden başlatma, SmartTube/VLC, sistem gezinmesi, duvar kâğıdı, uzaktan yazma, canlı görüntü ve bellek temizleme işlevleri mevcut açık kaynak önizlemesinde uygulanmamıştır. Üçüncü taraf uygulama işaretleri yalnızca TV üzerindeki uygulamaları tanımlar; ortaklık anlamına gelmez.

<table>
<tr>
<td align="center"><strong>Telefon — ana kumanda ve gezinme</strong></td>
<td align="center"><strong>Gerçek TV — prototip ana ekranı</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/prototype-navigation.png" width="270" alt="Telefon — ana kumanda ve gezinme"><br>Özel prototipte gezinme, güç ve uygulama kısayolları.</td>
<td align="center"><img src="docs/images/screenshots/prototype-physical-tv.png" width="540" alt="Gerçek TV — prototip ana ekranı"><br>Gerçek TV ana ekranı, özel konum gizlenmiştir.</td>
</tr>
</table>

<table>
<tr>
<td align="center"><strong>Telefon — medya ve metin kumandası</strong></td>
<td align="center"><strong>Telefon — aktarım araçları ve duvar kâğıdı</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/prototype-media.png" width="270" alt="Telefon — medya ve metin kumandası"><br>Özel prototipte ses, oynatma, uzaktan metin ve bağlantı kontrolleri.</td>
<td align="center"><img src="docs/images/screenshots/prototype-tools.png" width="270" alt="Telefon — aktarım araçları ve duvar kâğıdı"><br>Özel prototipte canlı görüntü, video/dosya/fotoğraf ve duvar kâğıdı seçenekleri.</td>
</tr>
</table>


![Yerel ağ mimarisi](docs/images/architecture.svg)

> **MIT kaynaklı geliştirme önizlemesi.** V6b, alıcının sahipli ve sıralı başlatma/durdurma yaşam döngüsünü, yerelleştirilmiş durum bilgisini ve elle yeniden durdurmayı ekler; V5 aktarım sonucu düzeltmesini korur. 89 yerel Java, 59 statik kaynak ve iki Android derleme kontrolünü geçti. Önceki V4 iç QA derlemesi doğrulandı ve iki gerçek ilk ekran temiz Android 14 emülatöründe görüntülendi. V6b yalnız alıcı için iç geçici QA paketi 19/19 adımda doğrulandı; V6b cihaz testi tamamlanmadı, telefon QA veya açık APK yok. V7b taşınabilir Java 17 kurulumunu iyileştirir: Windows üzerinde JDK 21 ile Java 17 hedefi kullanılarak dokuz çözümleyici, 89 Java ve 59 statik kontrol çalıştırıldı. Asıl işlem başarılı oldu; dış PowerShell doğrulama sarmalayıcısı daha sonra hata verdi ve bağımsız ham çıktı doğrulaması sonuçları onayladı. Linux üzerinde çalıştırılmadı; gerçek Android hizmet yaşam döngüsü, TV yön tuşları ve TalkBack doğrulanmadı. Gerçek TV eşleştirme/aktarım, ağ trafiği ve cihaz uyumluluğu henüz doğrulanmadı. Herkese açık APK veya kararlı yayın imza anahtarı yok.

## Özellikler ve sınırlar

| Özellik | Aday sürümün işlevi | Doğrulama durumu |
|---|---|---|
| Eşleştirme | Fiziksel TV kimliği, sekiz haneli tek kullanımlık kod, kapsamlı izin ve tek telefon iptali | Kaynak/yerel test başarılı; gerçek eşleştirme bekliyor |
| Dosyalar | Yerel dosyayı güvenli özgün adıyla İndirilenler'e kaydet, çakışmada üzerine yazma | Kaynak testleri; gerçek aktarım bekliyor |
| Göster | Desteklenen fotoğraf/video kaydı, uzunluk ve SHA-256 ile bağımsız geri okuma, ardından yerleşik oynatıcı | Kaynak testleri; gerçek oynatma bekliyor |
| Bütünlük | Doğrudan sahipli bekleyen İndirilenler kaydı, bağımsız doğrulama sonrası yayın | Yerel testler; Android depolama testi bekliyor |
| Kumanda | Ses, oynat/duraklat, yerleşik oynatıcı için ±10 saniye | Kaynak testleri; gerçek cihaz davranışı bekliyor |
| Widget | Desteklenen eşleştirmede beş hızlı kontrol | Aday işlev; Android kısıtlarına bağlı |
| Diller | İngilizce, Arapça, Türkçe, RTL ve erişilebilirlik etiketleri | Kaynak derlemesi; gerçek TalkBack/UI testi bekliyor |
| Yalnızca yerel ağ | Özel IPv4, sabitlenmiş TLS; DNS, bulut, telemetri, VPN/hücresel geçiş yok | Statik testler; gerçek ağ gözlemi bekliyor |

**Uygulanmayan işlevler:** üçüncü taraf oynatıcılar, sistem gezinme/güç, başka uygulamaları kapatma, uzak kabuk, otomatik izin verme, iOS ve bulut sağlayıcıları. LocalSend protokol uyumluluğu iddia edilmez.

## Uyumluluk ve ağ

| Gereksinim | Telefon | TV |
|---|---|---|
| Platform | Android 8+ (API 26+) | Android TV 10+ (API 29+) |
| Hedef SDK | API 35 | API 35 |
| Paket | org.lumalan.phone | org.lumalan.tv |
| Ağ | Aynı özel IPv4 Wi-Fi/Ethernet | Aynı yerel ağ |
| Eşleştirme | Sayısal adres ve TV kimliği/kodu | Alıcıyı başlat, fiziksel izin |
| Root / ADB | Normal kurulum için gerekmez | Normal kurulum için gerekmez |
| Gerçek uyumluluk | V4: temiz Android 14 emülatöründe kurulum/eşleştirilmemiş ilk ekran | V4: telefon emülatöründe yatay alıcı ekranı; fiziksel TV/OEM matrisi bekliyor |

Minimum sürümler derleme yapılandırmasıdır, tüm cihazlarda doğrulanmış destek değildir.

| Yerel TCP portu | Amaç |
|---|---|
| **18080** | İmzalı salt-okunur kimlik kanıtı. Kod, erişim anahtarı veya dosya içeriği yok. |
| **18443** | Eşleştirme, kapsamlı komutlar ve aktarım için sabitlenmiş TLS. |

Uyumlu telefon/TV derlemelerini kullanın. Portları İnternete açmayın, yönlendirmeyin veya eski portlara geçiş beklemeyin. Meşgul portta alıcı güvenli biçimde durur, başka uygulamayı kapatmaz.

## Hızlı başlangıç

1. Resmi yayın hazır olduğunda telefon ve TV APK'larını indirip yayınlanan SHA-256 ve imza sertifikasını doğrulayın. **Henüz herkese açık APK yok.**
2. TV uygulamasını güvenilir yerel yükleyiciyle kurun; gerekirse sadece o kaynağa geçici izin verin. **Yerel alıcıyı başlat** seçeneğine dokunun.
3. Telefonu ve TV'yi aynı özel Wi-Fi/Ethernet ağına bağlayın. VPN/hücresel ağa geçiş yapmayın.
4. TV'de gereken izin kapsamlarını seçin; Dosyalar, medyayı kaydet/göster, ses ve yerleşik oynatıcı. Tek kullanımlık eşleştirme açın.
5. Telefona gösterilen sayısal IPv4 adresini, 16 karakterli TV kimliğini ve sekiz haneli kodu girin. Onaylayın. İzinleri TV'den tek tek veya tümüyle iptal edebilirsiniz.
6. Dosyalar yalnızca kaydeder; Göster önce kaydeder, doğrular ve desteklenen medyayı ekrana getirir. Doğrulanmış sonucu bekleyin; %100 bayt aktarımı başarı anlamına gelmez.
7. TV yeniden başlatıldığında alıcıyı elle açın. IP değişirse fiziksel yeniden eşleştirme gerekir. Otomatik gösterim için alıcı ekranını görünür tutun.

[Üç dilli kurulum kılavuzu](docs/INSTALL-THREE-LANGUAGES.md)

## Gizlilik ve güvenlik

| Veri/işlem | Kullanım |
|---|---|
| Hesap/bulut | Hesap, telemetri veya uzak aktarıcı gerektirmez. |
| Eşleştirme | TV yerel onay açar; telefon, kimliği, imzalı uç noktayı ve TLS sertifikasını doğrular. |
| İzinler | Belirli kapsam; TV erişim özetlerini tutar, telefon Android Keystore ile bilgileri şifreler. |
| Dosyalar | Açıkça seçilmiş yerel URI; bilinmeyen/bulut sağlayıcıları reddedilir. |
| Ağ | Aynı özel ağda sayısal uç nokta; dış DNS/URL, proxy, yönlendirme veya VPN/hücresel geçiş yok. |
| Temizlik | Yalnızca uygulamanın sahipli bekleyen dosyaları; oynatma başarısız olsa da yayımlanan dosya korunur. |
| Doğrulama | Yerel ağ tasarımı kaynak kontrollerinden geçti; gerçek ağ gözlemi yayın koşulu. |

[Güvenlik ayrıntıları](docs/SECURITY.md) · [Mimari](docs/ARCHITECTURE.md)

## Kapsamlı TV kumandası yol haritası

| Planlanan grup | Güvenli yaklaşım |
|---|---|
| USB / çıkarılabilir medya | TV üzerinde seçilen dosya veya klasöre salt okunur, sınırlı erişim ve yerel oynatma; cihaz desteği doğrulanmalı. |
| Gezinme ve uygulama kontrolü | Açık onaylı anlamsal gezinme ve desteklenen uygulama/medya API’leri; ham shell veya sınırsız giriş yok. |
| Canlı görüntü | Yeni fiziksel yakalama onayı, sınırlı kimlik doğrulamalı yerel akış; kayıt ve korumalı içerik atlatma yok. |
| Duvar kâğıdı | Yerel doğrulanmış görsel ve TV onayı; sistem duvar kâğıdı yalnızca destekleniyorsa. |

Tümü planlanmaktadır ve cihaz/izin uyumluluğuna bağlıdır. Mevcut önizleme henüz tam sistem kumandası değildir.

## Önceki açık kaynak QA ekranları — yalnızca doğrulama

| Telefon uygulaması | TV alıcısı |
|---|---|
| Yerel dosya seçin; TV kimliğiyle eşleştirin, Dosyalar/Göster modunu seçin ve desteklenen kumanda/widget işlevlerini kullanın. | Alıcıyı başlatın, tek kullanımlık eşleştirme izinlerini verin, doğrulanmış aktarımı kaydedin, medyayı gösterin veya eşleştirmeyi iptal edin. |

<table>
<tr>
<td align="center"><strong>Telefon — eşleştirilmemiş ilk ekran</strong></td>
<td align="center"><strong>TV alıcısı — yatay emülatör önizlemesi</strong></td>
</tr>
<tr>
<td align="center"><img src="docs/images/screenshots/phone-v4-api34.png" width="270" alt="Telefon — eşleştirilmemiş ilk ekran"></td>
<td align="center"><img src="docs/images/screenshots/receiver-v4-api34.png" width="540" alt="TV alıcısı — yatay emülatör önizlemesi"></td>
</tr>
</table>

Önceki V4 QA APK’larından temiz Android 14 emülatöründe alınmış gerçek ekran görüntüleri. Alıcı kapalıydı, eşleştirme başlatılmadı. Yatay alıcı önizlemesi **fiziksel Android TV** veya başarılı aktarım kanıtı değildir. [Görüntü ayrıntıları](docs/images/screenshots/README.md).

## Doğrulanmış geliştirme durumu

| Kontrol | Son doğrulama |
|---|---|
| Yerel davranış testleri | **89/89 başarılı (V6b)** |
| Statik kaynak kontrolleri | **59/59 başarılı (V6b)** |
| Android API 35 kaynak ve Java derlemesi | İki V6b uygulaması başarılı (6/6 adım) |
| Çevrimdışı iç QA derleme/imza | **37/37 adım başarılı (V4)**; yalnız V6b alıcı iç QA **19/19**; telefon QA veya açık APK yok |
| Önceki temiz Android 14 telefon emülatörü | APK kuruldu, Main açıldı, eşleştirilmemiş kumandalar devre dışı, eksik/geçersiz adres reddedildi |
| V4 emülatör görüntü doğrulaması | İki tam QA APK kuruldu/açıldı, 1080×1920 ve 1920×1080 gerçek görüntüler; 25/25 adım başarılı |
| Son sabit-port gerçek TV/aktarım/ağ doğrulaması | Bekliyor; geniş cihaz uyumluluğu iddiası yok |
| Herkese açık APK ve yayın imza anahtarı | Henüz yok; geçici QA imzası yayın değildir |

## Sorun giderme

| Durum | Kontrol |
|---|---|
| TV bulunamıyor | Aynı özel ağ, alıcının çalışması ve doğru sayısal adres. |
| Eşleştirme reddedildi | Tam kimlik ve kodu kontrol edin, süresi bittiyse tekrar fiziksel onay açın. |
| Alıcı başlatılamıyor | TCP 18080/18443 meşgul olabilir; başka uygulamayı durdurmayın. |
| %100 ama başarı yok | Hedef doğrulama ve yayın sonucunu bekleyin, hemen tekrar göndermeyin. |
| Dosya kaydedildi ama gösterilmedi | Alıcı ekranını görünür tutun; medya biçimi desteklenmeyebilir, kaydedilen dosya korunur. |
| Diğer oynatıcıda kumanda yok | Kontroller yalnızca LumaLAN yerleşik oynatıcısına yöneliktir. |
| IP değişti | Alıcıyı yeniden açıp fiziksel eşleştirme yapın. |

## Derleme ve katkı

- [Derleme](docs/BUILD.md): JDK 17, Android SDK 35, AGP 8.8.2, Gradle 8.10.2. Resmi wrapper henüz dahil değil.
- [Testler](docs/TESTING.md) · [Gerçek cihaz kabul matrisi](docs/REAL-DEVICE-TESTING.md).
- [Ajan/geliştirici kılavuzu](AGENTS.md): yerel ağ, dosya bütünlüğü ve güvenlik.
- [Lisans ve bildirimler](docs/LICENSE-STATUS.md).

## Lisans

[MIT](LICENSE) · Telif Hakkı © 2026 ALBISKAR.

