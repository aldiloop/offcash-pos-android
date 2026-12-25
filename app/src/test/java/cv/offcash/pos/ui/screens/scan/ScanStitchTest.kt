package cv.offcash.pos.ui.screens.scan

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok G sisa Stitch terbaru: input barcode manual sebaris di layar Scan. */
class ScanStitchTest {

    @Test fun janganUbahIdentitasBarcode() {
        for (kode in listOf("AB CD", "1".repeat(80))) assertEquals(kode, kodeManualBersih(kode))
    }
}
