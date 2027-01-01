# JagungSehat — Pemeriksaan jagung dan padi

JagungSehat adalah aplikasi Android untuk membantu petani mencocokkan gejala pada tanaman dengan **13 kondisi jagung dan padi**. Pengguna memilih tanaman dan memotret bagian yang ingin diperiksa. Analisis, panduan dan riwayat tersedia **offline** tanpa akun, server atau API eksternal.

## Latar belakang dan tujuan

Aplikasi ini dikembangkan untuk program kerja KKN di **Desa Sidomukti, Kecamatan Sekampung, Kabupaten Lampung Timur**. Petani, kelompok tani dan pendamping lapangan dapat memakainya untuk mengenali tanda awal, membandingkan beberapa rumpun atau tanaman, serta menyiapkan catatan sebelum berkonsultasi dengan penyuluh.

> Hasil foto adalah dugaan awal. Skor model tidak menunjukkan tingkat keparahan. Periksa kondisi di lahan dan konsultasikan tindakan pengendalian sebelum menggunakan bahan kimia.

## Fitur dan status

| Fitur | Implementasi Android |
|---|---|
| Beranda | Pilihan Jagung atau Padi, petunjuk foto, akses ke katalog tanaman aktif |
| Kamera dan galeri | Kamera sistem melalui FileProvider dan pemilih foto Android, koreksi EXIF dan pratinjau |
| Kualitas gambar | Pemeriksaan lokal, penolakan gambar kosong dan peringatan yang bisa dikonfirmasi. Parameter masih eksperimental |
| Inferensi | Dua model LiteRT terbundel. Padi berstatus eksperimental menurut metadata |
| Hasil | Jenis tanaman, kategori, bagian tanaman, langkah pertama dan skor. Hasil meragukan diarahkan ke foto ulang |
| Riwayat | Filter Semua, Jagung dan Padi, rincian serta konfirmasi hapus semua |
| Panduan | 3 kartu jagung, 10 kartu padi, pencarian nama pada padi dan detail offline |
| iOS | Target framework opsional. Aplikasi dan integrasi perangkat belum tersedia |

Status implementasi dibedakan dari hasil uji perangkat di [catatan verifikasi](BUILD_VERIFICATION.md).

## Panduan pemakaian

1. Pilih tanaman di **Beranda**. Mengganti tanaman membersihkan foto dan hasil yang sedang dibuka. Pemilih dikunci saat pemrosesan.
2. Buka kamera atau pilih foto dari galeri. Gunakan cahaya merata dan pastikan fokus tajam. Untuk jagung, sertakan bercak dan bagian daun di sekelilingnya. Untuk padi, foto daun, pelepah bawah atau leher malai sesuai gejala.
3. Di pratinjau, periksa nama tanaman dan pesan kualitas. Foto dapat diganti atau dibatalkan. Tekan **Analisis Foto Jagung** atau **Analisis Foto Padi**. Utamakan foto ulang bila ada peringatan.
4. Baca dugaan dan langkah pertama. Buka panduan terkait untuk mencocokkan ciri di lapangan. Jagung menampilkan semua skor. Padi memperlihatkan tiga skor tertinggi dan tombol **Lihat semua 10 skor**.
5. Gunakan **Riwayat** untuk meninjau pemeriksaan. Di **Panduan**, pilih tanaman dan buka kartu tanpa memotret. Pilihan di sini terpisah dari Beranda. Tombol Kembali menutup detail terlebih dahulu.

```mermaid
flowchart TD
    A[Pilih tanaman] --> B[Kamera atau galeri]
    B --> C{Foto terbaca?}
    C -->|Tidak| B
    C -->|Ya| D[Pratinjau]
    D --> E{Pemeriksaan kualitas}
    E -->|Kosong atau hampir seluruhnya hitam atau putih| B
    E -->|Peringatan| F{Tetap analisis?}
    F -->|Tidak| B
    F -->|Ya| G[Inferensi model terpilih]
    E -->|Cukup dan pengguna menekan Analisis| G
    G --> H{Evaluasi skor}
    H -->|Meragukan| I[Anjuran foto ulang]
    H -->|Ada dugaan| J[Informasi kondisi]
    J --> K[Langkah pertama dan panduan]
    I --> L[Riwayat lokal]
    K --> L
    I --> B
```

