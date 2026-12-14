# Deteksi Penyakit Daun Padi dengan YOLO11

UAS Kecerdasan Buatan - D3 Manajemen Informatika, Polinema PSDKU Kediri (Kelas 3D)

## Anggota Kelompok
- Nayla Salsabila (243107030051)
- Innnama Putri Ayudhia (243107030007)

## Deskripsi
Project deteksi objek berbasis YOLO11 (Ultralytics) untuk mendeteksi 3 penyakit daun padi:
Bacterial_Leaf_Blight, Brown_Spot, dan Leaf_Blast. Model diimplementasikan pada aplikasi Android.

## Dataset
- Sumber: https://www.kaggle.com/datasets/anshulm257/rice-disease-dataset
- Anotasi dan pembagian data train/valid/test: Roboflow
- Dataset tidak diupload ke repository ini karena ukurannya besar.

## Hasil Evaluasi
| Data | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|
| Validation | 0.320 | 0.249 | 0.216 | 0.0634 |
| Testing | 0.478 | 0.278 | 0.127 | 0.0515 |

## Cara Menjalankan
1. Install library: `pip install ultralytics`
2. Taruh gambar uji di folder `foto_uji/`
3. Jalankan uji satu gambar: `python test_one.py`
4. Jalankan uji semua data test: `python test_all.py`

Bobot model ada di `runs/detect/train/weights/best.pt`.

## Aplikasi Android
Download APK di halaman Releases:
https://github.com/innamaptr-web/UAS_Padi_YOLO/releases

## Catatan
Aplikasi ini hanya alat bantu awal, bukan pengganti diagnosis ahli pertanian.