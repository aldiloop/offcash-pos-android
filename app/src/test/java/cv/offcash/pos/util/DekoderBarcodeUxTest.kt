package cv.offcash.pos.util

import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import org.junit.Assert.*
import org.junit.Test

class DekoderBarcodeUxTest {
    private val kode = "0036000291452"
    private fun buatLuma(terbalik: Boolean = false): ByteArray {
        val bitmap = MultiFormatWriter().encode(kode, BarcodeFormat.EAN_13, 480, 220)
        return ByteArray(480 * 220) { i ->
            if (bitmap[i % 480, i / 480] xor terbalik) 0 else 255.toByte()
        }
    }
    private fun assertKode(terbaca: String?) {
        assertNotNull(terbaca)
        assertTrue(terbaca == kode || barcodeProdukAlternatif(terbaca!!) == kode)
    }
    @Test fun bacaEanDanRotasi() {
        val raw = buatLuma()
        assertKode(DekoderBarcode().dekode(raw, 480, 220))
        assertKode(DekoderBarcode().dekode(DekoderBarcode.putar90(raw, 480, 220), 220, 480))
    }
    @Test fun bacaEanWarnaTerbalik() {
        assertKode(DekoderBarcode().dekode(buatLuma(true), 480, 220))
    }
    @Test fun kodeSamaTidakMasukGandaDalamJeda() {
        var waktu = 0L
        val s = PenyaringScan(Jam { waktu })
        assertTrue(s.terima(kode))
        waktu = 100
        assertFalse(s.terima(kode))
        waktu = 1501
        assertTrue(s.terima(kode))
    }
}