Pemeriksaan kualitas berjalan segera setelah foto dibaca. Inferensi menunggu tindakan pengguna. Aplikasi mencoba mencatat hasil saat menyiapkan tampilan, termasuk hasil meragukan. Membuka panduan tidak diperlukan untuk menyimpan hasil.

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
        Quality[Aturan kualitas piksel]
        Policy[Prediksi dan aturan skor]
        UI --> Catalog
        UI --> Policy
    end
    subgraph Android [androidMain]
        Host[MainActivity] --> VM[CornViewModel]
        Host --> UI
        VM --> Read[AndroidImageReader]
        Read --> Check[ImageQualityAnalyzer]
        Check --> Quality
        VM --> Lite[LiteRtCornClassifier]
        Lite --> Models[Aset jagung atau padi]
        Lite --> Policy
        VM --> Store[LocalHistoryRepository]
        Store --> Prefs[SharedPreferences]
    end
    VM -->|StateFlow| UI
    UI -->|Aksi| VM
```

### Struktur folder

```text
KKN-Corn-Disease/
├── README.md
├── BUILD_VERIFICATION.md
├── gradle/                         # Katalog versi dan wrapper
├── gradlew, gradlew.bat
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── model-info/                     # Hash aktif dan arsip evaluasi awal
│   └── advanced_resume/            # Laporan ekspor jagung yang cocok
├── ml/rice/                        # Dokumentasi dan skrip audit data terpisah
└── composeApp/
    ├── build.gradle.kts
    └── src/
        ├── commonMain/kotlin/id/kkn/corndisease/shared/
        │   ├── CornApp.kt
        │   ├── ScanUiState.kt, NavigationState.kt
        │   ├── Prediction.kt, DiseaseInformation.kt
        │   └── ImageQuality.kt
        ├── commonTest/             # Prediksi, katalog, navigasi dan piksel
        ├── androidUnitTest/        # Kontrak aset lokal
        └── androidMain/
            ├── AndroidManifest.xml, res/
            ├── assets/
            │   ├── corn/           # corn_disease.tflite, labels.txt
            │   └── rice/           # model.tflite, labels.txt, metadata.json
            └── kotlin/id/kkn/corndisease/
                ├── MainActivity.kt, CornViewModel.kt
                ├── AndroidImageReader.kt, ImageQualityAnalyzer.kt
                └── LiteRtCornClassifier.kt, LocalHistoryRepository.kt
