package cv.offcash.pos.util

import com.google.zxing.BarcodeFormat
import com.google.zxing.DecodeHintType
import com.google.zxing.ReaderException
import com.google.zxing.common.BitArray
import com.google.zxing.oned.MultiFormatOneDReader

/** Sembilan garis pendek di dalam retikel. Rata-rata vertikal menekan derau,
 * ambang lokal mengikuti gradien lampu tanpa memakai ekstrem satu frame. */
internal class BarisRedup {
    private val reader = MultiFormatOneDReader(mapOf(DecodeHintType.POSSIBLE_FORMATS to
        DekoderBarcode.FORMAT_DIDUKUNG.filterNot { it == BarcodeFormat.QR_CODE }))
    private var jumlah = IntArray(0)
    private var bit = BitArray(1)

    fun baca(y: ByteArray, w: Int, h: Int): String? {
        if (w < 96 || h < 20) return null
        if (bit.size != w) {
            bit = BitArray(w)
            jumlah = IntArray(w + 1)
        }
        val radius = (w / 28).coerceIn(10, 64)
        for (baris in 0..8) {
            val tengah = h / 2 + (if (baris % 2 == 0) baris / 2 else -(baris + 1) / 2) * (h / 10)
            val d = when {
                baris in 1..2 && h >= 90 -> 24
                baris in 3..4 && h >= 40 -> 8
                else -> 2
            }
            if (tengah !in d until h - d) continue
            var total = 0
            for (x in 0 until w) {
                for (r in tengah-d..tengah+d) total += y[r*w+x].toInt() and 255
                jumlah[x+1] = total
            }
            bit.clear()
            var perubahan = 0
            var lama = false
            for (x in 0 until w) {
                val awal = maxOf(0, x-radius)
                val akhir = minOf(w, x+radius+1)
                val hitam = (jumlah[x+1] - jumlah[x] + 2*d + 1) * (akhir-awal) < jumlah[akhir] - jumlah[awal]
                if (hitam) bit.set(x)
                if (hitam != lama) perubahan++
                lama = hitam
            }
            if (perubahan < 24) continue
            repeat(2) {
                try {
                    val kode = reader.decodeRow(tengah, bit, null).text
                    if (DekoderBarcode.barcodeValid(kode)) return kode
                } catch (_: ReaderException) {
                    bit.reverse()
                } finally { reader.reset() }
            }
        }
        return null
    }
}
