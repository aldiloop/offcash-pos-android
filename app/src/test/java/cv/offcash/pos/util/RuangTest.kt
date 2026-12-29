package cv.offcash.pos.util
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.nio.ByteBuffer

internal fun ruang(pola: Int, kode: Boolean = true): ByteArray {
    val lebar = if (pola == 4) 240 else 460
    val m = MultiFormatWriter().encode("8997225843067", BarcodeFormat.EAN_13, lebar, 130)
    val rng = kotlin.random.Random(11 + pola)
    return ByteArray(640 * 720) { i ->
        val x = i % 640
        val y = i / 640
        val u = x - (640 - lebar) / 2
        val hitam = kode && u in 0 until lebar && y in 295..424 && m[u, y-295]
        val cahaya = if (pola == 0) 30 else 25 + x * 100 / 640
        val silau = pola == 2 && y in 335..378 || pola == 3 && x == 101 && y == 321
        val derau = if (pola == 3) rng.nextInt(-7,8) else rng.nextInt(-2,3)
        (if (silau) 250 else cahaya + derau + if (hitam) 0 else 11).toByte()
    }
}

class RuangTest {
    @org.junit.Test fun ruanganDanPantulan() {
        val b = BingkaiProduk()
        for (p in 0..4) for (ada in listOf(true, false)) {
            val data = ruang(p, ada)
            val harapan = if (ada) "8997225843067" else null
            org.junit.Assert.assertEquals("pola $p", harapan,
                b.baca(ByteBuffer.wrap(data), 640, 1, Bidang(0,0,640,720), 0))
            val rotasi = DekoderBarcode.putar90(data,640,720)
            org.junit.Assert.assertEquals(harapan,
                b.baca(ByteBuffer.wrap(rotasi), 720, 1, Bidang(0,0,720,640), 270))
        }
    }

    @org.junit.Test fun jedaDanDuplikasi() {
        val k = KunciBidikan()
        val ean = "8997225843067"
        check(!k.terima(ean, 100))
        check(!k.terima(ean, 1000))
        check(!k.terima(null, 1100))
        check(k.terima(ean, 1200))
        repeat(15) { check(!k.terima(ean, 1300L + it*200)) }
        repeat(5) { check(!k.terima(null, 5000L + it*100)) }
        check(!k.terima(ean, 6000))
        check(k.terima(ean, 6120))
    }
}
