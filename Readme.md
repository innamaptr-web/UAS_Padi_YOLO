# Deteksi Penyakit Daun Padi dengan YOLO11

UAS Kecerdasan Buatan - D3 Manajemen Informatika, Polinema PSDKU Kediri (Kelas 3D)

## Anggota Kelompok
- Nayla Salsabila (243107030051)
- Innama Putri Ayudhia (243107030007)

## Deskripsi
Project deteksi objek berbasis YOLO11 (Ultralytics) untuk mendeteksi 3 penyakit daun padi:
Bacterial_Leaf_Blight, Brown_Spot, dan Leaf_Blast. Model diimplementasikan pada aplikasi Android (PadiCheck) yang berjalan offline dengan TensorFlow Lite.

## Dataset
- Sumber foto: https://www.kaggle.com/datasets/anshulm257/rice-disease-dataset
- Anotasi dan pembagian data train/valid/test (Roboflow): https://universe.roboflow.com/ai-workspace-otags/padi-yolo-05yqm
- Dataset tidak diunggah ke repository ini karena ukurannya besar.

## Hasil Evaluasi
| Model | Data | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|---|
| Training 1 (YOLO11n, 640) | Validation | 0.326 | 0.164 | 0.183 | 0.073 |
| Training 1 (YOLO11n, 640) | Testing | 0.478 | 0.278 | 0.127 | 0.052 |
| Training 2 (YOLO11s, 960) | Validation | 0.320 | 0.249 | 0.216 | 0.063 |
| Training 2 (YOLO11s, 960) | Testing | 0.430 | 0.074 | 0.077 | 0.029 |

Model yang dipakai di aplikasi: Training 2 (YOLO11s), diekspor ke `models/model.tflite`.

Catatan: Brown_Spot paling baik dikenali. Bacterial_Leaf_Blight dan Leaf_Blast masih lemah karena data berlabel sedikit dan anotasi Blight tidak konsisten.

## Cara Menjalankan (Python)
1. Install library: `pip install ultralytics`
2. Uji satu gambar: `python test_one.py`
3. Uji data test: `python test_all.py` (Training 1) atau `python test_colab.py` (Training 2)
4. Webcam (opsional): `python test_webcam.py`

Bobot model: `best_colab.pt` (Training 2, di root repository) dan `runs/detect/train/weights/best.pt` (Training 1).

## Aplikasi Android
- Kode aplikasi ada di folder `android/`.
- Model dan label: folder `models/`.
- Unduh APK: https://github.com/innamaptr-web/UAS_Padi_YOLO/releases/tag/v1.0
- Hasil uji aplikasi (screenshot): folder `hasil/aplikasi/`.

## Catatan
Aplikasi hanya alat bantu awal, bukan pengganti diagnosis ahli pertanian.
