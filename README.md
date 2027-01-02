![Logo TaniSehat](docs/logo.svg)

# TaniSehat

**Kenali tanaman, jaga kesehatan**

Pemeriksaan kesehatan tanaman berbasis AI.

TaniSehat adalah aplikasi Android untuk membantu petani mencocokkan gejala pada tanaman dengan **14 kondisi jagung dan padi**. Pengguna memilih tanaman dan memotret bagian yang ingin diperiksa. Analisis, panduan dan riwayat tersedia **offline** tanpa akun, server atau API eksternal.

## Latar belakang dan tujuan

Aplikasi ini dikembangkan untuk program kerja KKN di **Desa Sidomukti, Kecamatan Sekampung, Kabupaten Lampung Timur**. Petani, kelompok tani dan pendamping lapangan dapat memakainya untuk mengenali tanda awal, membandingkan beberapa rumpun atau tanaman, serta menyiapkan catatan sebelum berkonsultasi dengan penyuluh.

> Hasil foto adalah dugaan awal. Skor model tidak menunjukkan tingkat keparahan. Periksa kondisi di lahan dan konsultasikan tindakan pengendalian sebelum menggunakan bahan kimia.

## Fitur dan status

| Fitur | Implementasi Android |
|---|---|
| Beranda | Pilihan Jagung atau Padi, petunjuk foto, akses ke katalog tanaman aktif |
| Kamera dan galeri | Kamera sistem melalui FileProvider dan pemilih foto Android, koreksi EXIF dan pratinjau |
| Kualitas gambar | Resolusi sumber, pencahayaan, kontras dan ketajaman. Foto yang ditolak tidak masuk ke model penyakit |
| Tampilan daun | Analisis warna HSV dan tekstur, disertai peringatan yang dapat dikonfirmasi |
| Evaluasi prediksi | Skor dua kelas teratas, selisih skor dan entropi seluruh kelas. Ambang awal masih eksperimental |
| Inferensi | Dua model LiteRT terbundel. Padi berstatus eksperimental menurut metadata |
| Hasil | Jenis tanaman, kategori, bagian tanaman, langkah pertama dan skor. Hasil meragukan diarahkan ke foto ulang |
| Riwayat | Hanya hasil diterima, termasuk peringatan tersimpan. Filter Semua, Jagung dan Padi, rincian serta konfirmasi hapus semua |
| Panduan | 4 kartu jagung, 10 kartu padi, pencarian nama untuk kedua tanaman dan detail offline |
| iOS | Target framework opsional. Aplikasi dan integrasi perangkat belum tersedia |

Status implementasi dibedakan dari hasil uji perangkat di [catatan verifikasi](BUILD_VERIFICATION.md).

## Panduan pemakaian

1. Pilih tanaman di **Beranda**. Mengganti tanaman membersihkan foto dan hasil yang sedang dibuka. Pemilih dikunci saat pemrosesan.
2. Tekan **Ambil foto** untuk melihat panduan singkat, lalu **Lanjut ke kamera**. Dekatkan kamera hingga bagian daun yang diperiksa memenuhi bingkai. Arahkan kamera ke permukaan daun, kurangi latar belakang dan gunakan cahaya merata. Mundur sedikit bila kamera sulit fokus. Untuk jagung dengan bercak, sertakan bercak dan permukaan daun di sekelilingnya. Untuk padi, pilih daun, pelepah bawah atau leher malai sesuai gejala.
3. Kamera dan galeri memakai pratinjau yang sama. Periksa nama tanaman dan pastikan bagian yang diperiksa jelas, tajam dan cukup terang. Tekan **Periksa sekarang**, atau gunakan **Ambil ulang foto** maupun **Pilih foto lain**. Bila tampilan daun meragukan, **Tetap Periksa** akan langsung memproses foto yang sama. Panduan foto membantu keterbacaan detail. Hasil tetap merupakan identifikasi awal dan perlu dikonfirmasi di lapangan.
4. Baca dugaan dan langkah pertama. Buka panduan terkait untuk mencocokkan ciri di lapangan. Jagung menampilkan semua skor. Padi memperlihatkan tiga skor tertinggi dan tombol **Lihat semua 10 skor**.
5. Gunakan **Riwayat** untuk meninjau pemeriksaan. Di **Panduan**, pilih tanaman dan buka kartu tanpa memotret. Pilihan di sini terpisah dari Beranda. Tombol Kembali menutup detail terlebih dahulu.

### Alur Fase 1 yang sudah aktif

