# Verifikasi TaniSehat untuk Android

## TaniSehat · 2 Januari 2027

Verifikasi PowerShell dengan Gradle Wrapper, JDK 17, cache dependensi lokal dan repositori lokal melalui init script di .gradle. Opsi `--offline` dan kompilasi Kotlin dalam proses Gradle dipakai untuk keempat task. Konfigurasi lokal ini tidak diperlukan pada instalasi Gradle biasa dengan akses repositori. Lihat [audit dan daftar berkas](docs/PERUBAHAN.md).

| Pemeriksaan | Hasil |
|---|---|
| `:composeApp:tasks --all` | Berhasil |
| `:composeApp:testDebugUnitTest` | 66 lulus, 0 gagal, 0 dilewati |
| `:composeApp:testReleaseUnitTest` | 66 lulus, 0 gagal, 0 dilewati |
| `:composeApp:lintDebug` | 0 error, 38 peringatan versi dan aturan pencadangan |
| `:composeApp:assembleDebug` | Berhasil, `composeApp/build/outputs/apk/debug/composeApp-debug.apk` |
| Manifest gabungan debug dan release | MainActivity di id.kkn.tanisehat, paket instalasi id.kkn.corndisease, authority id.kkn.corndisease.files, tanpa izin internet |
| APK debug | aapt membaca label TaniSehat dan activity baru. Lima aset ML identik dengan sumber. Logo dan sembilan ilustrasi Compose tersedia. |

Kedua varian menjalankan kumpulan yang sama. AssetContractTest 3, CatalogNavigationTest 4, HeuristicLeafValidatorTest 9, ImageQualityTest 10, PredictionTest 15, PredictionValidatorTest 12 dan ValidationDecisionEngineTest 13. Uji baru mencakup JSON jagung tiga kelas, penambahan hasil padi dan pencegahan duplikasi. Uji JVM ini tidak menjalankan SharedPreferences pada perangkat.

| Model | SHA-256 yang sama sebelum perubahan, sesudah perubahan dan dalam APK |
|---|---|
| Jagung | `619c50e3fe976dc1ee6c8ff5d88c4df07fdc65d56372c56800d1662d1bc00d41` |
| Padi | `2c2915d50a2b9e20a0a8e0d43c66739d4a85e2d2192ad6799558977aefd3e7b4` |

ADB dan daftar profil emulator kosong. Belum ada pengujian pembaruan, riwayat pada perangkat, launcher, splash, kamera, galeri, inferensi nyata, mode pesawat, TalkBack atau tangkapan layar. Matriks lebar 320, 360, 393 dan 411 dp dengan skala font 1,0, 1,3, 1,5 dan 2,0 juga belum diverifikasi secara visual.

## Hasil Fase 1 (arsip sebelum rebranding)

Pemeriksaan di PowerShell pada 2 Januari 2027 dengan JDK 17, Gradle 8.10.2 dan LiteRT 1.4.1.

| Task atau pemeriksaan | Hasil |
|---|---|
| `:composeApp:tasks --all` | Tersedia tes unit debug dan release. Tidak ada task mandiri commonTest, allTests, ktlint atau detekt |
| `:composeApp:testDebugUnitTest` | 63 lulus, 0 gagal, 0 dilewati |
| `:composeApp:testReleaseUnitTest` | 63 lulus, 0 gagal, 0 dilewati. Kumpulan tes sama dengan debug |
| `:composeApp:assembleDebug` | APK debug berhasil dibuat |
| `:composeApp:lintDebug` | 0 error dan 38 peringatan terkait versi target, plugin, dependensi dan aturan pencadangan |
| Model dan label | Aset APK cocok dengan sumber. Model dan label jagung cocok dengan ZIP. Aset padi tetap sama |
| Manifest | Flag debuggable hanya di debug. Tidak ada izin internet di kedua varian |
| Perangkat | Daftar perangkat ADB dan profil emulator kosong. Kamera, galeri, Logcat aktual, inferensi Android dan mode pesawat belum diuji langsung |

