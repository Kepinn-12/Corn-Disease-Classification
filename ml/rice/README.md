# Padi: status dan persiapan data

Padi belum dapat diprediksi: model, label yang diverifikasi, evaluasi, dan integrasi inferensi padi belum ada. Pemilih Padi hanya menampilkan status tersebut. Jagung tetap menggunakan aset dan jalur inferensi semula; riwayat lama tidak diubah. Jangan menambahkan model yang belum diuji hanya agar opsi Padi aktif.

## Arsitektur awal

Kotlin Multiplatform/Compose 1.7, Kotlin 2.0.21, Android minSdk 24/compileSdk 35, LiteRT 1.4.1. Kamera memakai TakePicture dan FileProvider, galeri memakai Photo Picker; EXIF dibaca AndroidImageReader. State ada di CornViewModel/StateFlow; riwayat disimpan lokal oleh LocalHistoryRepository. Tidak ada sistem dependency injection. Navigasi memakai tab Compose. Model jagung FLOAT32 [1,224,224,3], RGB 0–255 dengan rescaling dalam model; output FLOAT32 [1,3]. Inferensi coroutine memakai Dispatchers.Default. Label, Disease, detail hasil dan riwayat masih khusus jagung. Classifier memuat dan menutup interpreter setiap analisis. Tes yang tersedia: commonTest/PredictionTest.kt. Lihat README utama untuk detail dan keterbatasan.

## Persiapan Windows

Gunakan Python 3.10–3.12 dalam lingkungan terisolasi; jangan memakai Python global untuk instalasi paket:

```powershell
cd ml/rice
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
$env:ROBOFLOW_RICE_DOWNLOAD_URL = '<URL privat dari Roboflow>'
python scripts/download_dataset.py roboflow
Remove-Item Env:ROBOFLOW_RICE_DOWNLOAD_URL
# Alternatif arsip ZIP yang diunduh secara resmi:
python scripts/download_dataset.py roboflow --zip 'C:\data\roboflow.zip'
python scripts/download_dataset.py mendeley --zip 'C:\data\mendeley.zip'
python scripts/audit_dataset.py
```

Unduh Mendeley dari https://data.mendeley.com/datasets/n8jpkpfz5p/1 menggunakan mekanisme resmi. Sumber Roboflow: https://universe.roboflow.com/deteksi-penyakit-daun-padi/klasifikasi-penyakit-padi-v2-lusxn/dataset/1. Kedua sumber disebut CC BY 4.0 dalam permintaan; periksa lisensi dan atribusi aktual pada data yang diunduh. Skrip menyimpan checksum ZIP dan tanggal impor, memeriksa CRC, menolak path keluar dan symlink ZIP, serta menolak menimpa folder sumber. Unduhan saat ini belum mendukung resume. Data lokal tidak disertakan di Git.

Inventaris memeriksa gambar berdasarkan ekstensi, validitas Pillow, ukuran, mode, label folder, split bernama umum dan duplikat SHA-256. `duplicate_report.csv` menandai gambar identik yang muncul di beberapa split dan perbedaan nama label; perbedaan nama belum tentu salah label. `excluded_images.csv` mencatat gambar yang gagal dibuka tanpa menghapus data. Kolom label baku dan split akhir sengaja kosong sampai diverifikasi. Ini bukan audit komprehensif: format label CSV, file tanpa ekstensi, kemiripan, keburaman, augmentasi, kualitas, kebocoran yang tidak identik, label yang salah, dan kesetaraan antar sumber belum diverifikasi. Label folder bukan pemetaan label final. Jangan melatih berdasarkan inventaris ini sebelum audit tambahan dan pemisahan berbasis kelompok sumber.

## Pekerjaan yang masih diperlukan

1. Periksa dokumentasi dan isi kedua dataset, kesetaraan label termasuk Blast, lisensi, duplikat dan keterkaitan gambar; buat pemetaan dan split tanpa kebocoran.
2. Implementasikan pipeline persiapan, pelatihan, evaluasi, ekspor dan verifikasi TFLite serta notebook Colab. Belum ada pipeline atau model terlatih.
3. Validasi pada test independen, bandingkan runtime Android dengan Python, ukur latensi perangkat, dan dokumentasikan metrik nyata.
4. Buat registry dan classifier padi sesuai tensor dan preprocessing model yang benar, validasi label, tambahkan informasi lokal dan migrasi riwayat yang aman, lalu aktifkan Padi. Jangan pakai model jagung untuk padi.
5. Jalankan build, tes, kamera/galeri, pergantian tanaman, migrasi dan mode pesawat pada perangkat. Penambahan tanaman berikutnya memerlukan model dan metadata tervalidasi serta dukungan classifier dan riwayat; arsitektur ini belum siap langsung untuk itu.
