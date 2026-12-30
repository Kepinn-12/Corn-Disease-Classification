# JagungSehat — KKN-Corn-Disease

Aplikasi KMP untuk membantu pengamatan penyakit daun jagung melalui kamera atau galeri. Model MobileNetV3-Small hasil fine-tuning disertakan langsung; analisis berjalan melalui LiteRT di perangkat Android tanpa API, login, atau server.

## Menjalankan di Android Studio (Windows)

1. Ekstrak ZIP ke folder proyek, misalnya `D:\Proyek\KKN-Corn-Disease`.
2. Buka **folder KKN-Corn-Disease** yang berisi `settings.gradle.kts` melalui File > Open.
3. Pilih **Gradle JDK 17** yang sudah dipakai proyek DapurHemat (Settings > Build, Execution, Deployment > Build Tools > Gradle).
4. Pastikan Android SDK yang dipilih sama dengan DapurHemat dan memiliki Android SDK Platform 35 / Build Tools 34.0.0. Biarkan Android Studio membuat `local.properties`; jangan menyalin lokasi SDK komputer lain.
5. Sync Project with Gradle Files. Pilih modul `composeApp` dan perangkat Android fisik atau emulator, lalu Run.

Gradle Wrapper telah disertakan. Tidak perlu memasang Gradle secara manual. Dari PowerShell (di root proyek):

```powershell
.\gradlew.bat :composeApp:assembleDebug
.\gradlew.bat :composeApp:testDebugUnitTest
```

APK debug hasil build: `composeApp\build\outputs\apk\debug\composeApp-debug.apk`.

Apabila seluruh dependensi sudah di-cache, gunakan:

```powershell
.\gradlew.bat --offline :composeApp:assembleDebug
```
## Fitur

- Kamera (foto penuh melalui FileProvider untuk aplikasi kamera bawaan).
- Photo Picker Android untuk mengambil gambar dari galeri.
- Pratinjau dan tombol Analisis foto.
- Inferensi LiteRT sepenuhnya offline, dengan skor untuk semua tiga kelas.
- Panduan tindak lanjut untuk tiap dugaan penyakit, termasuk pemeriksaan di kebun, kapan berkonsultasi dengan penyuluh, dan pencegahan untuk musim berikutnya setelah penyakit dikonfirmasi.
- Untuk skor teratas di bawah 60%, hasil meminta pengguna mengambil ulang foto dan menampilkan saran pemeriksaan umum.
- Riwayat lokal maksimal 100 hasil; pengguna dapat membuka rincian atau menghapus semua hasil.
- Foto asli tidak disimpan dalam riwayat. Foto temporer dari kamera dihapus setelah diproses.
- Panduan penggunaan dan keterbatasan model.

## Struktur proyek

```text
KKN-Corn-Disease/
├── gradle/libs.versions.toml
├── gradle/wrapper/
├── gradlew / gradlew.bat
├── model-info/
└── composeApp/
    ├── build.gradle.kts
    └── src/
        ├── commonMain/kotlin/id/kkn/corndisease/shared/
        │   ├── CornApp.kt                 # UI Compose Multiplatform
        │   ├── Prediction.kt              # Kelas, skor, kontrak riwayat
        │   └── ScanUiState.kt             # State UI
        ├── commonTest/                    # Unit test logika prediksi
        └── androidMain/
            ├── AndroidManifest.xml
            ├── assets/
            │   ├── corn_disease.tflite
            │   └── labels.txt
            ├── res/
            └── kotlin/id/kkn/corndisease/
                ├── MainActivity.kt        # Integrasi kamera & photo picker
                ├── AndroidImageReader.kt  # Dekode & orientasi EXIF
                ├── LiteRtCornClassifier.kt # Inferensi on-device
                ├── CornViewModel.kt       # State & pengaturan alur
                └── LocalHistoryRepository.kt
```

UI, tipe data, evaluasi skor, dan kontrak penyimpanan berada di `commonMain`. Implementasi Android-specific berada di `androidMain`. Target iOS tidak diaktifkan secara default untuk menghindari unduhan Kotlin/Native dan tooling Xcode yang belum diperlukan. Saat pengembangan iOS di Mac nanti, aktifkan target dengan `-PenableIos=true`; implementasi kamera, pemilihan foto, inferensi, penyimpanan, dan host iOS masih perlu dibangun dan diuji. Belum ada APK/IPA lintas platform otomatis.

