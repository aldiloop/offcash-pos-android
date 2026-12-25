package cv.offcash.pos.util

import org.junit.Assert.*
import org.junit.Test

class RegresiKasirTest {
    @Test fun porsi() {
        for (s in listOf("", "0", "-1", "100000", "1x", "1.5")) assertNull(jumlahProduksiValid(s))
        assertEquals(10, jumlahProduksiValid("10"))
    }
    @Test fun tambahan() {
        val g = listOf(PilihModifier.Grup("a","Ukuran",true,1,listOf(PilihModifier.Opsi("b","L",3000))))
        assertFalse(PilihModifier.cocok(g, null))
        val benar = checkNotNull(PilihModifier.ringkas(g,mapOf("a" to setOf("b"))))
        assertTrue(PilihModifier.cocok(g, benar))
        assertFalse(PilihModifier.cocok(g, benar.copy(tambahan = 0)))
        assertFalse(PilihModifier.cocok(g, benar.copy(kunci = "x")))
    }
}
