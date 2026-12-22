# Pemeriksaan versi awal

Tanggal: 22 Desember 2026.

| Pemeriksaan | Hasil |
|---|---|
| Gradle dan plugin proyek | Konfigurasi berhasil menggunakan Gradle 8.10.2, AGP 8.5.2, dan JDK 17 yang tersedia pada cache DapurHemat |
| Model TFLite | SHA-256 cocok dan byte identik dengan aset pada corn_results_finetuned.zip |
| Kontrak tensor model | FlatBuffer valid: input FLOAT32 [1,224,224,3], output FLOAT32 [1,3] |
| Gradle `assembleDebug` dengan runtime asli | Terblokir: Artefak LiteRT 1.4.1 belum tersedia pada cache offline dan akses Maven Google tidak tersedia di lingkungan pemeriksaan |
| Kompilasi Kotlin Android + commonMain | Lolos pada salinan validasi dengan shim API LiteRT khusus untuk pemeriksaan kompilasi |
| Manifest, resources, asset merge | Lolos pada salinan validasi; TFLite terdeteksi pada merged assets |
| Unit test logika prediksi | 5/5 lulus melalui JUnit 4.13.2, dikompilasi dengan Kotlin 2.0.21, menggunakan kelas logika prediksi yang sama |
| APK yang dapat melakukan inferensi | Belum dibangun / belum diuji karena runtime asli belum tersedia |
| Kamera, galeri, UI di perangkat | Belum diuji secara langsung pada emulator/perangkat |
| iOS | Target opsional; belum diimplementasikan atau diuji |

Shim kompilasi tidak disertakan dalam source project ini. Proyek yang dikirim menggunakan dependensi LiteRT asli. Unit test menguji pemetaan label, ranking, ambang keyakinan dan penolakan nilai output tidak valid; bukan akurasi inference pada Android. Kompilasi menghasilkan dua peringatan deprecation terkait ikon Compose (tidak memblokir kompilasi). Uji pada perangkat dan perbandingan skor dengan Colab tetap diperlukan.

Untuk membangun APK sesungguhnya, sync Gradle dengan akses jaringan terlebih dahulu, lalu jalankan `.\gradlew.bat :composeApp:assembleDebug`. Setelah semua dependensi tersedia, gunakan flag `--offline` jika diperlukan.
