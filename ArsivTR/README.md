# ArsivTR

Internet Archive'daki açık lisanslı Türkçe içerikler için CloudStream eklentisi.

Lisans etiketini yükleyen kişi seçtiği için etiket tek başına yeterli sayılmaz. Bir video ancak
Creative Commons lisanslıysa **ve** yayıncısının hesabı ya da koleksiyonu `Sources.kt` listesindeyse oynatılır.
Yeni yayıncı eklemeden önce yükleyenin hak sahibi olduğunu doğrula.

- Derleme: `./gradlew :ArsivTR:make` (JDK 17 ve Android SDK)
- Kataloğa ekleme: `python3 tools/add_arsivtr.py ArsivTR/build/ArsivTR.cs3`
- `test/`: ağ kullanmadan, kayıtlı yanıtlarla çalışan testler. Gradle derlemesine dahil değildir.

Test fikstürlerinde yayıncı adresleri depoda tutulmaz; yerel test için `ARSIVTR_TERADIGMA_UPLOADER` ve `ARSIVTR_ZEYTIN_UPLOADER` ortam değişkenleri gerekir.
