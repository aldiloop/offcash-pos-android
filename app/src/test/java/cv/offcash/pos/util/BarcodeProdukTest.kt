package cv.offcash.pos.util

import org.junit.Assert.*
import org.junit.Test

class BarcodeProdukTest {
    @Test fun padUPCValid() {
        assertEquals("0036000291452", barcodeProdukAlternatif("036000291452"))
        assertEquals("036000291452", barcodeProdukAlternatif("0036000291452"))
    }
    @Test fun kodeTidakDitebak() {
        assertNull(barcodeProdukAlternatif("036000291453"))
        assertNull(barcodeProdukAlternatif("8991234567890"))
        assertNull(barcodeProdukAlternatif("SKU-12"))
        assertNull(barcodeProdukAlternatif(""))
    }
}