```mermaid
flowchart TD
    A[Pilih jagung atau padi] --> B[Kamera atau galeri]
    B --> C{Dekode dan resolusi sumber}
    C -->|Gagal| R[Ambil ulang atau pilih foto lain]
    C -->|Lolos| D[Pratinjau dan pemeriksaan kualitas]
    D -->|Ditolak| R
    D -->|Lolos| E{Warna dan tekstur}
    E -->|Gagal diperiksa| R
    E -->|Ragu| F{Konfirmasi pengguna}
    F -->|Ganti foto| R
    F -->|Tetap Periksa| G[Pilih model sesuai tanaman]
    E -->|Lolos dan tekan Analisis| G
    G --> H[Inferensi satu kali]
    H --> I{Validasi keluaran dan evaluasi skor}
    I -->|Gagal| J[Coba lagi atau ganti foto]
    I -->|Meragukan| R
    I -->|Diterima| K[Hasil dengan atau tanpa peringatan]
    K --> L[Riwayat lokal beserta status]
    R --> B
```

Kamera sistem dan galeri mengirimkan foto ke `PlantViewModel.receivePhoto`. Tidak ada pemeriksaan tiap frame. Membuka hasil lama dan panduan tidak menjalankan inferensi. Tidak ada model validasi objek tambahan pada Fase 1.

## Teknologi dan arsitektur

| Komponen | Versi atau konfigurasi proyek |
|---|---|
| Kotlin Multiplatform dan plugin Compose Compiler | 2.0.21 |
| Compose Multiplatform | 1.7.0, Material 3, Material Icons Extended |
| Gradle Wrapper dan Android Gradle Plugin | 8.10.2 dan 8.5.2 |
| Java dan Kotlin JVM | JDK 17, target JVM 17 |
| Android | minSdk 24, compileSdk 35, targetSdk 35, aplikasi 0.1.0 (1) |
| LiteRT | 1.4.1, Interpreter dengan dua thread |
| Coroutines dan Serialization JSON | 1.9.0 dan 1.7.3 |
| AndroidX | Activity Compose 1.9.2, Lifecycle ViewModel 2.8.7, Core KTX 1.13.1, ExifInterface 1.3.7 |

Versi mengikuti [katalog Gradle](gradle/libs.versions.toml) dan [modul composeApp](composeApp/build.gradle.kts). Identitas Android tetap `id.kkn.corndisease`.

```mermaid
flowchart LR
    subgraph Shared [commonMain]
        UI[Compose dan navigasi]
        Catalog[Katalog kondisi]
        Engine[ValidationDecisionEngine]
        Quality[ImageQualityValidator]
        Appearance[LeafValidator]
        Policy[PredictionValidator]
        UI --> Catalog
        Engine --> Quality
        Engine --> Appearance
        Engine --> Policy
    end
    subgraph Android [androidMain]
        Host[MainActivity] --> VM[PlantViewModel]
        Host --> UI
        VM --> Read[AndroidImageReader]
        Read --> Check[ImageQualityAnalyzer]
        Check --> Engine
        VM --> Engine
        Engine -->|Tanaman pilihan| Lite[LiteRtPlantClassifier]
        Lite --> Models[Aset jagung atau padi]
        Lite -->|Skor asli| Engine
        Engine -->|Hasil diterima melalui ViewModel| Store[LocalHistoryRepository]
        Store --> Prefs[SharedPreferences]
    end
    VM -->|StateFlow| UI
    UI -->|Aksi| VM
```

### Struktur folder

```text
KKN-Plant-Disease/
├── README.md
├── BUILD_VERIFICATION.md
├── gradle/                         # Katalog versi dan wrapper
├── gradlew, gradlew.bat
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── model-info/                     # Checksum dan kontrak tensor model aktif
│   └── corn_4kelas/                # Konfigurasi dan laporan evaluasi jagung
├── ml/rice/                        # Dokumentasi dan skrip audit data terpisah
└── composeApp/
    ├── build.gradle.kts
    └── src/
        ├── commonMain/composeResources/drawable/  # Logo dan ilustrasi offline
        ├── commonMain/kotlin/id/kkn/tanisehat/shared/
        │   ├── TaniSehatApp.kt
        │   ├── ScanUiState.kt, NavigationState.kt
        │   ├── Prediction.kt, DiseaseInformation.kt
        │   ├── ImageQuality.kt, LeafValidator.kt
        │   ├── ValidationConfig.kt, PredictionValidator.kt
        │   ├── ValidationDecisionEngine.kt, PlantGuidance.kt
        │   └── ui/                 # theme, components, illustrations, screens
        ├── commonTest/             # Prediksi, katalog, navigasi dan piksel
        ├── androidUnitTest/        # Kontrak aset dan simulasi alur validasi
        └── androidMain/
            ├── AndroidManifest.xml, res/
            ├── assets/
            │   ├── corn/           # corn_disease.tflite, labels.txt
            │   └── rice/           # model.tflite, labels.txt, metadata.json
            └── kotlin/id/kkn/tanisehat/
                ├── MainActivity.kt, PlantViewModel.kt
                ├── AndroidImageReader.kt, ImageQualityAnalyzer.kt
                └── LiteRtPlantClassifier.kt, LocalHistoryRepository.kt
```

