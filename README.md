# AstekOtaku TR — CloudStream eklenti deposu

Bu depo, [recloudstream/TestPlugins](https://github.com/recloudstream/TestPlugins) resmi şablonunun Gradle/CloudStream eklenti düzenini temel alır. AstekOtaku web sitesi ve APK projesinden bağımsızdır.

## Kapsam ve içerik politikası

- Şu an yalnızca oynatma testi için Blender Foundation'ın **Big Buck Bunny** filmi bulunur. Film CC BY 3.0 lisanslıdır ve atıf gerektirir: `© copyright 2008, Blender Foundation / www.bigbuckbunny.org`. Lisans ayrıntısı: [resmî film sayfası](https://peach.blender.org/about/).
- Test akışı Mux tarafından barındırılan HLS master playlist'tir: `https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8`. Eklenti sabit kalite URL'leri üretmez; oynatıcı master playlist'in sunduğu gerçek HLS varyantlarını kullanır.
- Bu akışta Türkçe altyazı veya dublaj sunulmaz. Kod `loadLinks` altyazı callback'ini CloudStream API uyumluluğu için sağlar. Yeni anime sağlayıcıları sadece yasal dağıtım izni bulunan katalog ve yayınlara bağlanmalıdır.
- `LicensedAnimeSupport.kt`, gerçek alt yazılı/dublajlı akış URL'leri olan kayıtları CloudStream `Anime` araması, sezon/bölüm, `DubStatus.Subbed`/`DubStatus.Dubbed`, Türkçe altyazı ve HLS/DASH/Video bağlantılarına dönüştüren ortak yardımcıları sağlar. Hiçbir örnek içerikte olmayan dublaj veya altyazıyı varmış gibi göstermiyoruz.

## Yerel derleme

Gereksinimler: JDK 17, Android SDK (API 35) ve Gradle bağımlılıklarına erişim.

```powershell
.\gradlew.bat --no-daemon make makePluginsJson
```

Üretilen `.cs3` dosyaları ve `build/plugins.json` çıktısı GitHub Actions tarafından `builds` dalında yayımlanır. `repo.json` yayımlanırken gerçek GitHub sahibi `GITHUB_REPOSITORY` üzerinden ayarlanır; `YOUR_GITHUB_USERNAME` yer tutucusu yerel manifestte ilk GitHub yayını öncesi örnek olarak bulunur.

## GitHub Actions yayını

`main` dalına yapılan kod değişiklikleri derlemeyi başlatır. İş akışı Java 17/Android SDK'yı hazırlar, resmi Gradle görevleriyle `.cs3` ve `plugins.json` üretir, sonra yalnızca dağıtım çıktısını `builds` dalına yazar. GitHub Actions için varsayılan `GITHUB_TOKEN` dışında ek secret gerekmez.

İlk başarılı GitHub yayını sonrasında CloudStream'e eklenebilecek manifest adresi:

`https://raw.githubusercontent.com/<GitHub-sahibi>/AstekOtaku-CloudStream/builds/repo.json`

## Android / Android TV

Modül `minSdk 21`, `compileSdk 35`, Java 8 bytecode kullanır ve CloudStream'in kendi oynatıcısına akış verir; özel dokunmatik arayüz gerektirmez. Android TV'de gerçek cihaz doğrulaması, CloudStream uygulamasına repo ekleyip test videosunu açmayı gerektirir; bu çalışma ortamında Android/TV cihazı yoktur.
