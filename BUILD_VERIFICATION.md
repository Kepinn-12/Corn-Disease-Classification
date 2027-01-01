# Verifikasi JagungSehat untuk Android

Pemeriksaan lokal pada **1 Januari 2027**, branch `kevin-integrated`, menggunakan PowerShell, JDK 17, Gradle Wrapper 8.10.2, AGP 8.5.2, Kotlin 2.0.21 dan LiteRT 1.4.1. SDK dan konfigurasi dependensi dipertahankan.

## Hasil aktual

| Pemeriksaan | Hasil |
|---|---|
| `.\gradlew.bat :composeApp:testDebugUnitTest` | Lulus 24/24, tidak ada tes yang dilewati |
| `.\gradlew.bat :composeApp:assembleDebug` | Berhasil menghasilkan `composeApp/build/outputs/apk/debug/composeApp-debug.apk` dengan pustaka JNI LiteRT asli |
| `.\gradlew.bat :composeApp:lintDebug` | Lulus dengan 0 error dan 38 peringatan terkait versi target, plugin, dependensi dan aturan pencadangan |
| ktlint dan detekt | Tidak dikonfigurasi |
| Aset APK | Kedua model tersimpan tanpa kompresi. Semua file model, label dan metadata identik byte demi byte dengan sumber |
| Kontrak biner | Kedua FlatBuffer TFL3 memiliki masukan FLOAT32 `[1,224,224,3]`. Keluaran FLOAT32 jagung `[1,3]` dan padi `[1,10]`. Operator penghasil keluaran berkode 25 (softmax) |
| Preprocessing | Isi fungsi `rgbFloatBuffer` beserta konstanta ukuran dan urutan RGB sama dengan versi Git awal |
| ADB dan emulator | Daftar perangkat dan profil AVD kosong. Uji langsung Android belum dilakukan |
| Inferensi tambahan pada komputer | Runtime Python tidak tersedia. Unduhan runtime uji terisolasi gagal karena akses jaringan ditolak. Tidak ada hasil inferensi yang dilaporkan dari komputer |
| Foto nyata dan evaluasi lapangan | Belum dilakukan pada sesi ini |
| iOS | Belum diimplementasikan atau diuji |

Lint awal melaporkan atribut `windowLightNavigationBar` memerlukan API 27. Atribut kini dibatasi ke resource `values-v27`. Perangkat API 24–26 memakai tema dasar. Gradle juga memberi peringatan fitur lama menuju Gradle 9.

## Cakupan tes otomatis

| Kelompok | Jumlah | Cakupan |
|---|---:|---|
| PredictionTest | 11 | Kelas, ranking, skor asli, seri, selisih kecil, distribusi merata, masukan tidak valid dan deserialisasi riwayat lama |
| CatalogNavigationTest | 4 | Kelengkapan 13 kondisi dan sumber, kategori, perubahan tanaman, filter, pemulihan state, buka detail dan Kembali |
| ImageQualityTest | 7 | Pola hitam, putih, polos, gradasi, gelap, terang, warna dan tekstur sintetis, peringatan dan pemblokiran |
| AssetContractTest | 2 | Urutan label aset aktual, metadata padi, parameter preprocessing dan hash kedua model |

Pengujian state tidak menjalankan UI Compose pada perangkat. Pola sintetis menguji rumus, termasuk contoh objek berpola yang tetap lolos. Belum tersedia pengukuran salah tolak, salah terima, latensi atau ketepatan terhadap foto lapangan.

## Integritas model

Nilai SHA-256 sebelum implementasi, setelah implementasi dan di APK identik.

```text
90a5d2ac119bc2feaaa47459eca8ae7d179f54dff24a204b695cdb008289d85f  composeApp/src/androidMain/assets/corn/corn_disease.tflite
2c2915d50a2b9e20a0a8e0d43c66739d4a85e2d2192ad6799558977aefd3e7b4  composeApp/src/androidMain/assets/rice/model.tflite
```

Untuk memeriksa ulang dari direktori proyek gunakan PowerShell.

```powershell
Get-FileHash -Algorithm SHA256 composeApp/src/androidMain/assets/*/*.tflite |
    Format-List Path, Hash
```

Hash jagung cocok dengan `corn_results_advanced_resume/assets/corn_disease.tflite` yang tersedia lokal. Laporan [metrik](model-info/advanced_resume/metrics.csv) dan [matriks](model-info/advanced_resume/confusion_matrix.csv) dari direktori ekspor yang sama mencatat 156/170 benar, akurasi 91,76% dan macro F1 91,29%. Ini merupakan hasil evaluasi ekspor terdahulu. Tidak dilakukan pelatihan atau evaluasi ulang dataset. Untuk padi, hash cocok dengan metadata dan belum ada metrik uji independen yang dapat dikonfirmasi.

## Skenario uji perangkat yang masih terbuka

- [ ] Jalankan kedua pilihan Beranda dan periksa perubahan petunjuk serta pembersihan foto saat mengganti tanaman.
- [ ] Coba kamera dan galeri, pembatalan, kamera tidak tersedia, gambar rusak, foto besar dan orientasi EXIF. Periksa file sementara setelah selesai.
- [ ] Putar perangkat saat memilih foto, pratinjau, proses dan hasil. Pastikan tidak ada inferensi ganda. Uji layar kecil, mode lanskap dan font besar.
- [ ] Uji gambar gelap, terlalu terang, buram dan kosong. Coba pilihan ambil ulang, ganti dan konfirmasi.
- [ ] Pisahkan foto nyata daun hijau, kuning, cokelat, bercak, pelepah, leher malai dan objek non-tanaman. Catat hasil pemeriksaan kualitas terpisah dari hasil model.
- [ ] Bandingkan skor jagung dan padi dengan data referensi untuk gambar identik. Periksa tampilan 3 dan 10 skor, Padi Sehat, Hispa serta hasil meragukan tanpa rekomendasi spesifik.
- [ ] Periksa katalog 3 dan 10 kartu, pencarian, isi seluruh detail, perpindahan tab dan tombol Kembali.
- [ ] Gunakan instalasi uji berisi rekaman lama untuk memeriksa persistensi, filter, posisi gulir, batas 100 dan dialog penghapusan. Hindari menghapus riwayat pengguna.
- [ ] Aktifkan mode pesawat di perangkat uji dan ulangi analisis memakai gambar lokal.