`commonMain` memuat UI, state navigasi, kontrak penyimpanan dan logika yang bisa diuji tanpa Android. `androidMain` menangani Activity Result, FileProvider, Bitmap, penyimpanan dan interpreter. Di macOS, opsi `-PenableIos=true` mengaktifkan target framework iOS. Host, input foto, penyimpanan dan runtime iOS masih perlu dikembangkan.

## Model dan kelas

| Tanaman | Indeks | Identifier dalam labels.txt | Kondisi | Kategori |
|---|---:|---|---|---|
| Jagung | 0 | `Common_Rust` | Karat Daun | Penyakit |
| Jagung | 1 | `Gray_Leaf_Spot` | Bercak Daun Abu-Abu | Penyakit |
| Jagung | 2 | `Blight` | Hawar Daun | Penyakit |
| Jagung | 3 | `Healthy` | Daun Sehat | Sehat |
| Padi | 0 | `rice_bacterial_leaf_blight` | Hawar Daun Bakteri | Penyakit |
| Padi | 1 | `rice_brown_spot` | Bercak Cokelat | Penyakit |
| Padi | 2 | `rice_healthy` | Padi Sehat | Sehat |
| Padi | 3 | `rice_leaf_blast` | Blas Daun | Penyakit |
| Padi | 4 | `rice_leaf_scald` | Lepuh Daun | Penyakit |
| Padi | 5 | `rice_narrow_brown_spot` | Bercak Cokelat Sempit | Penyakit |
| Padi | 6 | `rice_neck_blast` | Blas Leher Malai | Penyakit |
| Padi | 7 | `rice_hispa` | Serangan Hama Hispa | Hama |
| Padi | 8 | `rice_sheath_blight` | Hawar Pelepah | Penyakit |
| Padi | 9 | `rice_tungro` | Tungro | Penyakit |

### Jagung

MobileNetV3-Small memakai empat kelas. Aset `corn/corn_disease.tflite` cocok dengan model sumber `corn_4kelas_float32.tflite` dari hasil training `hasil_jagung_4kelas_20270102_042739`. SHA-256 aset adalah `619c50e3fe976dc1ee6c8ff5d88c4df07fdc65d56372c56800d1662d1bc00d41`. [Konfigurasi ekspor](model-info/corn_4kelas/konfigurasi.json) dan laporan disimpan di luar APK.

[Laporan klasifikasi](model-info/corn_4kelas/laporan_klasifikasi.csv) dan [matriks kebingungan](model-info/corn_4kelas/confusion_matrix.csv) mencatat 783 prediksi benar dari **837 gambar uji internal Kaggle**, akurasi **93,55%** dan macro F1 **91,70%**. Hasil internal belum menggantikan pengujian lapangan.

Jika `Healthy` mendapat skor tertinggi dan lolos validasi, hasil menampilkan **Terindikasi Sehat**, nama **Daun Sehat** dan panduan pemantauan rutin. Ini tidak menjamin tanaman sehat. Hasil penyakit menampilkan langkah penanganan. `Blight` berarti Hawar Daun tanpa penentuan spesies patogen.

### Padi

Model [padi](ml/rice/README.md) mencakup **8 penyakit, 1 hama dan 1 kelas sehat**. Identitas tanaman, parameter masukan, daftar label, keluaran dan checksum diperiksa terhadap [metadata](composeApp/src/androidMain/assets/rice/metadata.json). Belum ditemukan laporan uji independen yang cocok untuk menyatakan akurasi atau F1 padi.

### Kontrak tensor dan inferensi

| Tanaman | Masukan FLOAT32 | Keluaran FLOAT32 | Aset relatif terhadap androidMain/assets |
|---|---|---|---|
| Jagung | `[1,224,224,3]` | `[1,4]` | `corn/corn_disease.tflite` |
| Padi | `[1,224,224,3]` | `[1,10]` | `rice/model.tflite` |

1. `AndroidImageReader` membaca ukuran, melakukan subsampling untuk membatasi sisi panjang sekitar 1600 piksel dan menerapkan orientasi EXIF pada `Dispatchers.IO`.
2. Pemeriksa kualitas memakai gambar kecil terpisah. Foto untuk inferensi tetap menggunakan jalur yang sama.
3. Classifier menggunakan `corn` hanya untuk Jagung dan `rice` hanya untuk Padi. Keduanya tidak dijalankan bersama untuk menebak tanaman. Classifier memuat aset melalui pemetaan memori dan mencocokkan urutan label serta bentuk dan tipe tensor. Interpreter dipakai kembali selama model aktif sama, lalu ditutup saat berganti model atau ViewModel dilepas.
4. Resize bilinear dengan pusat setengah piksel meregangkan gambar ke 224 × 224. Urutan tensor NHWC. Kanal **RGB float32 0–255** ditulis berurutan. Normalisasi sudah internal. Jangan membagi 255 atau menerapkan softmax kedua.
5. Inferensi berjalan pada `Dispatchers.Default`. Keluaran softmax asli tetap dalam urutan aset. Hanya daftar untuk tampilan yang diurutkan. Jumlah, label, angka tak hingga, NaN, rentang dan jumlah probabilitas diperiksa.

