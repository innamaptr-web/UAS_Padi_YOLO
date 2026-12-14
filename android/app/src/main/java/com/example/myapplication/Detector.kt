package com.example.myapplication

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Deteksi(val label: String, val conf: Float, val kotak: RectF)

class Detector(context: Context) {

    private val interpreter: Interpreter
    private val labels: List<String>
    private val inW: Int
    private val inH: Int
    private val inputChannelsFirst: Boolean

    private val confThreshold = 0.25f
    private val iouThreshold = 0.45f

    init {
        val fd = context.assets.openFd("model.tflite")
        val buffer = FileInputStream(fd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        interpreter = Interpreter(buffer)
        labels = context.assets.open("labels.txt").bufferedReader().readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // Bentuk input bisa [1,960,960,3] atau [1,3,960,960]
        val shape = interpreter.getInputTensor(0).shape()
        inputChannelsFirst = shape[1] == 3
        inH = if (inputChannelsFirst) shape[2] else shape[1]
        inW = if (inputChannelsFirst) shape[3] else shape[2]

        Log.d("TFL",
            "input=${shape.toList()} " +
                    "${interpreter.getInputTensor(0).dataType()} " +
                    "output=${interpreter.getOutputTensor(0).shape().toList()} " +
                    "labels=$labels")
    }

    fun detect(bitmap: Bitmap): List<Deteksi> {
        val w = bitmap.width
        val h = bitmap.height

        // Letterbox: perkecil dengan menjaga rasio, sisanya diisi abu-abu
        val scale = min(inW.toFloat() / w, inH.toFloat() / h)
        val newW = max(1, (w * scale).roundToInt())
        val newH = max(1, (h * scale).roundToInt())
        val padX = (inW - newW) / 2f
        val padY = (inH - newH) / 2f

        val kanvasBmp = Bitmap.createBitmap(inW, inH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(kanvasBmp)
        canvas.drawColor(Color.rgb(114, 114, 114))
        val kecil = Bitmap.createScaledBitmap(bitmap, newW, newH, true)
        canvas.drawBitmap(kecil, padX, padY, null)

        // Isi input: nilai piksel / 255
        val input = ByteBuffer.allocateDirect(4 * inW * inH * 3)
            .order(ByteOrder.nativeOrder())
        val pixels = IntArray(inW * inH)
        kanvasBmp.getPixels(pixels, 0, inW, 0, 0, inW, inH)
        if (inputChannelsFirst) {
            for (p in pixels) input.putFloat(((p shr 16) and 0xFF) / 255f) // R
            for (p in pixels) input.putFloat(((p shr 8) and 0xFF) / 255f)  // G
            for (p in pixels) input.putFloat((p and 0xFF) / 255f)          // B
        } else {
            for (p in pixels) {
                input.putFloat(((p shr 16) and 0xFF) / 255f) // R
                input.putFloat(((p shr 8) and 0xFF) / 255f)  // G
                input.putFloat((p and 0xFF) / 255f)          // B
            }
        }
        input.rewind()

        // Output: [1, 4+jumlahKelas, anchor] atau [1, anchor, 4+jumlahKelas]
        val outShape = interpreter.getOutputTensor(0).shape()
        val d1 = outShape[1]
        val d2 = outShape[2]
        val output = Array(1) { Array(d1) { FloatArray(d2) } }
        interpreter.run(input, output)

        val channelsFirst = d1 < d2
        val numCh = if (channelsFirst) d1 else d2
        val numAnchors = if (channelsFirst) d2 else d1
        val nc = numCh - 4
        val o = output[0]

        fun nilai(c: Int, i: Int): Float = if (channelsFirst) o[c][i] else o[i][c]

        // Koordinat kotak bisa berupa 0-1 (dinormalisasi) atau piksel
        var maxKoord = 0f
        for (i in 0 until numAnchors) {
            for (c in 0..3) maxKoord = max(maxKoord, nilai(c, i))
        }
        val fx = if (maxKoord <= 2f) inW.toFloat() else 1f
        val fy = if (maxKoord <= 2f) inH.toFloat() else 1f

        val kandidat = ArrayList<Deteksi>()
        for (i in 0 until numAnchors) {
            var terbaik = -1
            var skor = 0f
            for (c in 0 until nc) {
                val s = nilai(4 + c, i)
                if (s > skor) {
                    skor = s
                    terbaik = c
                }
            }
            if (terbaik < 0 || skor < confThreshold) continue

            val cx = nilai(0, i) * fx
            val cy = nilai(1, i) * fy
            val bw = nilai(2, i) * fx
            val bh = nilai(3, i) * fy

            // Kembalikan ke koordinat foto asli
            val x1 = ((cx - bw / 2 - padX) / scale).coerceIn(0f, w.toFloat())
            val y1 = ((cy - bh / 2 - padY) / scale).coerceIn(0f, h.toFloat())
            val x2 = ((cx + bw / 2 - padX) / scale).coerceIn(0f, w.toFloat())
            val y2 = ((cy + bh / 2 - padY) / scale).coerceIn(0f, h.toFloat())
            if (x2 <= x1 || y2 <= y1) continue

            val nama = if (terbaik < labels.size) labels[terbaik] else "kelas_$terbaik"
            kandidat.add(Deteksi(nama, skor, RectF(x1, y1, x2, y2)))
        }
        return nms(kandidat)
    }

    // Buang kotak ganda untuk objek yang sama (Non-Maximum Suppression)
    private fun nms(daftar: List<Deteksi>): List<Deteksi> {
        val urut = daftar.sortedByDescending { it.conf }
        val hasil = ArrayList<Deteksi>()
        for (d in urut) {
            var simpan = true
            for (k in hasil) {
                if (k.label == d.label && iou(k.kotak, d.kotak) > iouThreshold) {
                    simpan = false
                    break
                }
            }
            if (simpan) hasil.add(d)
        }
        return hasil
    }

    private fun iou(a: RectF, b: RectF): Float {
        val kiri = max(a.left, b.left)
        val atas = max(a.top, b.top)
        val kanan = min(a.right, b.right)
        val bawah = min(a.bottom, b.bottom)
        val irisan = max(0f, kanan - kiri) * max(0f, bawah - atas)
        val gabungan = a.width() * a.height() + b.width() * b.height() - irisan
        return if (gabungan <= 0f) 0f else irisan / gabungan
    }
}