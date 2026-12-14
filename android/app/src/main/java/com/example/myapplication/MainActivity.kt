package com.example.myapplication

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var detector: Detector
    private lateinit var imageView: ImageView
    private lateinit var textView: TextView          // kartu Hasil Deteksi
    private lateinit var textPenanganan: TextView    // kartu Penanganan
    private lateinit var textPersen: TextView        // kartu Persentase
    private var uriKamera: Uri? = null
    private var hasilGambar: Bitmap? = null          // foto + kotak, siap disimpan

    // Urutan kelas sama dengan labels.txt
    private val daftarKelas = listOf(
        "Bacterial_Leaf_Blight", "Brown_Spot", "Leaf_Blast"
    )

    private val namaTampil = mapOf(
        "Bacterial_Leaf_Blight" to "Bacterial Leaf Blight (Hawar Daun Bakteri)",
        "Brown_Spot" to "Brown Spot (Bercak Coklat)",
        "Leaf_Blast" to "Leaf Blast (Blas Daun)"
    )

    private val namaPendek = mapOf(
        "Bacterial_Leaf_Blight" to "Bacterial Leaf Blight",
        "Brown_Spot" to "Brown Spot",
        "Leaf_Blast" to "Leaf Blast"
    )

    private val penyebab = mapOf(
        "Bacterial_Leaf_Blight" to
                "bakteri Xanthomonas oryzae, menular lewat air dan luka pada daun, " +
                "makin parah saat lembap dan pupuk nitrogen berlebih.",
        "Brown_Spot" to
                "jamur Bipolaris oryzae, sering muncul saat tanaman kurang hara " +
                "(terutama kalium) atau sedang stres.",
        "Leaf_Blast" to
                "jamur Magnaporthe oryzae, menyebar lewat angin dan cepat saat " +
                "udara lembap."
    )

    private val saran = mapOf(
        "Bacterial_Leaf_Blight" to
                "kurangi nitrogen, jaga pengairan tidak menggenang, bersihkan " +
                "sisa tanaman sakit, pakai varietas tahan.",
        "Brown_Spot" to
                "perbaiki pemupukan, pakai benih sehat, bersihkan gulma. " +
                "Jika meluas, tanyakan ke penyuluh pertanian.",
        "Leaf_Blast" to
                "kurangi nitrogen, tanam serempak, pakai varietas tahan, " +
                "segera hubungi penyuluh pertanian."
    )

    private val catatan = "Catatan: ini bantuan awal, bukan diagnosis pasti."

    private val pilihFoto = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) prosesFoto(uri)
    }

    private val ambilFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { berhasil: Boolean ->
        if (berhasil) uriKamera?.let { prosesFoto(it) }
    }

    private val izinSimpan = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diberi: Boolean ->
        if (diberi) simpanKeGaleri()
        else Toast.makeText(this, "Izin penyimpanan ditolak", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.statusBarColor = Color.parseColor("#0A2A12")
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false

        detector = Detector(this)
        imageView = findViewById(R.id.imageView)
        textView = findViewById(R.id.textView)
        textPenanganan = findViewById(R.id.textPenanganan)
        textPersen = findViewById(R.id.textPersen)

        findViewById<Button>(R.id.btnPilih).setOnClickListener {
            pilihFoto.launch("image/*")
        }

        findViewById<Button>(R.id.btnKamera).setOnClickListener {
            val file = File(cacheDir, "foto_kamera.jpg")
            val uri = FileProvider.getUriForFile(
                this, "$packageName.fileprovider", file
            )
            uriKamera = uri
            ambilFoto.launch(uri)
        }

        findViewById<Button>(R.id.btnSimpan).setOnClickListener {
            if (hasilGambar == null) {
                Toast.makeText(
                    this, "Belum ada hasil untuk disimpan", Toast.LENGTH_SHORT
                ).show()
            } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                izinSimpan.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else {
                simpanKeGaleri()
            }
        }
    }

    private fun prosesFoto(uri: Uri) {
        val bitmap = muatBitmap(uri)
        if (bitmap == null) {
            textView.text = "Foto gagal dibaca"
            return
        }
        hasilGambar = null
        imageView.setImageBitmap(bitmap)
        textView.text = "Mendeteksi..."
        textPenanganan.text = "-"
        textPersen.text = "-"

        Thread {
            val hasil = detector.detect(bitmap)
            val gambar = gambarKotak(bitmap, hasil)
            val teksHasil = susunHasil(hasil)
            val teksPenanganan = susunPenanganan(hasil)
            val teksPersen = susunPersen(hasil)
            runOnUiThread {
                hasilGambar = gambar
                imageView.setImageBitmap(gambar)
                textView.text = teksHasil
                textPenanganan.text = teksPenanganan
                textPersen.text = teksPersen
            }
        }.start()
    }

    // Simpan foto hasil deteksi (dengan kotak) ke galeri, album PadiCheck
    private fun simpanKeGaleri() {
        val gambar = hasilGambar ?: return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            .format(Date())

        val nilai = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "PadiCheck_$stamp.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PadiCheck")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, nilai
        )
        if (uri == null) {
            Toast.makeText(this, "Gagal menyimpan foto", Toast.LENGTH_SHORT).show()
            return
        }

        val berhasil = runCatching {
            contentResolver.openOutputStream(uri)?.use {
                gambar.compress(Bitmap.CompressFormat.JPEG, 95, it)
            } ?: false
        }.getOrDefault(false)

        if (!berhasil) {
            contentResolver.delete(uri, null, null)
            Toast.makeText(this, "Gagal menyimpan foto", Toast.LENGTH_SHORT).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val selesai = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            contentResolver.update(uri, selesai, null, null)
        }
        Toast.makeText(
            this, "Tersimpan di galeri (album PadiCheck)", Toast.LENGTH_SHORT
        ).show()
    }

    // Baca foto, kecilkan jika terlalu besar, dan putar sesuai arah foto
    private fun muatBitmap(uri: Uri): Bitmap? {
        val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, batas)
        }
        var sample = 1
        while (max(batas.outWidth, batas.outHeight) / sample > 1600) sample *= 2

        val opsi = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opsi)
        } ?: return null

        val derajat = runCatching {
            contentResolver.openInputStream(uri)?.use { s ->
                val exif = ExifInterface(s)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f

        if (derajat == 0f) return bmp
        val m = Matrix().apply { postRotate(derajat) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    // Gambar kotak, label, dan confidence di atas foto
    private fun gambarKotak(asli: Bitmap, hasil: List<Deteksi>): Bitmap {
        val out = asli.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)

        val kotakPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = max(4f, out.width / 200f)
            color = Color.rgb(255, 0, 255)
        }
        val teksPaint = Paint().apply {
            color = Color.WHITE
            textSize = max(24f, out.width / 28f)
            isAntiAlias = true
        }
        val latarPaint = Paint().apply {
            style = Paint.Style.FILL
            color = Color.argb(200, 255, 0, 255)
        }

        for (d in hasil) {
            canvas.drawRect(d.kotak, kotakPaint)
            val label = "${d.label} ${(d.conf * 100).toInt()}%"
            val lebar = teksPaint.measureText(label)
            val tinggi = teksPaint.textSize
            val atas = max(0f, d.kotak.top - tinggi - 8f)
            canvas.drawRect(
                d.kotak.left, atas,
                d.kotak.left + lebar + 16f, atas + tinggi + 8f, latarPaint
            )
            canvas.drawText(label, d.kotak.left + 8f, atas + tinggi, teksPaint)
        }
        return out
    }

    // Kartu 1: jenis penyakit, jumlah, confidence, penyebab
    private fun susunHasil(hasil: List<Deteksi>): String {
        if (hasil.isEmpty()) {
            return "Tidak ada bercak penyakit yang terdeteksi.\n" +
                    "Kemungkinan daun sehat, atau coba foto ulang lebih dekat " +
                    "dengan cahaya cukup."
        }

        val sb = StringBuilder()
        val perKelas = hasil.groupBy { it.label }
        for ((label, daftar) in perKelas) {
            val tertinggi = (daftar.maxOf { it.conf } * 100).toInt()
            sb.append("${namaTampil[label] ?: label}\n")
            sb.append("${daftar.size} bercak (confidence tertinggi $tertinggi%)\n")
            sb.append("Penyebab: ${penyebab[label] ?: "-"}\n\n")
        }
        return sb.toString().trimEnd()
    }

    // Kartu 2: penanganan per penyakit
    private fun susunPenanganan(hasil: List<Deteksi>): String {
        if (hasil.isEmpty()) {
            return "Belum ada penyakit terdeteksi, jadi tidak ada penanganan " +
                    "khusus. Tetap pantau tanaman secara berkala.\n\n$catatan"
        }

        val sb = StringBuilder()
        for (label in hasil.groupBy { it.label }.keys) {
            sb.append("${namaPendek[label] ?: label}\n")
            sb.append("${saran[label] ?: "-"}\n\n")
        }
        sb.append(catatan)
        return sb.toString()
    }

    // Kartu 3: jumlah dan persentase tiap penyakit dari semua bercak terdeteksi
    private fun susunPersen(hasil: List<Deteksi>): String {
        if (hasil.isEmpty()) return "Belum ada penyakit terdeteksi."

        val total = hasil.size
        val sb = StringBuilder()
        for (label in daftarKelas) {
            val n = hasil.count { it.label == label }
            val persen = (n * 100f / total).roundToInt()
            sb.append("${namaPendek[label] ?: label}: $n bercak ($persen%)\n")
        }
        sb.append("Total: $total bercak")
        return sb.toString()
    }
}