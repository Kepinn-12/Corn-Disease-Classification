# TaniSehat · Audit dan perubahan

Git bersih saat audit. Tidak ditemukan AGENTS.md. Modul composeApp memakai empat source set, dengan framework iOS opsional. Pencarian tanpa membedakan kapital menemukan referensi di 35 berkas sebelum perubahan.

| Kelompok | Keputusan |
|---|---|
| A · Identitas | JagungSehat menjadi TaniSehat. Nama Gradle menjadi KKN-Plant-Disease. Namespace dan direktori Kotlin menjadi id.kkn.tanisehat. |
| B · Komponen umum | CornApp → TaniSehatApp, CornViewModel → PlantViewModel, LiteRtCornClassifier → LiteRtPlantClassifier, tag CornInference → PlantInference. |
| C · Tanaman | Jagung, padi, nama kelas, sumber, petunjuk, data katalog dan ilustrasi maize tetap spesifik tanaman. |
| D · Kontrak | Pertahankan applicationId, FileProvider, corn_history, records, nilai enum, urutan label, metadata, berkas model, dan pembacaan riwayat tiga kelas. |
| E · Dokumentasi | Perbarui README, arsip prompt integrasi padi, panduan model dan laporan verifikasi. Pertahankan hasil pengujian historis. |

## Antarmuka

- Launcher dan splash memakai dua daun serta bingkai kamera. Gambar depan berada dalam lingkaran aman berdiameter 66 pada bidang 108. Android 12 ke atas memakai splash sistem dan transisi keluar, versi lama memakai latar awal jendela.
- Beranda memakai ilustrasi sawah, pilihan bergambar dari PlantType, tombol kamera dan galeri serta panduan sesuai tanaman.
- Pratinjau mempertahankan seluruh foto. Analisis menampilkan tahap aktual, pemindai dan indikator tanpa persentase buatan.
- Hasil dan rincian riwayat berbagi komponen status, penanganan, pencegahan dan distribusi skor. Riwayat memakai ilustrasi tanaman karena foto asli tidak disimpan.
- Riwayat menyediakan filter, keadaan kosong dan konfirmasi hapus. Panduan menyediakan pencarian kedua tanaman dan detail dengan tindakan awal, bagian yang dapat dibuka serta sumber.
- Dialog dapat digulir. Konfirmasi objek tetap bergantung pada hasil validasi. Navigasi tiga tab dan Back menggunakan NavigationState.

## Berkas diubah

- `BUILD_VERIFICATION.md`
- `README.md`
- `composeApp/build.gradle.kts`
- `composeApp/src/androidMain/AndroidManifest.xml`
- `composeApp/src/androidMain/res/drawable/ic_app.xml`
- `composeApp/src/androidMain/res/values/styles.xml`
- `ml/rice/README.md`
- `prompt.txt`
- `settings.gradle.kts`

## Berkas dipindahkan atau diganti nama

- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/AndroidImageReader.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/AndroidImageReader.kt`
- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/CornViewModel.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/PlantViewModel.kt`
- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/ImageQualityAnalyzer.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/ImageQualityAnalyzer.kt`
- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/LiteRtCornClassifier.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/LiteRtPlantClassifier.kt`
- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/LocalHistoryRepository.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/LocalHistoryRepository.kt`
- `composeApp/src/androidMain/kotlin/id/kkn/corndisease/MainActivity.kt` → `composeApp/src/androidMain/kotlin/id/kkn/tanisehat/MainActivity.kt`
- `composeApp/src/androidUnitTest/kotlin/id/kkn/corndisease/AssetContractTest.kt` → `composeApp/src/androidUnitTest/kotlin/id/kkn/tanisehat/AssetContractTest.kt`
- `composeApp/src/androidUnitTest/kotlin/id/kkn/corndisease/ValidationDecisionEngineTest.kt` → `composeApp/src/androidUnitTest/kotlin/id/kkn/tanisehat/ValidationDecisionEngineTest.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/CornApp.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/TaniSehatApp.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/DiseaseInformation.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/DiseaseInformation.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ImageQuality.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ImageQuality.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/LeafValidator.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/LeafValidator.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/NavigationState.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/NavigationState.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/Prediction.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/Prediction.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/PredictionValidator.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/PredictionValidator.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ScanUiState.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ScanUiState.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ValidationConfig.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ValidationConfig.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ValidationDecisionEngine.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ValidationDecisionEngine.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/corndisease/shared/ValidationDialog.kt` → `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/components/ValidationDialog.kt`
- `composeApp/src/commonTest/kotlin/id/kkn/corndisease/shared/CatalogNavigationTest.kt` → `composeApp/src/commonTest/kotlin/id/kkn/tanisehat/shared/CatalogNavigationTest.kt`
- `composeApp/src/commonTest/kotlin/id/kkn/corndisease/shared/HeuristicLeafValidatorTest.kt` → `composeApp/src/commonTest/kotlin/id/kkn/tanisehat/shared/HeuristicLeafValidatorTest.kt`
- `composeApp/src/commonTest/kotlin/id/kkn/corndisease/shared/ImageQualityTest.kt` → `composeApp/src/commonTest/kotlin/id/kkn/tanisehat/shared/ImageQualityTest.kt`
- `composeApp/src/commonTest/kotlin/id/kkn/corndisease/shared/PredictionTest.kt` → `composeApp/src/commonTest/kotlin/id/kkn/tanisehat/shared/PredictionTest.kt`
- `composeApp/src/commonTest/kotlin/id/kkn/corndisease/shared/PredictionValidatorTest.kt` → `composeApp/src/commonTest/kotlin/id/kkn/tanisehat/shared/PredictionValidatorTest.kt`

## Berkas baru

- `composeApp/src/androidMain/res/drawable/ic_mono.xml`
- `composeApp/src/androidMain/res/drawable/start.xml`
- `composeApp/src/androidMain/res/mipmap-anydpi-v26/ic_launcher.xml`
- `composeApp/src/androidMain/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- `composeApp/src/androidMain/res/mipmap-anydpi/ic_launcher.xml`
- `composeApp/src/androidMain/res/mipmap-anydpi/ic_launcher_round.xml`
- `composeApp/src/androidMain/res/values-v31/styles.xml`
- `composeApp/src/androidMain/res/values/colors.xml`
- `composeApp/src/androidMain/res/values/strings.xml`
- `composeApp/src/commonMain/composeResources/drawable/blur.png`
- `composeApp/src/commonMain/composeResources/drawable/camera.png`
- `composeApp/src/commonMain/composeResources/drawable/failure.png`
- `composeApp/src/commonMain/composeResources/drawable/fields.png`
- `composeApp/src/commonMain/composeResources/drawable/journal.png`
- `composeApp/src/commonMain/composeResources/drawable/leaf.png`
- `composeApp/src/commonMain/composeResources/drawable/logo.xml`
- `composeApp/src/commonMain/composeResources/drawable/maize.png`
- `composeApp/src/commonMain/composeResources/drawable/rice.png`
- `composeApp/src/commonMain/composeResources/drawable/scan.png`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/PlantGuidance.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/components/Actions.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/components/Layout.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/components/Navigation.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/components/PlantSelector.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/illustrations/BotanicalArt.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/AnalysisScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/DiseaseDetailScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/GuideScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/HistoryScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/HomeScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/PhotoPreviewScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/screens/ResultScreen.kt`
- `composeApp/src/commonMain/kotlin/id/kkn/tanisehat/shared/ui/theme/Theme.kt`
- `docs/PERUBAHAN.md`
- `docs/logo.svg`