```

`commonMain` memuat UI, state navigasi, kontrak penyimpanan dan logika yang bisa diuji tanpa Android. `androidMain` menangani Activity Result, FileProvider, Bitmap, penyimpanan dan interpreter. Di macOS, opsi `-PenableIos=true` mengaktifkan target framework iOS. Host, input foto, penyimpanan dan runtime iOS masih perlu dikembangkan.

## Model dan kelas

| Tanaman | Indeks | Identifier dalam labels.txt | Kondisi | Kategori |
|---|---:|---|---|---|
| Jagung | 0 | `karat_daun` | Karat Daun | Penyakit |
| Jagung | 1 | `bercak_daun_abu_abu` | Bercak Daun Abu-Abu | Penyakit |
| Jagung | 2 | `hawar_daun` | Hawar Daun | Penyakit |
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

MobileNetV3-Small membandingkan **tiga penyakit**. Belum ada kelas jagung sehat. SHA-256 model aktif cocok dengan aset dalam direktori ekspor lokal `corn_results_advanced_resume`. Pada set uji ekspor itu, **156 dari 170** citra benar (20 + 54 + 82 pada diagonal matriks), akurasi **91,76%** dan macro F1 **91,29%**. Angka ini berlaku untuk evaluasi dataset tersebut. Performa di kebun dan kesetaraan hasil runtime Android belum diukur di sini.

Bukti tersedia dalam [metrik](model-info/advanced_resume/metrics.csv), [matriks kebingungan](model-info/advanced_resume/confusion_matrix.csv) dan [perbandingan validasi](model-info/advanced_resume/validation_comparison.csv). Berkas CSV langsung di `model-info/` adalah arsip ekspor lama dengan hash `2b04236346a612c0ce8a50e2d0674cf949efe12f9b8bafa3669e4114e09fc981`. Angka 85,88% dari arsip itu tidak berlaku untuk model aktif.

### Padi

Model [padi](ml/rice/README.md) mencakup **8 penyakit, 1 hama dan 1 kelas sehat**. Identitas tanaman, parameter masukan, daftar label, keluaran dan checksum diperiksa terhadap [metadata](composeApp/src/androidMain/assets/rice/metadata.json). Belum ditemukan laporan uji independen yang cocok untuk menyatakan akurasi atau F1 padi.

### Kontrak tensor dan inferensi

| Tanaman | Masukan FLOAT32 | Keluaran FLOAT32 | Aset relatif terhadap androidMain/assets |
|---|---|---|---|
| Jagung | `[1,224,224,3]` | `[1,3]` | `corn/corn_disease.tflite` |
| Padi | `[1,224,224,3]` | `[1,10]` | `rice/model.tflite` |

1. `AndroidImageReader` membaca ukuran, melakukan subsampling untuk membatasi sisi panjang sekitar 1600 piksel dan menerapkan orientasi EXIF pada `Dispatchers.IO`.
2. Pemeriksa kualitas memakai gambar kecil terpisah. Foto untuk inferensi tetap menggunakan jalur yang sama.
3. Classifier memuat aset melalui pemetaan memori dan mencocokkan urutan label serta bentuk dan tipe tensor. Interpreter dipakai kembali selama model aktif sama, lalu ditutup saat berganti model atau ViewModel dilepas.
4. Resize bilinear dengan pusat setengah piksel meregangkan gambar ke 224 × 224. Kanal **RGB float32 0–255** ditulis berurutan. Normalisasi sudah internal. Jangan membagi 255 atau menerapkan softmax kedua.
5. Inferensi berjalan pada `Dispatchers.Default`. Keluaran softmax asli tetap dalam urutan aset. Hanya daftar untuk tampilan yang diurutkan. Jumlah, label, angka tak hingga, NaN, rentang dan jumlah probabilitas diperiksa.

[SHA-256 kedua aset aktif](model-info/SHA256.txt) juga diuji dari modul Android.

## Pemeriksaan kualitas gambar

`ImageQualityAnalyzer` mengambil piksel dari thumbnail dengan sisi terpanjang 192 piksel, mempertahankan rasio dan tidak memperbesar gambar kecil. Komputasi berjalan di luar UI. Thumbnail terpisah dilepas setelah dibaca. Jika Android mengembalikan bitmap sumber yang sama, sumber tetap dipertahankan.

Parameter awal di [ImageValidationPolicy](composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ImageQuality.kt) dipilih untuk menandai kasus ekstrem dan memberi kesempatan pengguna meninjau foto yang masih memiliki detail. Nilai ini belum dikalibrasi di lahan.

| Sinyal | Nilai awal | Alasan dan tindakan |
|---|---|---|
| Dekode dan ukuran | Gagal dibaca atau salah satu sisi thumbnail < 3 piksel | Tidak cukup data untuk lingkungan 3 × 3. Hentikan analisis |
| Hitam atau putih | ≥ 98% piksel dengan luminans ≤ 10 atau ≥ 245, dihitung terpisah | Hampir seluruh bidang kehilangan informasi di salah satu ujung rentang. Hentikan analisis |
| Hampir seragam | Varians luminans < 9 **dan** varians Laplacian < 12 | Perubahan intensitas dan detail tepi sama-sama rendah. Hentikan analisis |
| Cahaya | Rata-rata < 38 atau > 220 | Foto mungkin terlalu gelap atau terang. Minta konfirmasi bila detail masih tersedia |
| Ketajaman | Varians Laplacian empat tetangga < 12, atau < 40 untuk detail lemah | Tepi pada thumbnail kurang jelas. Sarankan pengambilan ulang |
| Warna | Lebih dari 55% piksel memiliki kanal biru > nilai terbesar merah atau hijau + 24 | Peringatan tambahan untuk dominasi biru. Warna sendiri tidak memblokir foto |

Luminans dihitung dengan pendekatan bilangan bulat `(77R + 150G + 29B) / 256`. Ambang gelap dan terang memprioritaskan ujung rentang 8 bit. Foto kuning, cokelat, abu-abu, daun kering, pelepah dan malai tidak diwajibkan memiliki persentase hijau tertentu. Pada peringatan, pengguna bisa mengambil foto ulang, memilih dari galeri atau tetap menganalisis.

**Belum ada model validasi objek.** Pola bertekstur, meja, kain dan objek lain tetap dapat lolos. Foto tanaman yang sah juga bisa mendapat peringatan. Uji berikutnya perlu mencakup foto nyata dari berbagai ponsel, bagian tanaman, cuaca dan jarak, lalu mengukur frekuensi salah tolak serta foto buruk yang lolos secara terpisah.

## Keputusan tampilan hasil

- **Jagung** memakai heuristik lama. Skor tertinggi di bawah 60% menghasilkan status meragukan.
- **Padi** membandingkan skor pertama dengan dua kali skor merata (`2/N`, yaitu 20% untuk 10 kelas). Jika skor pertama ≤ 20% atau selisih dua skor teratas < 5 poin persentase, hasil dianggap meragukan. Ini mencakup skor seri dan distribusi merata. Pertimbangan awalnya adalah menghindari pilihan yang dekat dengan peluang seragam atau pesaing terdekat. Batas ini perlu evaluasi independen.
- **Hasil meragukan** menyimpan skor apa adanya tanpa menetapkan kondisi untuk penanganan. Pengguna diarahkan mengambil foto ulang. Skor yang tinggi tetap dapat salah, khususnya untuk objek di luar kelas model.

## Informasi dan perawatan tanaman

[Katalog lokal](composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/DiseaseInformation.kt) dipakai bersama oleh hasil, riwayat dan panduan. Setiap entri memuat bagian yang diperiksa, penjelasan, ciri, pemeriksaan lapangan, langkah awal, perawatan, pencegahan, kapan perlu penyuluh dan rujukan. Nama ilmiah yang dicantumkan merujuk penyebab dalam literatur. Label hawar jagung bersifat umum.

Untuk **Padi Sehat**, tampilan hanya menyampaikan bagian pada foto tampak sehat dan memberi panduan perawatan. Satu foto tidak mewakili seluruh tanaman atau sawah. Menguning, layu dan mengering juga dapat berasal dari kekurangan air atau gangguan hara. **Kekeringan belum termasuk kelas prediksi.**

## Penyimpanan, privasi dan penggunaan offline

- Model, label dan informasi perawatan ada di perangkat. Aplikasi tidak memerlukan izin internet. Gunakan foto yang tersedia secara lokal saat tanpa jaringan. Membuka situs referensi melalui browser terpisah memerlukan koneksi.
- Kamera sistem menulis file sementara di cache melalui FileProvider. File dihapus setelah dibaca atau dibatalkan. Pemilih foto memberi akses ke gambar pilihan. Riwayat tidak menyalin foto asli.
- `LocalHistoryRepository` menyimpan JSON di SharedPreferences `corn_history`, kunci `records`. Maksimal **100 hasil terbaru gabungan**. Nama enum lama dipertahankan dan rekaman tanpa tanaman dibaca sebagai jagung. Rincian menggunakan tanaman dan skor rekaman, lalu menerapkan aturan tampilan saat ini.
- Hapus semua memerlukan konfirmasi dan berlaku untuk **kedua tanaman** walaupun filter aktif. Foto pratinjau berada di memori dan dapat hilang bila proses Android dihentikan.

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
.\gradlew.bat :composeApp:lintDebug
.\gradlew.bat :composeApp:assembleDebug
```

