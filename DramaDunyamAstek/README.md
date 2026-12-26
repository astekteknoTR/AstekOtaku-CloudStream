# DramaDunyam Astek Beta
AstekOtaku'nun özgün Kotlin taslağı. Mevcut üçüncü taraf DramaDunyam eklentisinden ayrı bir kayıt olarak tutulur; kod kopyalanmadı.

**Durum:** Beta, canlı katalog ve video oynatımı kapalı. AccessConfig.kt yalnızca katalog erişim yetkisi ve hak sahibinin video oynatma izni sağlandığında doldurulmalıdır. İzinler olmadan gerçek site kazınmaz ve video bağlantıları çözümlenmez. Bu paket canlı oynatma testi yapılmış bir eklenti değildir.

Türkçe dublaj, Türkçe altyazı, alternatif başlık arama, Asya dizileri, tür eşleştirmeleri; 16 test + 3 API smoke test başarılı. Kotlin 2.3.0 ve D8 8.13.19 ile paketlendi. Gradle `./gradlew :DramaDunyamAstek:make` için mevcut kök Gradle yapılandırması kullanılır. Gradle bağımlılık erişimi yerel ağda engellendi; alternatif derleme kullanıldı.

Bu modül mevcut DramaDunyam v6 ile çakışmamak için farklı internalName (DramaDunyamAstek) ve görünür sağlayıcı adına sahiptir.
