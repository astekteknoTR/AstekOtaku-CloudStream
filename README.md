# AstekOtaku TR — CloudStream eklenti deposu

Bu depo, [recloudstream/TestPlugins](https://github.com/recloudstream/TestPlugins) resmi şablonunun Gradle/CloudStream eklenti düzenini temel alır. AstekOtaku web sitesi ve APK projesinden bağımsızdır.

## Kapsam ve içerik politikası

Bağımsız `AstekOtakuTest` eklentisi yayından kaldırılmıştır. Açık lisanslı test kaynağı yalnızca ana `AstekOtaku` eklentisinin içinde korunur.

- Şu an yalnızca oynatma testi için Blender Foundation'ın **Big Buck Bunny** filmi bulunur. Film CC BY 3.0 lisanslıdır ve atıf gerektirir: `© copyright 2008, Blender Foundation / www.bigbuckbunny.org`. Lisans ayrıntısı: [resmî film sayfası](https://peach.blender.org/about/).
- Test akışı Mux tarafından barındırılan HLS master playlist'tir: `https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8`. Eklenti sabit kalite URL'leri üretmez; oynatıcı master playlist'in sunduğu gerçek HLS varyantlarını kullanır.
- Bu akışta Türkçe altyazı veya dublaj sunulmaz. Kod `loadLinks` altyazı callback'ini CloudStream API uyumluluğu için sağlar. Yeni anime sağlayıcıları sadece yasal dağıtım izni bulunan katalog ve yayınlara bağlanmalıdır.
- `LicensedAnimeSupport.kt`, gerçek altyazılı/dublajlı akış URL'leri olan kayıtları CloudStream `Anime` araması, sezon/bölüm, `DubStatus.Subbed`/`DubStatus.Dubbed`, Türkçe altyazı ve HLS/DASH/Video bağlantılarına dönüştüren ortak yardımcıları sağlar. Hiçbir örnek içerikte olmayan dublaj veya altyazıyı varmış gibi göstermiyoruz.

## Yerel derleme

Gereksinimler: JDK 17, Android SDK (API 35) ve Gradle bağımlılıklarına erişim.

```powershell
.\gradlew.bat --no-daemon make makePluginsJson
```

Üretilen `.cs3` dosyaları ve `build/plugins.json` çıktısı GitHub Actions tarafından `builds` dalında yayımlanır. `repo.json` kaynak dalında doğru sahibi gösterir; yayın dalına kopyalanırken iş akışı `GITHUB_REPOSITORY` değerinden adresi üretir.

## GitHub Actions yayını

`main` dalına yapılan kod değişiklikleri derlemeyi başlatır. İş akışı Java 17/Android SDK'yı hazırlar, resmi Gradle görevleriyle `.cs3` ve `plugins.json` üretir, sonra yalnızca dağıtım çıktısını `builds` dalına yazar. GitHub Actions için varsayılan `GITHUB_TOKEN` dışında ek secret gerekmez.

CloudStream'e eklenecek manifest adresi:

`https://raw.githubusercontent.com/astekteknoTR/AstekOtaku-CloudStream/main/repo.json`

## Android / Android TV

Modül `minSdk 21`, `compileSdk 35`, Java 8 bytecode kullanır ve CloudStream'in kendi oynatıcısına akış verir; özel dokunmatik arayüz gerektirmez. Android TV'de gerçek cihaz doğrulaması, CloudStream uygulamasına repo ekleyip test videosunu açmayı gerektirir; bu çalışma ortamında Android/TV cihazı yoktur.


## Coklu saglayici mimarisi

Bu depo, [WioAnime](https://github.com/Wiojelt/WioAnime) deposundaki birlestirici ana eklenti ve ayri kurulabilen saglayici eklentileri desenini mimari referans olarak kullanir. WioAnime'nin `.cs3` dosyalari veya saglayici kodlari kopyalanmamistir. Incelenen WioAnime dalinda Kotlin kaynak kodu ve lisans dosyasi bulunmadigindan yalnizca herkese acik depo yapisi ve README aciklamasi incelenmistir.

- `AstekOtaku` ana eklentisi, `AstekOtakuSourceRegistry` icindeki izinli kaynaklari tek CloudStream arama saglayicisinda birlestirir. Eklenti ayarlarindaki onay kutulari her kaynagi ayri ayri acar/kapatir. Bir kaynagin hata vermesi digerlerinin aramasini durdurmaz.
- Her kaynak bagimsiz Gradle modulu ve `@CloudstreamPlugin` giris sinifi olarak paketlenir. Her modulun kendi `.cs3`, `version`, aciklama ve `iconUrl` metadata'si vardir. Saglayici sinifi `providers/<ModuleName>/src/main/kotlin` altinda yer alir; ana modul bu dizinleri de ekler ve registry'deki kaynaklari kaydeder.
- Yeni saglayici eklemek icin modulu `settings.gradle.kts` dosyasina ekleyin, API sinifini `providers/<ModuleName>/src/main/kotlin` altina koyun, modul plugin girisini ve `build.gradle.kts` metadata'sini ekleyin, ayni API sinifini `AstekOtakuSourceRegistry`'ye kaydedin.
- GitHub Actions `make makePluginsJson` ile tum modulleri derler, `.cs3` dosyalarini ve metadata indeksini mevcut `builds` dalinda yayinlar. Mevcut repo adresi degismez.

### Kaynak ve lisans kurali

Registry'de su anda yalnizca CC BY 3.0 lisansli Big Buck Bunny oynatma testi bulunur; bu bir anime katalog veya stream saglayicisi degildir. Ana eklenti kaynagin sagladigi altyazi, dublaj, sezon, bolum ve kalite bilgilerini aynen aktarir; test kaynaginda olmayan anime, Turkce altyazi veya dublaj uydurmaz. Yeni anime kaynagi ancak katalog/video dagitim izni ve eklenti kodu icin yeniden dagitim lisansi dogrulandiktan sonra eklenmelidir.