Jika semua dependensi sudah tersedia di cache, Gradle juga dapat dijalankan dengan `--offline`.

- APK debug berada di `composeApp/build/outputs/apk/debug/composeApp-debug.apk`.
- Laporan tes berada di `composeApp/build/reports/tests/testDebugUnitTest/index.html`.
- Laporan lint berada di `composeApp/build/reports/lint-results-debug.html`.

## Verifikasi dan batas pengujian

Pada 1 Januari 2027, **24 dari 24 unit test lulus**, APK debug berhasil dibangun dengan LiteRT asli dan lint mencatat 0 error serta 38 peringatan. Aset di APK identik dengan aset sumber. Pengujian piksel memakai pola sintetis. Tes navigasi memeriksa transisi state dan serialisasi. Tidak ada perangkat aktif di ADB saat pemeriksaan. Kamera, galeri, inferensi Android, rotasi, keterbacaan dan mode pesawat belum diuji langsung pada sesi ini. Lihat [rincian dan skenario uji perangkat](BUILD_VERIFICATION.md).

## Roadmap

- Evaluasi lapangan dan kalibrasi ambang per tanaman, kamera dan kondisi cahaya.
- Model validasi objek dan klasifikasi dua tahap (*two-stage classification*).
- Kelas jagung sehat dan tambahan jenis tanaman.
- Optimasi ukuran model, penggunaan memori dan latensi berdasarkan pengukuran perangkat.
- Host dan integrasi iOS.

