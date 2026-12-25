package cv.offcash.pos.util

import cv.offcash.pos.printer.ReceiptRenderer
import org.junit.Assert.*
import org.junit.Test

class AuditRilisTest {
    @Test fun indentasiTidakMemotongAngka() {
        val rows = ReceiptRenderer.kiriKanan("    " + "A".repeat(32), "Rp10.000", 32)
        assertTrue(rows.all { it.length <= 32 })
        assertTrue(rows.last().endsWith("Rp10.000"))
    }

    @Test fun perhitunganBesarTidakMembalikTanda() {
        val p = PriceCalculator(biaya = BiayaTambahan(10, 10))
        assertEquals(1_210_000_000_000_000_000L, p.hitung(listOf(BarisHarga("p", 1_000_000_000_000_000_000L, 1))).total)
        assertEquals(Long.MAX_VALUE, PriceCalculator.proporsi(Long.MAX_VALUE, Long.MAX_VALUE, 1))
    }

    @Test(expected = ArithmeticException::class)
    fun tolakOverflow() { PriceCalculator.DASAR.hitung(listOf(BarisHarga("p", Long.MAX_VALUE, 2))) }
}