Gradle mencatat pemakaian fitur lama menuju Gradle 9. Versi dan konfigurasi proyek tidak diubah.

| Tes per varian | Jumlah |
|---|---:|
| AssetContractTest | 2 |
| CatalogNavigationTest | 4 |
| ImageQualityTest | 10 |
| HeuristicLeafValidatorTest | 9 |
| PredictionTest | 11 |
| PredictionValidatorTest | 12 |
| ValidationDecisionEngineTest | 12 |

Tes alur menggunakan classifier pengganti di JVM dan membandingkan keputusan dengan panggilan penyimpanan yang tercatat. Operasi SharedPreferences pada Android belum diuji langsung.

Tes piksel sintetis menguji rumus dan prioritas pesan. Tes state memeriksa perpindahan status dan aturan penyimpanan. Keduanya belum mengukur keandalan terhadap foto nyata, waktu di ponsel atau kemudahan penggunaan antarmuka.

### Cara mengulang verifikasi

Jalankan di PowerShell dari direktori proyek dengan JDK 17 dan SDK sesuai [panduan instalasi](README.md#instalasi-dan-menjalankan-aplikasi).

```powershell
.\gradlew.bat :composeApp:testDebugUnitTest
.\gradlew.bat :composeApp:testReleaseUnitTest
.\gradlew.bat :composeApp:assembleDebug
.\gradlew.bat :composeApp:lintDebug
```

Periksa laporan di `composeApp/build/reports/tests/testDebugUnitTest/index.html` dan `composeApp/build/reports/lint-results-debug.html`. APK debug berada di `composeApp/build/outputs/apk/debug/composeApp-debug.apk`.

### Catatan historis sebelum Fase 1

Pemeriksaan lokal pada 2 Januari 2027 mencatat 24/24 tes lulus, APK debug berhasil dibuat dan lint menemukan 0 error serta 38 peringatan. Aset model dalam APK saat itu identik dengan sumber dan tersimpan tanpa kompresi. Tidak ada pengujian perangkat atau pengukuran lapangan pada pemeriksaan terdahulu.

## Integritas model

Kedua model TFL3 menggunakan masukan FLOAT32 `[1,224,224,3]`. Keluaran FLOAT32 jagung `[1,4]` dan padi `[1,10]` dihasilkan operator softmax (kode 25). Cocokkan nilai SHA-256 sumber dan kedua entri model dalam APK dengan acuan berikut.

```text
619c50e3fe976dc1ee6c8ff5d88c4df07fdc65d56372c56800d1662d1bc00d41  composeApp/src/androidMain/assets/corn/corn_disease.tflite
2c2915d50a2b9e20a0a8e0d43c66739d4a85e2d2192ad6799558977aefd3e7b4  composeApp/src/androidMain/assets/rice/model.tflite
```

Untuk memeriksa ulang dari direktori proyek gunakan PowerShell.

```powershell
Get-FileHash -Algorithm SHA256 composeApp/src/androidMain/assets/*/*.tflite |
    Format-List Path, Hash
```

Hash jagung cocok dengan `corn_4kelas_float32.tflite` di ZIP pelatihan. Lihat [laporan internal](model-info/corn_4kelas/laporan_klasifikasi.csv). Untuk padi, hash cocok dengan metadata dan belum ada metrik uji independen yang dapat dikonfirmasi.

## Checklist pengujian manual Fase 1

Semua kotak kosong di bawah masih perlu diuji di perangkat. Gunakan instalasi uji dan foto lokal. Catat pilihan tanaman, isi foto yang sebenarnya dan kelayakan teknis foto **sebelum** melihat hasil aplikasi. Sertakan beberapa kamera, jarak pemotretan dan kondisi cahaya. Ulangi dengan pilihan Jagung dan Padi. Bedakan hasil peringatan sebelum dan sesudah pengguna mengizinkan pemeriksaan.

### A. Foto tanaman yang sesuai

- [ ] Jagung berdaun hijau, berpenyakit, menguning dan kering. Periksa hasil Daun Sehat, perawatan rutin dan riwayat tiga kelas lama.
- [ ] Padi berdaun hijau, berpenyakit dan menguning. Bandingkan foto helai daun, pelepah dan leher malai.
- [ ] Daun dengan bercak cokelat, bagian putih atau sedikit warna hijau. Uji foto jarak dekat dan foto dengan latar lebar.
- [ ] Periksa apakah ada foto relevan yang ditolak, hanya mendapat peringatan atau menghasilkan prediksi meragukan. Bedakan masalah kualitas dari kesalahan klasifikasi penyakit.

### B. Foto di luar cakupan

- [ ] Tangan dan wajah dengan izin pemilik foto.
- [ ] Sandal, botol hijau, dinding putih, lantai, meja kayu dan kendaraan.
- [ ] Rumput, daun mangga, daun pisang dan tanah.
- [ ] Foto daun jagung saat Padi dipilih dan sebaliknya. Catat terpisah sebagai salah pilih tanaman.

Fase 1 belum dapat memastikan jenis objek. Catat juga objek asing yang diterima dengan skor tinggi. Untuk foto yang memunculkan peringatan, uji pembatalan dan **Tetap Periksa** sebagai percobaan terpisah.

### C. Kualitas dan integritas foto

- [ ] Bandingkan foto fokus dengan versi sangat buram dari objek yang sama.
- [ ] Uji foto terlalu gelap, terlalu terang dan disinari dari belakang. Bandingkan dengan daun hijau gelap serta daun yang hanya memiliki sedikit pantulan.
- [ ] Uji resolusi kecil di bawah, tepat pada dan di atas batas sisi terpendek sumber. Sertakan foto besar dengan rotasi EXIF. Cocokkan ukuran asli dan ukuran analisis di Logcat.
- [ ] Uji foto kosong, hitam, putih, abu-abu polos dan berkontras rendah. Pastikan hanya satu pesan prioritas tampil.
- [ ] Uji berkas gambar rusak atau kosong bila pemilih gambar mengizinkannya. Bedakan penolakan oleh sistem Android dan kegagalan pembacaan oleh aplikasi.
- [ ] Pada penolakan kualitas dan kegagalan dekode, pastikan tidak ada opsi **Tetap Periksa**, inferensi penyakit atau entri riwayat baru.

### D. Alur aplikasi

- [ ] Coba kamera dan galeri, batalkan keduanya, lalu uji kamera tidak tersedia. Periksa pembersihan file kamera sementara.
- [ ] Gunakan **Ambil Foto Ulang** dan **Pilih Foto Lain**. Pastikan pratinjau, pesan dan hasil mengikuti gambar baru.
- [ ] Tutup peringatan tanpa mengonfirmasi. Pastikan tidak ada analisis otomatis atau riwayat baru. Pilih **Tetap Periksa** pada percobaan berikutnya. Cek bahwa foto sama diproses sekali dan peringatan kesesuaian tetap muncul di hasil yang diterima.
- [ ] Ganti tanaman dan periksa apakah gambar lama sudah hilang. Tekan Kembali saat analisis dan pastikan hasil lama tidak muncul pada pemeriksaan berikutnya.
- [ ] Tekan tombol analisis berulang, putar perangkat saat memilih foto, pratinjau, dialog, analisis dan hasil. Periksa agar dialog tidak berulang dan satu pemeriksaan tidak memicu inferensi atau penyimpanan ganda.
- [ ] Periksa tampilan pada layar kecil, mode lanskap dan font besar. Pastikan deskripsi terbaca dan semua tombol dapat dijangkau.
- [ ] Bandingkan skor untuk gambar identik dengan data referensi bila tersedia. Periksa tampilan 3 dan 10 skor, Padi Sehat dan Hispa. Hasil meragukan tidak boleh menampilkan diagnosis utama, penanganan spesifik atau entri baru.
- [ ] Buka Riwayat setelah aplikasi dimulai ulang. Cocokkan status hasil dengan dan tanpa peringatan, termasuk peringatan kesesuaian foto. Uji filter, posisi gulir, rekaman versi lama, batas 100 hasil dan pembatalan dialog hapus semua.
- [ ] Buka katalog 3 dan 10 kartu, pencarian dan detail. Pastikan pindah tab dan Kembali mempertahankan tanaman di Beranda.
- [ ] Aktifkan mode pesawat di perangkat uji, lalu ulangi pemeriksaan kamera dan galeri dengan foto lokal. Buka ulang panduan dan riwayat.

## Pencatatan dan kalibrasi

1. Jalankan varian **debug** di Android Studio. Buka **Logcat**, pilih perangkat uji dan masukkan filter berikut.

   ```text
   package:id.kkn.corndisease (tag:ImageQuality | tag:LeafValidation | tag:PredictionValidation)
   ```

2. Cocokkan setiap percobaan dengan waktu dan urutan log. Catat ukuran sumber dan analisis, kecerahan, kontras, ketajaman, proporsi warna, kepadatan tepi, skor dua kelas teratas, margin, entropi ternormalisasi, keputusan, alasan dan durasi tiap tahap yang dijalankan. Tahap yang dilewati dicatat sebagai **tidak dijalankan**, tanpa mengisi durasi nol.
3. Gunakan kode anonim untuk setiap foto uji. Pisahkan laporan antarversi konfigurasi, tipe ponsel, tanaman, kamera atau galeri serta pemanggilan model pertama atau berikutnya. Jangan menyalin foto, URI, lokasi GPS, nama pengguna atau path pribadi ke laporan. Saat menguji varian rilis, pastikan log validasi tidak muncul.

### Lembar pencatatan kosong

Satu baris mewakili satu percobaan. Tandai objek yang benar, kondisi kualitas dan pilihan pengguna secara terpisah agar hasil yang diterima setelah **Tetap Periksa** dapat ditelusuri.

| Kode uji | Perangkat dan konfigurasi | Sumber dan tanaman | Objek aktual dan kelayakan | Kualitas dan alasan | Peringatan dan tindakan | Keputusan akhir | Entri baru | Durasi tiap tahap (ms) |
|---|---|---|---|---|---|---|---|---|
| — | — | — | — | — | — | — | — | — |

### Ringkasan per kelompok uji

Untuk pengukuran salah terima dan salah tolak, gunakan percobaan dengan foto yang secara manual dinilai layak, proses tidak dibatalkan dan tidak ada kegagalan teknis. Laporkan pembatalan dan kegagalan teknis tersendiri. Hitung persentase sebagai pembilang dibagi penyebut dikali 100. Tulis **belum tersedia** bila penyebut nol.

| Metrik | Cara menghitung |
|---|---|
| Salah terima (*false acceptance*) | Foto di luar cakupan yang berakhir `ACCEPTED` atau `ACCEPTED_WITH_WARNING` dibagi seluruh foto di luar cakupan yang diuji. Pisahkan penerimaan langsung dan setelah konfirmasi. |
| Salah tolak (*false rejection*) | Foto tanaman yang sesuai dan layak tetapi ditolak sebelum inferensi dibagi seluruh foto tanaman yang sesuai dan layak. Laporkan hasil meragukan setelah inferensi secara terpisah. |
| Peringatan visual | Jumlah pemeriksaan yang menampilkan peringatan karakteristik daun, jumlah yang dikonfirmasi, dan jumlah yang dibatalkan atau diganti. |
| Hasil meragukan | Jumlah `UNCERTAIN` dibagi jumlah inferensi yang mengembalikan distribusi skor valid. |
| Waktu proses | Catat jumlah sampel serta median dan persentil ke-95 per tahap dalam milidetik. Pisahkan pemuatan awal dan pemakaian ulang model. Keluarkan waktu pengguna memilih tindakan. |

Saat mengubah ambang, bandingkan konfigurasi lama dan baru dengan kumpulan foto yang sama. Sisihkan foto lain untuk memeriksa ulang hasil kalibrasi. Tinjau bersama frekuensi salah terima, salah tolak dan peringatan pada daun sakit sebelum memilih konfigurasi.
