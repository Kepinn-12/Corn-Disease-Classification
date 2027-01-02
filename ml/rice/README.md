# Model padi — integrasi Android dan persiapan data

Model padi **sudah terintegrasi** ke JagungSehat. Status pada metadata adalah `experimental`. Aplikasi menjalankan inferensi LiteRT secara lokal setelah pengguna memilih Padi, memilih foto dan menyetujui analisis. Katalog dapat dibaca tanpa inferensi.

## Aset dan kontrak

```text
composeApp/src/androidMain/assets/rice/
├── model.tflite
├── labels.txt
└── metadata.json
```

- SHA-256 model adalah `2c2915d50a2b9e20a0a8e0d43c66739d4a85e2d2192ad6799558977aefd3e7b4`.
- [Metadata](../../composeApp/src/androidMain/assets/rice/metadata.json) mencantumkan `plant_id=rice`, urutan kelas, tensor, rentang, normalisasi, keluaran, sumber, status dan hash. Classifier memeriksa kontrak saat memuat model.
- Masukan RGB FLOAT32 `[1,224,224,3]` memakai nilai 0–255 dan `stretch_bilinear` dengan pusat setengah piksel. Normalisasi berada di dalam model.
- Keluaran FLOAT32 `[1,10]` sudah berupa softmax. Urutan skor asli disimpan. Tidak ada pembagian 255 atau softmax eksternal.
- Sumber menurut metadata adalah [Hasan, Hossain dan Biswas, Mendeley Data versi 1](https://data.mendeley.com/datasets/n8jpkpfz5p/1), DOI `10.17632/n8jpkpfz5p.1`, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Citra diubah ukurannya dan dikelompokkan untuk pelatihan sebelumnya.

## Urutan sepuluh kondisi

| Tanaman | Indeks | Identifier | Kondisi | Kategori |
|---|---:|---|---|---|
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

## Inferensi dan keterbatasan

Pembaca Android menangani subsampling dan EXIF. Pemeriksaan kualitas menggunakan salinan kecil terpisah. `LiteRtCornClassifier` menjalankan model terpilih di `Dispatchers.Default` dan mempertahankan interpreter sampai model berganti atau ViewModel dilepas. Lihat [arsitektur dan kebijakan kualitas](../../README.md).

Fase 1 memeriksa dimensi sumber, kualitas piksel, warna dan tekstur sebelum inferensi. Peringatan tampilan daun dapat dikonfirmasi dengan **Tetap Periksa**. Validasi visual belum memastikan identitas padi.

Tiga skor tertinggi tampil lebih dahulu pada hasil yang diterima. Aplikasi meminta foto ulang tanpa menyimpan diagnosis bila skor pertama < 0,70, margin < 0,15 atau entropi ternormalisasi > 0,75. Skor yang lolos tetapi < 0,85 dan hasil setelah konfirmasi visual menyimpan peringatan. Ambang awal ini belum dikalibrasi. Lihat [aturan dan hubungan antarambang](../../README.md#skor-margin-dan-entropi).

Padi Sehat hanya menggambarkan bagian pada foto. Foto daun saja tidak cukup untuk memastikan kondisi leher malai atau pelepah. Objek lain, kekurangan nutrisi atau kekeringan masih dapat menghasilkan skor tinggi.

## Status evaluasi

Hash, daftar label dan metadata telah diperiksa melalui unit test. Struktur tensor dan kesamaan aset dalam APK telah diperiksa terpisah. Belum tersedia laporan akurasi atau macro F1 independen yang dapat dipasangkan dengan model ini. Hasil jagung tidak digunakan untuk padi. Uji perangkat, perbandingan skor referensi dan evaluasi foto nyata per kondisi masih diperlukan. Lihat [verifikasi build](../../BUILD_VERIFICATION.md).

## Persiapan data di Windows (opsional)

Skrip berikut untuk audit sumber data terpisah. Menjalankan aplikasi, tes dan build APK tidak memerlukan Python atau dataset. Sumber Roboflow pada skrip adalah opsi audit, tanpa bukti penggunaannya dalam model terbundel.

Gunakan Python 3.10–3.12 dalam lingkungan terisolasi. Jangan memakai Python global untuk instalasi paket.

```powershell
Set-Location ml/rice
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
$env:ROBOFLOW_RICE_DOWNLOAD_URL = '<URL privat dari Roboflow>'
python scripts/download_dataset.py roboflow
Remove-Item Env:ROBOFLOW_RICE_DOWNLOAD_URL
# Alternatif dengan arsip ZIP resmi
python scripts/download_dataset.py roboflow --zip 'C:\data\roboflow.zip'
python scripts/download_dataset.py mendeley --zip 'C:\data\mendeley.zip'
python scripts/audit_dataset.py
```

Unduh Mendeley dari https://data.mendeley.com/datasets/n8jpkpfz5p/1 menggunakan mekanisme resmi. Opsi kedua memakai [sumber Roboflow](https://universe.roboflow.com/deteksi-penyakit-daun-padi/klasifikasi-penyakit-padi-v2-lusxn/dataset/1). Periksa lisensi dan atribusi setiap versi sumber sebelum menggunakannya. Skrip menyimpan checksum ZIP dan tanggal impor, memeriksa CRC, menolak path keluar dan symlink ZIP, serta menolak menimpa folder sumber. Unduhan saat ini belum mendukung resume. Data lokal tidak disertakan di Git.

Inventaris memeriksa gambar berdasarkan ekstensi, validitas Pillow, ukuran, mode, label folder, split bernama umum dan duplikat SHA-256. `duplicate_report.csv` menandai gambar identik yang muncul di beberapa split dan perbedaan nama label. Perbedaan nama belum tentu salah label. `excluded_images.csv` mencatat gambar yang gagal dibuka tanpa menghapus data. Kolom label baku dan split akhir sengaja kosong sampai diverifikasi. Audit belum mencakup format label CSV, file tanpa ekstensi, kemiripan, keburaman, augmentasi, kualitas, kebocoran yang tidak identik, label yang salah, dan kesetaraan antarsumber. Label folder bukan pemetaan label final. Jangan melatih berdasarkan inventaris ini sebelum audit tambahan dan pemisahan berbasis kelompok sumber.

## Verifikasi berikutnya

- Audit lisensi, duplikasi dan kebocoran antarkelompok jika mengevaluasi data tambahan.
- Ukur akurasi, macro F1 dan kesalahan per kelas pada set uji independen. Pisahkan uji foto yang tidak relevan dari evaluasi sepuluh kondisi.
- Bandingkan skor referensi dan hasil Android untuk foto yang sama, ukur latensi, lalu evaluasi ambang dengan penyuluh.