[SHA-256 kedua aset aktif](model-info/SHA256.txt) juga diuji dari modul Android.

## Validasi Fase 1

Konfigurasi terpusat di [ValidationConfig.kt](composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ValidationConfig.kt). Semua nilai di bawah adalah **parameter awal eksperimen**. Sesuaikan setelah menguji foto lapangan pada ponsel sasaran.

### Kualitas foto

`AndroidImageReader` membaca dimensi sumber sebelum subsampling. Jika dimensi valid, orientasi EXIF diterapkan pada foto hasil dekode. `ImageQualityAnalyzer` mengambil piksel dari thumbnail berasio sama di `Dispatchers.Default`. Sisi terpanjang dibatasi 320 piksel tanpa memperbesar foto. Pengambilan piksel tidak mengubah bitmap pratinjau atau masukan model penyakit.

`ImageQualityValidator` menghitung luminans 8 bit dengan pembulatan dari `0,299R + 0,587G + 0,114B`. Satu bidang luminans digunakan kembali untuk Laplacian dan Sobel. Alasan pertama yang terpenuhi menentukan pesan dialog.

| Prioritas | Parameter ImageQualityConfig | Kondisi untuk menghentikan analisis |
|---|---|---|
| 1 | Integritas | Foto gagal dibaca, dimensi atau buffer tidak valid, atau thumbnail tidak cukup untuk kernel 3 × 3 |
| 2 | `minOriginalSide` | Sisi terpendek sumber < 224 piksel |
| 3 | `darkMean`, `darkPixel`, `minDarkRatio` | Rata-rata < 40 dan setidaknya 50% piksel memiliki luminans ≤ 20 |
| 4 | `brightMean`, `brightPixel`, `minBrightRatio` | Rata-rata > 220 dan setidaknya 60% piksel memiliki luminans ≥ 245 |
| 5 | `minContrast`, `lowDetailVariance` | Simpangan baku luminans < 5 dan varians Laplacian < 40 |
| 6 | `minSharpness` | Varians Laplacian empat tetangga < 12 |

Batas resolusi mengikuti ukuran masukan model saat ini. Kombinasi rata-rata dan sebaran intensitas mengurangi risiko menolak daun hijau gelap atau daun dengan sedikit pantulan. Foto hitam dan putih mendapat pesan pencahayaan lebih dahulu. Ambang ketajaman bergantung pada ukuran analisis, sensor dan pemrosesan kamera. Jika `maxSide` berubah, evaluasi ulang ambang Laplacian dan Sobel.

### Tampilan daun secara heuristik

[HeuristicLeafValidator](composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/LeafValidator.kt) memeriksa HSV seluruh thumbnail, area tengah dan tekstur. Ia dapat mengembalikan `Plausible`, `Uncertain` atau `ValidationFailed`. Hanya `Uncertain` yang menawarkan **Tetap Periksa**. Peringatan ini bersifat anjuran. Warna saja tidak dapat menolak foto yang kualitasnya baik.

| Parameter LeafAppearanceConfig | Nilai awal |
|---|---|
| `minSaturation`, `minValue` | S ≥ 0,18 dan V ≥ 0,12 agar diikutkan dalam hitungan warna tanaman |
| `brownStart`, `yellowStart`, `greenStart`, `greenEnd` | Cokelat dan kemerahan 5° sampai < 40°, kuning 40° sampai < 72°, hijau kekuningan sampai hijau 72°–165° |
| `minVegetation`, `minCenterVegetation` | 18% seluruh piksel dan 30% piksel di tengah (separuh lebar dan separuh tinggi) |
| `dominantBrown` | 75% dari seluruh piksel |
| `edgeThreshold` | Besar gradien Sobel ≥ 80 untuk menghitung satu piksel tepi |
| `minEdgeDensity` | 1% piksel bagian dalam memiliki tepi |
| `minAlignedEdges` | 35% tepi berada di satu kelompok arah dominan dari delapan kelompok pada rentang 180° |

Peringatan muncul bila salah satu keadaan berikut terjadi.

- Jumlah proporsi hijau, kuning dan cokelat kurang dari 18% pada foto **dan** kurang dari 30% di tengah.
- Tepi kurang dari 1% **dan** proporsi arah dominan kurang dari 35%.
- Cokelat mencapai 75% atau lebih **dan** salah satu indikator tepi atau arah lemah.

