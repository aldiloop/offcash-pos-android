package cv.offcash.pos.util

import java.nio.ByteBuffer

/** PreviewView dan ImageAnalysis memakai ViewPort yang sama. Koordinat relatif ke crop
 * yang terlihat setelah rotasi, tanpa letterbox. Kotak digambar dengan rumus yang sama. */
data class Bidang(val x: Int, val y: Int, val w: Int, val h: Int)

fun bidik(w: Int, h: Int): Bidang {
    val lebar = (w * .90).toInt()
    val tinggi = minOf((h * .68).toInt(), lebar / 2)
    return Bidang((w - lebar) / 2, (h - tinggi) / 2, lebar, tinggi)
}

class BingkaiProduk(private val qr: Boolean = false) {
    private val decoder = DekoderBarcode(qr)
    private val baris = if (qr) null else BarisRedup()
    private var raw = ByteArray(0)

    fun baca(y: ByteBuffer, stride: Int, pixel: Int, crop: Bidang, rotasi: Int): String? {
        val melintang = rotasi == 90 || rotasi == 270
        val w = if (melintang) crop.h else crop.w
        val h = if (melintang) crop.w else crop.h
        val b = if (qr) Bidang(0, 0, w, h) else bidik(w, h)
        if (b.w < 8 || b.h < 8 || stride <= 0 || pixel <= 0) return null
        if (raw.size != b.w * b.h) raw = ByteArray(b.w * b.h)
        val o = y.position() + crop.y * stride + crop.x * pixel
        if (o < 0 || o + (crop.h - 1L) * stride + (crop.w - 1L) * pixel >= y.limit()) return null
        val dx = when (rotasi) { 90 -> -stride; 180 -> -pixel; 270 -> stride; else -> pixel }
        val dy = when (rotasi) { 90 -> pixel; 180 -> -stride; 270 -> -pixel; else -> stride }
        val awal = o + (if (rotasi == 90 || rotasi == 180) (crop.h - 1) * stride else 0) +
            (if (rotasi == 180 || rotasi == 270) (crop.w - 1) * pixel else 0)
        var i = 0
        var min = 255
        var max = 0
        for (r in b.y until b.y + b.h) {
            var j = awal + r * dy + b.x * dx
            repeat(b.w) {
                val nilai = y.get(j)
                raw[i++] = nilai
                val v = nilai.toInt() and 255
                min = minOf(min, v)
                max = maxOf(max, v)
                j += dx
            }
        }
        baris?.baca(raw, b.w, b.h)?.let { return it }
        if (!qr && max - min in 12..110) {
            for (k in raw.indices) raw[k] = (((raw[k].toInt() and 255) - min) * 255 / (max - min)).toByte()
        }
        return decoder.dekode(raw, b.w, b.h)
    }
}

/** Tahan kode selama masih di depan lensa. Jangan hitung satu frame buram sebagai barang baru. */
class KunciBidikan(private val konfirmasi: Int = 2, private val kosongMinimum: Int = 5) {
    private var terakhir: String? = null
    private var calon: String? = null
    private var beruntun = 0
    private var kosong = 0

    private var waktuCalon = 0L
    fun terima(kode: String?, saat: Long = 0L): Boolean {
        if (calon != null && saat - waktuCalon !in 0L..650L) { calon = null; beruntun = 0 }
        if (kode == null) {
            // Izinkan satu frame buram di antara dua hasil identik.
            if (++kosong > 1) { calon = null; beruntun = 0 }
            if (kosong >= kosongMinimum) terakhir = null
            return false
        }
        kosong = 0
        if (kode == terakhir) {
            calon = null
            beruntun = 0
            return false
        }
        if (kode != calon) { calon = kode; waktuCalon = saat; beruntun = 0 }
        if (++beruntun < konfirmasi) return false
        terakhir = kode
        calon = null
        beruntun = 0
        return true
    }
}