## Kontrak model

Model berasal dari `corn_results_finetuned.zip` yang telah tersedia sebelumnya. File TFLite asli tidak diubah. Hash SHA-256 berada di `model-info/SHA256.txt`.

- Input float32: `[1, 224, 224, 3]`, RGB.
- Preprocessing: resize bilinear ke 224 × 224 dan nilai piksel 0 s.d. 255. Tidak dibagi 255 karena rescaling merupakan bagian model Keras MobileNetV3.
- Foto yang sangat besar didekode dengan subsampling untuk mengendalikan RAM; metadata EXIF diperhitungkan. Ini dapat menghasilkan perbedaan kecil dari pipeline notebook.
- Output float32: `[1, 3]` dengan softmax.
- Urutan label: `karat_daun`, `bercak_daun_abu_abu`, `hawar_daun`.
- Akurasi validasi: 87,06%; akurasi pengujian: 85,88% (170 citra); macro F1 pengujian: 83,70%. Data asli: `model-info/metrics.csv`, `validation_comparison.csv`, `confusion_matrix.csv`.
- Model **tidak memiliki kelas sehat, bukan jagung, atau penyakit lain**. Softmax tetap menghasilkan salah satu kelas walaupun gambar di luar cakupan. Ambang 60% adalah heuristik tampilan, bukan ambang yang sudah divalidasi dan bukan deteksi out-of-distribution.
- Panduan tindak lanjut membantu mencocokkan gejala dengan kondisi di kebun. Konfirmasi penyakit dengan penyuluh sebelum memilih perlakuan.

### Mengganti model dengan checkpoint yang lebih baik

Ekspor model pelatihan terbaru ke TFLite dan gunakan label yang sama; ganti aset `corn_disease.tflite` dan `labels.txt`. Pastikan kontrak input/output, skala, dan urutan kelas tetap sama; perbarui informasi evaluasi di Panduan serta `model-info/`. Jika bentuk tensor berbeda, sesuaikan classifier sebelum build.

## Uji perangkat

- Analisis foto dari galeri untuk ketiga kelas dan periksa apakah panduan yang sesuai tersedia di hasil dan di detail Riwayat.
- Untuk foto dengan skor teratas di bawah 60%, periksa status hasil, petunjuk foto ulang, dan tombol kamera pada hasil pemeriksaan baru.
- Ambil foto melalui kamera, termasuk orientasi potret dan lanskap; uji batal kamera/galeri.
- Mulai ulang aplikasi; cek riwayat disimpan.
- Aktifkan mode pesawat dan ulangi inferensi; hasil harus tetap tersedia.
- Hapus riwayat, konfirmasi, dan periksa kembali setelah membuka ulang aplikasi.
- Bandingkan citra evaluasi identik dengan hasil Colab untuk memeriksa kesesuaian skor float32.
- Uji foto sehat/objek lain hanya untuk mempelajari keterbatasan model, bukan mengukur kemampuan mengenali kelas sehat.

## Atribusi

Dataset Corn Diseases v2 (No tile), Corn Disease 7, CC BY 4.0:
https://universe.roboflow.com/corn-disease-7/corn-diseases-oxojk/dataset/2

Lisensi: https://creativecommons.org/licenses/by/4.0/

Perubahan: seleksi anotasi satu kelas, pelabelan gambar utuh, resize 224×224, grouped split, fine-tuning, dan seleksi menurut validation loss. Lihat `model-info/SOURCE.txt`.

### Rujukan gejala dan panduan tindak lanjut

- [Karat daun jagung, BBPOPT Kementerian Pertanian](https://bbpopt.tanamanpangan.pertanian.go.id/artikel/penyakit-karat-daun-tanaman-jagung)
- [Common rust, University of Minnesota Extension](https://extension.umn.edu/agriculture/crop-production/corn/common-rust-on-corn)
- [Gray leaf spot, University of Minnesota Extension](https://extension.umn.edu/agriculture/crop-production/corn/gray-leaf-spot-on-corn)
- [Northern corn leaf blight, University of Minnesota Extension](https://extension.umn.edu/agriculture/crop-production/corn/northern-corn-leaf-blight)

Label hawar daun pada dataset bersifat umum. Kesesuaian langkah pencegahan bergantung pada jenis penyakit yang dikonfirmasi di lapangan.