Daun menguning, kering, bercak cokelat atau sedikit hijau tetap dapat diperiksa. Tidak ada syarat bentuk daun tertentu. HSV dan arah garis tidak dapat memastikan spesies. Tangan, kayu, botol hijau, rumput dan objek lain bisa menyerupai warna atau tekstur tanaman. Foto tanaman yang sesuai juga dapat memicu peringatan.

### Skor, margin dan entropi

[PredictionValidator](composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/PredictionValidator.kt) memakai seluruh keluaran satu inferensi. Kedua FlatBuffer memakai operator softmax (kode 25) pada keluaran FLOAT32. Label dan jumlah kelas harus cocok, semua nilai harus terhingga pada rentang 0–1 dan selisih jumlah dari 1 tidak boleh melebihi `1e-5`. Keluaran rusak tidak dinormalisasi ulang.

- `top1` dan `top2` adalah dua probabilitas tertinggi. Skor bersifat relatif terhadap kelas yang tersedia.
- `margin = top1 - top2`. Nilai kecil menandakan dua kelas bersaing ketat.
- `H = -Σ pᵢ ln(pᵢ)` dengan kontribusi nol saat `pᵢ = 0`. Entropi ternormalisasi `H / ln(K)` memakai jumlah kelas aktual. Nilai mendekati 1 menandakan distribusi merata.

| PredictionValidationConfig | Jagung, K = 4 | Padi, K = 10 |
|---|---:|---:|
| `minimumConfidence` | 0,70 | 0,70 |
| `highConfidence` | 0,85 | 0,85 |
| `minimumMargin` | 0,15 | 0,15 |
| `maximumNormalizedEntropy` | 0,75 | 0,75 |

**Hubungan antarambang.** Pada distribusi berjumlah 1 dengan skor tertinggi minimal 0,70, skor kedua maksimal 0,30 sehingga margin minimal 0,40. Entropi terbesar pada batas ini terjadi ketika sisa 0,30 terbagi merata, sekitar 0,6784 untuk empat kelas dan 0,5517 untuk sepuluh kelas. Dengan konfigurasi awal, margin dan entropi tidak menyaring hasil tambahan di atas ambang 0,70. Keduanya tetap dihitung, dicatat dan diuji terpisah agar dapat dikalibrasi. Tidak ada jaminan deteksi objek di luar distribusi data (*out-of-distribution* atau OOD).

### Keputusan dan riwayat

[ValidationDecisionEngine](composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ValidationDecisionEngine.kt) memeriksa kelayakan foto sebelum meneruskan permintaan ke classifier. Pilihan tanaman harus tetap sama. Peringatan yang ditutup tanpa persetujuan tidak menjalankan inferensi.

| Status | Aturan | Tampilan dan penyimpanan |
|---|---|---|
| `INVALID` | Foto rusak, validasi ditolak, kegagalan model atau keluaran tidak valid | Dialog sesuai alasan. Tidak ada diagnosis atau entri baru |
| `UNCERTAIN` | Skor tertinggi < minimum, margin < minimum atau entropi > maksimum | Anjuran foto ulang tanpa diagnosis utama dan penanganan khusus. Tidak disimpan |
| `ACCEPTED_WITH_WARNING` | Semua syarat minimum lolos dan skor tertinggi di bawah batas tinggi, atau pengguna mengonfirmasi peringatan visual | Indikasi perlu konfirmasi. Status dan peringatan kesesuaian ikut disimpan |
| `ACCEPTED` | Semua syarat lolos, skor mencapai batas tinggi dan tidak ada peringatan visual | Indikasi awal, langkah pertama dan riwayat |

Konfirmasi **Tetap Periksa** tidak mengabaikan validasi skor. Foto dengan hasil meragukan tidak menjadi diagnosis meskipun pengguna sudah mengonfirmasi objek. Skor tinggi tidak menjamin diagnosis benar. Model memilih di antara kelas yang tersedia. Objek selain daun jagung dapat memperoleh skor tinggi. Kondisi di luar kelas model juga dapat salah diklasifikasikan.

### Kalibrasi dan Logcat

1. Ubah konfigurasi di `ValidationConfig.kt`. Untuk eksperimen satu tanaman, sesuaikan `corn` atau `rice` secara terpisah, misalnya `corn = PredictionValidationConfig(minimumConfidence = .72f)`. Nilai ini hanya contoh. Pertahankan urutan ambang dan perbarui tes batas sesuai kebijakan baru.
2. Jalankan varian **debug** di Android Studio, buka Logcat dan gunakan filter berikut.

   ```text
   package:id.kkn.corndisease (tag:ImageQuality | tag:LeafValidation | tag:PredictionValidation | tag:PlantInference)
   ```