## Atribusi dan referensi

- Jagung memakai [Corn Diseases v2 (No tile), Corn Disease 7](https://universe.roboflow.com/corn-disease-7/corn-diseases-oxojk/dataset/2). [Catatan sumber ekspor](model-info/advanced_resume/SOURCE.txt) mendokumentasikan pemilihan anotasi, pelabelan gambar utuh, resize, pembagian kelompok, fine-tuning dan pemilihan model.
- Padi memakai [A Rice Leaf Disease Image Dataset for Multi-Class Disease Classification, Hasan, Hossain dan Biswas](https://data.mendeley.com/datasets/n8jpkpfz5p/1), DOI `10.17632/n8jpkpfz5p.1`. Metadata menyebut pengubahan ukuran dan pengelompokan gambar untuk pelatihan. Kedua dataset dicantumkan dengan lisensi [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- University of Minnesota Extension membahas [karat jagung](https://extension.umn.edu/agriculture/crop-production/corn/common-rust-on-corn), [bercak abu-abu](https://extension.umn.edu/agriculture/crop-production/corn/gray-leaf-spot-on-corn) dan [contoh hawar jagung](https://extension.umn.edu/agriculture/crop-production/corn/northern-corn-leaf-blight).
- Kementerian Pertanian RI menyediakan [Teknologi Budidaya Padi](https://repository.pertanian.go.id/server/api/core/bitstreams/2d1ac370-b093-46c9-9858-776f53b2aaa6/content), [panduan pengendalian tungro](https://repository.pertanian.go.id/server/api/core/bitstreams/514a307d-582e-438b-9a83-43efd196c627/content#page=53) dan [materi blas](https://repository.pertanian.go.id/server/api/core/bitstreams/9f03adf4-585e-4d92-9430-e324e9fb5782/content#page=88).
- Lembar informasi IRRI dan mitra di Rice Knowledge Bank Odisha membahas [hawar bakteri](https://rkb-odisha.in/wp-content/uploads/2024/09/bacterial-blight-english.pdf), [bercak cokelat](https://rkb-odisha.in/wp-content/uploads/2024/09/brown-spot-english.pdf), [blas daun dan leher](https://rkb-odisha.in/wp-content/uploads/2024/09/blast-english.pdf), [lepuh daun](https://rkb-odisha.in/wp-content/uploads/2024/09/leaf-scald-english.pdf), [bercak sempit](https://rkb-odisha.in/wp-content/uploads/2024/09/narrow-brown-spot-english.pdf), [hawar pelepah](https://rkb-odisha.in/wp-content/uploads/2024/09/sheath-blight-english.pdf) dan [tungro](https://rkb-odisha.in/wp-content/uploads/2024/09/tungro-english.pdf).
- Rujukan hama Hispa tersedia dari [Tamil Nadu Agricultural University](https://agritech.tnau.ac.in/expert_system/paddy/cppests_ricehispa.html) dan [Rice Doctor](https://keyserver.lucidcentral.org/key-server/data/0e090d01-0209-460e-810c-0d060708030c/media/Html/Hispa.htm).
