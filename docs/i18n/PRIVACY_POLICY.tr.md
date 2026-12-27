# Gizlilik Politikası â€” SlabYard

**Yürürlük Tarihi:** 2026-04-01  
**Geliştirici:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Kayıtlı Adres:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`), çevrimdışı öncelikli bir beton hacmi, donatı programı ve döküm teklifi hesaplayıcısı olarak tasarlanmıştır. Veri toplamayı en aza indiriyoruz ve üçüncü taraf reklam SDK'ları veya analitik izleyiciler içermiyoruz.

## 1. Yerel Cihaz İçi Depolama
- İş sahaları, döşeme/temel hesaplamaları, tedarikçi hazır beton ön ayarları ve şirket teklif antetli kağıt ayarları, Android Room ve Jetpack DataStore kullanılarak cihazınızda yerel olarak saklanır.
- Temel hesaplayıcılar, donatı ızgaraları, CSV/JSON/PDF dışa aktarımları, Glance ana ekran bileşeni ve Döküm Zamanlayıcısı bildirimleri sıfır internet bağlantısı ve zorunlu hesap oluşturma olmadan çalışır.

## 2. İsteğe Bağlı Bulut Senkronizasyonu & Kimlik Doğrulama
- *Eşitleme & Pro* içinde açıkça **Google ile Oturum Aç** seçeneğini seçerseniz, SlabYard müteahhit hesabınızı doğrulamak için yalnızca Android Credential Manager ve Firebase Kimlik Doğrulaması'nı (`fleet-02-maani`, tenant `slab-yard-te4h5`) kullanır.
- **Buluta Gönder** veya **Buluttan Çek** öğesine dokunduğunuzda, proje defterleriniz ve tedarikçi ön ayarlarınız kimliği doğrulanmış kullanıcı kimliğinize (`users/{uid}/projects`) ait olan adlandırılmış bulut Firestore veritabanına (`slab-yard`) eşitlenir.

## 3. İsteğe Bağlı Yapay Zeka Fotoğraf-Döküm Metrajı
- Pro kullanıcılar Android Fotoğraf Seçici aracılığıyla **Kroki Fotoğrafını Tara** özelliğini kullandığında, seçilen görüntü, beton ölçülerini, donatı aralıklarını ve hazır beton fiyatlandırmasını düzenlenebilir alan panonuza çıkarmak için özel olarak Firebase AI Logic (`gemini-2.5-flash`) üzerinden gönderilir.
- SlabYard sıfır arka plan fotoğraf izni ister (`READ_MEDIA_IMAGES` istenmez; yalnızca seçtiğiniz tek fotoğraf için sistem Fotoğraf Seçici URI erişimi).

## 4. Google Play Faturalandırma
- İsteğe Bağlı Pro yükseltmeleri (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) yalnızca Google Play Faturalandırma Kitaplığı tarafından işlenir. Northfield Software LTD ödeme kartı bilgilerinizi asla almaz veya saklamaz.

## 5. Bildirimler
- Bildirim izni (`POST_NOTIFICATIONS`), yalnızca beton teslimatı ve priz süresi pencereleri sırasında sizi uyarmak için isteğe bağlı Döküm Planı Zamanlayıcısı'nı başlattığınızda istenir.

## 6. Veri Silme & İletişim
- İstediğiniz zaman uygulama içindeki iş girişlerini kapatabilir veya silebilirsiniz. İsteğe bağlı buluta eşitlenmiş proje kayıtlarının silinmesini istemek için, hesap e-postanızla birlikte `maanindersinghsidhu@gmail.com` adresine e-posta gönderin.
