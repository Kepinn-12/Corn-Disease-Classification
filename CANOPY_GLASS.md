# JagungSehat · Canopy Glass

Pemeriksaan Android pada 23 Desember 2026. APK debug tersedia di `composeApp/build/outputs/apk/debug/composeApp-debug.apk` dan arsip tangkapan layar lokal di `build/Canopy-Glass-screenshots.zip`. Keduanya adalah keluaran lokal yang diabaikan Git.

## Implementasi

- `commonMain/.../shared/CornApp.kt` menghubungkan alur dan state. Folder baru `presentation/` memuat `CanopyTheme.kt`, `Components.kt`, `Navigation.kt`, `Welcome.kt`, `Inspection.kt`, `Result.kt`, `History.kt`, `Guide.kt`, dan `Settings.kt`.
- Panel berwarna transparan, garis tipis, dan transisi 220 ms menjaga tulisan tetap tajam. Tombol utama setinggi minimal 58 dp. Font sistem mengikuti ukuran Android dengan opsi perbesaran tambahan 15%. Navigasi mengambang hanya tampil di Beranda, Riwayat, dan Panduan.
- `androidMain/.../MainActivity.kt` menyediakan aset lokal, navigasi Kembali, warna bilah sistem dan preferensi `canopy_ui`. Splash menggunakan tema Android dan logo lokal tanpa penundaan. Sumber daya baru mencakup `canopy_mark.xml`, `launch_screen.xml`, dan lima [foto berlisensi](PHOTO_CREDITS.md). `styles.xml` dan `ic_app.xml` diperbarui.
- Perubahan `CornViewModel.kt` dan `ScanUiState.kt` hanya menandai tahap inferensi dengan `analyzing` untuk membedakannya dari pembacaan foto. Pemicu pemeriksaan tetap berupa tindakan pengguna.
- `LiteRtCornClassifier.kt`, `AndroidImageReader.kt`, `Prediction.kt`, `LocalHistoryRepository.kt`, semua aset model, versi alat, SDK, dan dependensi tidak berubah.

## Integritas model

Nilai SHA-256 berikut sama sebelum perubahan, setelah perubahan, dan pada berkas di dalam APK. Kedua aset di APK dibandingkan pula byte demi byte dengan sumber. TFLite tetap dikemas tanpa kompresi.

| Aset | SHA-256 sebelum, sesudah, dan di APK |
|---|---|
| corn_disease.tflite | `90A5D2AC119BC2FEAAA47459ECA8AE7D179F54DFF24A204B695CDB008289D85F` |
| labels.txt | `815C79783BB092927AB1B5B7FD2F952E056065694CA7B4173AE19EFC849DBB84` |

FlatBuffer TFL3 memuat 108 operasi. Input `FLOAT32 [1,224,224,3]` dan output `FLOAT32 [1,3]` sesuai dengan pemeriksaan interpreter. Urutan label tetap `karat_daun`, `bercak_daun_abu_abu`, `hawar_daun`.

Commit `cde927e` mengganti model. `model-info/SHA256.txt` masih merujuk ke `2b04236346a612c0ce8a50e2d0674cf949efe12f9b8bafa3669e4114e09fc981`. Nama tensor input sekarang `serving_default_input_layer_5:0`, sedangkan arsip mencatat `serving_default_keras_tensor_536:0`. Tidak tersedia bukti yang memasangkan bobot ini dengan metrik arsip 85,88% / 83,70% maupun eksperimen 91,76% / 91,29% (akurasi / macro F1). Angka evaluasi tidak ditampilkan di aplikasi.

## Validasi

| Pemeriksaan | Hasil |
|---|---|
| `.\gradlew.bat :composeApp:assembleDebug --offline` | Berhasil dengan JDK 17 dan cache lokal |
| `.\gradlew.bat :composeApp:testDebugUnitTest --offline` | 9 lulus, meliputi 5 pengujian prediksi dan 4 pengujian navigasi baru di `NavigationTest.kt` |
| Emulator CanopyTest | Android API 37, x86_64, mode pesawat, Wi-Fi nonaktif. Beranda diperiksa pada 320 × 568, 360 × 780 dan 600 × 1000 dp. Skala huruf Android 150% diuji di layar kecil |
| Kamera dan galeri | Aplikasi kamera sistem menerima dan mengembalikan foto virtual. Photo Picker membuka berkas lokal. Pembatalan, penggantian foto, pratinjau utuh, dan pesan gagal saat membuka berkas rusak diperiksa |
| Prediksi | Inferensi LiteRT offline berhasil. Layar proses, hasil, rincian skor, dan akses panduan diperiksa. Peringatan skor rendah diuji dengan satu catatan simulasi berlabel 41% di emulator |
| Ketukan berulang dan rotasi | Dua ketukan cepat pada pemeriksaan dan perubahan orientasi menghasilkan satu catatan baru. Judul hasil dan pengantar kamera tetap terlihat di atas gambar pada orientasi lanskap |
| Riwayat | Hasil uji bertahan setelah aplikasi dimulai ulang dan APK diperbarui. Detail tanpa foto, batal hapus, konfirmasi hapus, dan kondisi kosong setelah aplikasi dimulai ulang diperiksa pada data uji saja |

Arsip memuat 27 tangkapan layar dari sesi pengujian redesign, termasuk simulasi keyakinan rendah pada detail riwayat. Uji ini memeriksa alur aplikasi. Foto contoh dan kamera virtual tidak mengukur akurasi lapangan. Pengujian perangkat fisik API 24–35, penggunaan di bawah sinar matahari, TalkBack, dan kesesuaian output dengan notebook pelatihan masih diperlukan. Pengembangan kamera internal diperlukan hanya jika bingkai panduan harus muncul pada bidikan langsung.
