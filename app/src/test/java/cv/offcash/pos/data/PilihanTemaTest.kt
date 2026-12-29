package cv.offcash.pos.data

import org.junit.Assert.*
import org.junit.Test

class PilihanTemaTest {
    @Test fun temaC2() {
        assertEquals(listOf("Monochrome", "Latte", "Matcha", "Terracotta", "Berry", "Lavender", "Olive", "Dark"),
            paletC2.map { it.label })
        assertEquals(Bingkai.TANPA, PilihanTema.dariSimpanan("ASLI", null, null, "?").bingkai)
        Bingkai.entries.forEach {
            assertEquals(it, PilihanTema.dariSimpanan("COFFEE", null, null, it.name).bingkai)
        }
    }

    @Test fun temaLamaTetapAsli() {
        assertEquals(PaletTema.ASLI, PilihanTema.dariSimpanan(null, null, null).palet)
        assertEquals(PaletTema.ASLI, PilihanTema.dariSimpanan("unknown", null, null).palet)
    }
    @Test fun setiapPresetDikenali() {
        PaletTema.entries.forEach { p ->
            val hasil = PilihanTema.dariSimpanan(p.name, null, null)
            assertEquals(p, hasil.palet)
            assertEquals(p.utama, hasil.utama)
            assertEquals(p.pendukung, hasil.pendukung)
        }
    }
    @Test fun customTersimpanDanDivalidasi() {
        val hasil = PilihanTema.dariSimpanan("CUSTOM", 0x123456, 0xABCDEF)
        assertEquals(0x123456, hasil.utama)
        assertEquals(0xABCDEF, hasil.pendukung)
        assertEquals(PaletTema.CUSTOM.utama, PilihanTema.dariSimpanan("CUSTOM", -1, null).utama)
    }
    @Test fun validasiHexKetat() {
        assertEquals(0xFFFFFF, PilihanTema.parseHex("#FFFFFF"))
        assertEquals(0, PilihanTema.parseHex("000000"))
        assertNull(PilihanTema.parseHex("#fff"))
        assertNull(PilihanTema.parseHex("zzzzzz"))
        assertNull(PilihanTema.parseHex("-12345"))
    }
}
