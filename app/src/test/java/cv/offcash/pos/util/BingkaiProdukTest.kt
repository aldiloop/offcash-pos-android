package cv.offcash.pos.util

import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer

class BingkaiProdukTest {
    private val ean = "8997225843067"
    private fun frame(denganProduk: Boolean = true, redup: Boolean = false): ByteArray {
        val w = 640
        val h = 1000
        val data = ByteArray(w * h) { (if (redup) 130 else 255).toByte() }
        fun tempat(kode: String, format: BarcodeFormat, x: Int, y: Int, lebar: Int, tinggi: Int) {
            val m = MultiFormatWriter().encode(kode, format, lebar, tinggi)
            for (r in 0 until tinggi) for (c in 0 until lebar) {
                data[(y + r) * w + x + c] = (if (m[c, r]) if (redup) 55 else 0 else if (redup) 130 else 255).toByte()
            }
        }
        if (denganProduk) tempat(ean, BarcodeFormat.EAN_13, 55, 415, 530, 170)
        tempat("https://example.invalid/qr", BarcodeFormat.QR_CODE, 205, 735, 230, 230)
        return data
    }

    @Test fun barcodeDiKotakMenangAtasQrDiLuar() {
        assertEquals(ean, BingkaiProduk().baca(ByteBuffer.wrap(frame()), 640, 1, Bidang(0,0,640,1000), 0))
        assertNull(BingkaiProduk().baca(ByteBuffer.wrap(frame(false)), 640, 1, Bidang(0,0,640,1000), 0))
    }

    @Test fun rotasiDanCahayaRedup() {
        val raw = frame(redup = true)
        val balik = DekoderBarcode.putar90(raw,640,1000)
        assertEquals(ean, BingkaiProduk().baca(ByteBuffer.wrap(balik),1000,1,Bidang(0,0,1000,640),270))
    }

    @Test fun qrAktivasiTetapBisaDibaca() {
        val bitmap = MultiFormatWriter().encode("KODE-AKTIVASI-UJI", BarcodeFormat.QR_CODE, 400,400)
        val data = ByteArray(160000) { i -> if (bitmap[i%400,i/400]) 0 else 255.toByte() }
        assertEquals("KODE-AKTIVASI-UJI", BingkaiProduk(qr = true).baca(ByteBuffer.wrap(data),400,1,Bidang(0,0,400,400),0))
        assertNull(BingkaiProduk().baca(ByteBuffer.wrap(data),400,1,Bidang(0,0,400,400),0))
    }

    @Test fun konfirmasiDuaFrameDanTahanDuplikasi() {
        val k = KunciBidikan()
        assertFalse(k.terima(ean))
        assertTrue(k.terima(ean))
        repeat(20) { assertFalse(k.terima(ean)) }
        repeat(4) { assertFalse(k.terima(null)) }
        assertFalse(k.terima(ean))
        repeat(5) { assertFalse(k.terima(null)) }
        assertFalse(k.terima(ean))
        assertTrue(k.terima(ean))
        assertFalse(k.terima("12345678"))
        assertTrue(k.terima("12345678"))
    }

    @Test fun digitPemeriksaRusakTidakDijual() {
        val writer = com.google.zxing.oned.EAN13Writer()
        val garis = writer.encode(ean)
        writer.encode("4006381333931").copyInto(garis, 85, 85, 92)
        val data = frame(false)
        for (y in 415 until 585) for (x in 0 until 475) {
            data[y * 640 + 82 + x] = if (garis[x / 5]) 0 else (-1).toByte()
        }
        assertNull(BingkaiProduk().baca(ByteBuffer.wrap(data), 640, 1, Bidang(0,0,640,1000), 0))
    }
}