3. Bandingkan ukuran sumber dan analisis, rata-rata, simpangan baku, ketajaman, proporsi gelap/terang, proporsi HSV, kepadatan dan arah tepi, dua skor tertinggi, margin, entropi, keputusan dan alasan. Durasi dalam milidetik mencakup `decodeMs`, `qualityMs` (termasuk ekstraksi), `appearanceMs`, `inferenceMs` (termasuk pemuatan awal bila perlu) dan `postprocessMs`. Tidak semua tahap berjalan jika foto ditolak.
4. Catat hasil pada [lembar kalibrasi](BUILD_VERIFICATION.md#pencatatan-dan-kalibrasi). Bandingkan salah terima, salah tolak, frekuensi peringatan, hasil meragukan dan durasi per kategori foto. Uji ulang pada kumpulan foto terpisah.

Log validasi dibatasi dengan `ApplicationInfo.FLAG_DEBUGGABLE`. Varian rilis proyek tidak mengaktifkan flag tersebut. Log tidak menyertakan foto, isi buffer, URI, GPS atau lokasi file. Tidak ada pengiriman data ke server.

Tag `PlantInference` mencatat nama aset jagung dan kontrak tensor saat model dimuat. Setelah keluaran valid, tag ini mencatat rentang aktual masukan, empat skor sesuai urutan model, serta indeks dan label dengan skor tertinggi. Status penerimaan hasil tercatat di `PredictionValidation`.

## Informasi dan perawatan tanaman

[Katalog lokal](composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/DiseaseInformation.kt) dipakai bersama oleh hasil, riwayat dan panduan. Setiap entri memuat bagian yang diperiksa, penjelasan, ciri, pemeriksaan lapangan, langkah awal, perawatan, pencegahan, kapan perlu penyuluh dan rujukan. Nama ilmiah yang dicantumkan merujuk penyebab dalam literatur. Label hawar jagung bersifat umum.

Untuk **Daun Sehat** dan **Padi Sehat**, tampilan hanya menyampaikan bagian pada foto tampak sehat dan memberi panduan perawatan. Satu foto tidak mewakili seluruh tanaman atau sawah. Menguning, layu dan mengering juga dapat berasal dari kekurangan air atau gangguan hara. **Kekeringan belum termasuk kelas prediksi.**

## Penyimpanan, privasi dan penggunaan offline

- Model, label dan informasi perawatan ada di perangkat. Aplikasi tidak memerlukan izin internet. Gunakan foto yang tersedia secara lokal saat tanpa jaringan. Membuka situs referensi melalui browser terpisah memerlukan koneksi.
- Kamera sistem menulis file sementara di cache melalui FileProvider. File dihapus setelah dibaca atau dibatalkan. Pemilih foto memberi akses ke gambar pilihan. Riwayat tidak menyalin foto asli.
- `LocalHistoryRepository` menyimpan JSON di SharedPreferences `corn_history`, kunci `records`. Maksimal **100 hasil terbaru gabungan**. Skor menyimpan nama enum, bukan indeks. Hanya pembaca riwayat yang menerima urutan lama `RUST`, `GRAY_LEAF_SPOT`, `BLIGHT` tanpa menambahkan skor sehat. Nilai `classId` lama tidak dipakai untuk memetakan ulang hasil. Nama enum lama dipertahankan dan rekaman tanpa tanaman dibaca sebagai jagung. Rekaman baru menyimpan `validationStatus` dan indikator `appearanceWarning` jika diperlukan. Rincian memakai tanaman dan keputusan yang tersimpan. Untuk rekaman lama tanpa status, aturan sekarang diterapkan pada skor asli. Rekaman dengan skor tidak lengkap tetap dapat dibuka tanpa menyatakan diagnosis.
- Hapus semua memerlukan konfirmasi dan berlaku untuk **kedua tanaman** walaupun filter aktif. Foto pratinjau berada di memori dan dapat hilang bila proses Android dihentikan.

Namespace Kotlin dan Android adalah `id.kkn.tanisehat`. Android tetap memakai `applicationId` lama `id.kkn.corndisease` agar pembaruan dengan kunci penandatanganan yang sama dan versionCode yang sesuai dapat mengakses data lama. Penyimpanan tetap memakai berkas dan kunci asli. Tidak ada penyalinan atau migrasi yang berisiko menggandakan hasil. Jangan mencopot aplikasi sebelum memperbarui.

## Menambah tanaman

1. Tambahkan entri `PlantType`, kelas `Disease` sesuai urutan label, serta informasi dan sumber dalam `DiseaseInformation.kt`. Pertahankan nama enum yang tersimpan.
2. Letakkan model dan kontrak terverifikasi dalam subfolder baru di `androidMain/assets`. Daftarkan pemilihan model, input dan output di `LiteRtPlantClassifier`. Pisahkan praproses bila kontraknya berbeda.
3. Tentukan aturan validasi berdasarkan evaluasi tanaman baru. Tambahkan ilustrasi, petunjuk, cakupan, status eksperimen dan tampilan skor. Pilihan tanaman mengikuti `PlantType.entries`.
4. Uji hash, label, tensor, skor referensi, peringatan, kompatibilitas riwayat, filter dan navigasi sebelum distribusi.

## Instalasi dan menjalankan aplikasi

1. Instal [Android Studio](https://developer.android.com/studio) dan buka direktori proyek yang berisi `settings.gradle.kts` melalui **File → Open**.
2. Pada **Settings → Build, Execution, Deployment → Build Tools → Gradle**, pilih **Gradle JDK 17**. Untuk terminal PowerShell, arahkan `JAVA_HOME` ke JDK 17 dan cek dengan `java -version`.
3. Di SDK Manager pasang Android SDK Platform 35, Build Tools 34.0.0 dan Platform Tools. Biarkan Android Studio mengatur `local.properties` sesuai lokasi SDK komputer ini.
4. Jalankan **Sync Project with Gradle Files**. Sinkronisasi awal mungkin memerlukan internet untuk alat build dan dependensi. Gradle Wrapper sudah disertakan.
5. Pilih modul `composeApp` dan perangkat Android API 24 atau lebih tinggi, kemudian **Run**.

### Unit test, lint dan build APK

Dari terminal PowerShell di root proyek jalankan perintah berikut.

```powershell
.\gradlew.bat :composeApp:testDebugUnitTest
.\gradlew.bat :composeApp:testReleaseUnitTest
.\gradlew.bat :composeApp:lintDebug
.\gradlew.bat :composeApp:assembleDebug
```

Jika semua dependensi sudah tersedia di cache, Gradle juga dapat dijalankan dengan `--offline`.

- APK debug berada di `composeApp/build/outputs/apk/debug/composeApp-debug.apk`.
- Laporan tes berada di `composeApp/build/reports/tests/testDebugUnitTest/index.html`.
- Laporan lint berada di `composeApp/build/reports/lint-results-debug.html`.

## Verifikasi dan batas pengujian

Lihat [audit dan daftar perubahan TaniSehat](docs/PERUBAHAN.md) serta [hasil build terbaru](BUILD_VERIFICATION.md).

Tes JVM mencakup urutan label, buffer RGB sintetis, interpolasi bilinear (toleransi absolut 0,0001 pada sampel uji), skor sehat, riwayat dan navigasi. Kesetaraan Android dengan Colab pada foto yang sama belum diuji. Lihat [catatan verifikasi](BUILD_VERIFICATION.md).

### Checklist manual

Jika memiliki `Contoh_Daun_Jagung_Sehat.jpg` (salinan persis `data/Healthy/Corn_Health (100).jpg`), buka melalui **Jagung → Pilih dari galeri → Periksa sekarang**. Bandingkan keempat skor dari `PlantInference` dengan baris yang sesuai di `prediksi_test.csv` hasil training. Referensi Colab untuk kelas Healthy adalah `0.99992454`. Decoder dan resize dapat menyebabkan selisih. Foto ini berasal dari data uji internal, sehingga gunakan foto lapangan terpisah untuk menguji penggunaan sehari-hari.

- [ ] Uji daun jagung dan padi yang hijau, sakit, kuning, kering dan bercak.
- [ ] Uji objek lain seperti tangan, sandal, botol hijau, rumput, daun tanaman lain dan kendaraan. Catat setiap hasil aktual tanpa mengasumsikan semuanya ditolak.
- [ ] Uji gambar buram, gelap, terang, cahaya dari belakang, resolusi kecil, polos dan rusak.
- [ ] Uji kamera dan galeri, foto ulang, konfirmasi, ganti tanaman, Kembali, ketukan ganda, rotasi, riwayat berperingatan dan mode pesawat.

[Checklist lengkap Fase 1 dan cara pencatatan](BUILD_VERIFICATION.md#checklist-pengujian-manual-fase-1) memisahkan uji perangkat yang masih terbuka dari hasil tes otomatis.

## Roadmap Fase 2 — belum aktif

### Integrasi model validasi objek

Antarmuka `LeafValidator.validate(ValidationImage, PlantType)` menerima piksel dan dimensi gambar tanpa API Android. Implementasi bawaan Fase 1 adalah `HeuristicLeafValidator`. Untuk Fase 2, siapkan `TfliteLeafValidator` di `androidMain` hanya setelah kontrak model tersedia dan terverifikasi.

1. Periksa urutan label calon model. Rancangan awal adalah indeks 0 `corn_leaf`, 1 `rice_leaf`, 2 `other`. Verifikasi ulang ukuran, tipe tensor, kuantisasi, skala, warna dan keluaran terhadap aset aktual.
2. Gunakan preprocessing khusus validator dan ukuran analisis yang sesuai. Sesuaikan ekstraksi piksel validator bila perlu. Pertahankan bitmap dan pipeline kedua model penyakit.
3. Petakan hasil ke `Plausible` dengan jenis tanaman terdeteksi, `Uncertain`, `NonLeaf`, `PlantMismatch` atau `ValidationFailed`. Ketidaksesuaian tanaman dan objek lain menghentikan inferensi penyakit. Jangan mengganti pilihan tanaman secara otomatis.
4. Berikan implementasi melalui parameter `leafValidator` pada konstruksi `ValidationDecisionEngine`. Kelola interpreter baru sesuai siklus pemiliknya dan uji ulang keputusan. Layar serta alur analisis ViewModel dapat digunakan kembali.

```mermaid
flowchart TD
    A[Kamera atau galeri] --> B{Kualitas gambar}
    B -->|Buruk| R[Periksa ulang]
    B -->|Lolos| C[TFLite Leaf Validator]
    C --> D[Corn Leaf]
    C --> E[Rice Leaf]
    C --> F[Other]
    C -->|Ragu atau gagal| R
    F --> R
    D --> G{Sesuai tanaman pilihan?}
    E --> G
    G -->|Tidak| R
    G -->|Jagung| H[Model penyakit jagung]
    G -->|Padi| I[Model penyakit padi]
    H --> J{Evaluasi skor}
    I --> J
    J -->|Meragukan| R
    J -->|Diterima| K[Hasil pemeriksaan]
```

### Pengembangan berikutnya

- Evaluasi lapangan dan kalibrasi ambang per tanaman, kamera dan kondisi cahaya.
- Tambahan jenis tanaman.
- Optimasi ukuran model, penggunaan memori dan latensi berdasarkan pengukuran perangkat.
- Host dan integrasi iOS.

## Atribusi dan referensi

- Jagung memakai [Corn or Maize Leaf Disease Dataset versi 1 di Kaggle](https://www.kaggle.com/datasets/smaranjitghose/corn-or-maize-leaf-disease-dataset/versions/1).
- Padi memakai [A Rice Leaf Disease Image Dataset for Multi-Class Disease Classification, Hasan, Hossain dan Biswas](https://data.mendeley.com/datasets/n8jpkpfz5p/1), DOI `10.17632/n8jpkpfz5p.1`. Metadata menyebut pengubahan ukuran dan pengelompokan gambar untuk pelatihan. Dataset padi dicantumkan dengan lisensi [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- University of Minnesota Extension membahas [karat jagung](https://extension.umn.edu/agriculture/crop-production/corn/common-rust-on-corn), [bercak abu-abu](https://extension.umn.edu/agriculture/crop-production/corn/gray-leaf-spot-on-corn) dan [contoh hawar jagung](https://extension.umn.edu/agriculture/crop-production/corn/northern-corn-leaf-blight).
- Kementerian Pertanian RI menyediakan [Teknologi Budidaya Padi](https://repository.pertanian.go.id/server/api/core/bitstreams/2d1ac370-b093-46c9-9858-776f53b2aaa6/content), [panduan pengendalian tungro](https://repository.pertanian.go.id/server/api/core/bitstreams/514a307d-582e-438b-9a83-43efd196c627/content#page=53) dan [materi blas](https://repository.pertanian.go.id/server/api/core/bitstreams/9f03adf4-585e-4d92-9430-e324e9fb5782/content#page=88).
- Lembar informasi IRRI dan mitra di Rice Knowledge Bank Odisha membahas [hawar bakteri](https://rkb-odisha.in/wp-content/uploads/2024/09/bacterial-blight-english.pdf), [bercak cokelat](https://rkb-odisha.in/wp-content/uploads/2024/09/brown-spot-english.pdf), [blas daun dan leher](https://rkb-odisha.in/wp-content/uploads/2024/09/blast-english.pdf), [lepuh daun](https://rkb-odisha.in/wp-content/uploads/2024/09/leaf-scald-english.pdf), [bercak sempit](https://rkb-odisha.in/wp-content/uploads/2024/09/narrow-brown-spot-english.pdf), [hawar pelepah](https://rkb-odisha.in/wp-content/uploads/2024/09/sheath-blight-english.pdf) dan [tungro](https://rkb-odisha.in/wp-content/uploads/2024/09/tungro-english.pdf).
- Rujukan hama Hispa tersedia dari [Tamil Nadu Agricultural University](https://agritech.tnau.ac.in/expert_system/paddy/cppests_ricehispa.html) dan [Rice Doctor](https://keyserver.lucidcentral.org/key-server/data/0e090d01-0209-460e-810c-0d060708030c/media/Html/Hispa.htm).
