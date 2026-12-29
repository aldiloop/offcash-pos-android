package cv.offcash.pos.backup

import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class JurnalTerkunciTest {
    @get:Rule val tmp = TemporaryFolder()
    private class Mati : Error()
    private val grup = listOf("pos", "pos-wal", "pos-shm", "pos-journal")
    private fun siapkan(dir: File): File {
        grup.forEach { File(dir, it).writeText(it) }
        return File(dir, "pos")
    }
    private fun periksa(dir: File) = grup.forEach { assertEquals(it, File(dir, it).readText()) }

    @Test fun interupsiSebelumDanSesudahPenggantian() {
        for (titik in 1..12) {
            val dir = tmp.newFolder()
            val db = siapkan(dir)
            var tahap = 0
            fun langkah() { if (++tahap == titik) throw Mati() }
            val j = JurnalTerkunci(db, ::langkah)
            try {
                j.mulai("lama")
                langkah() // reset penyimpanan aman
                db.writeText("baru")
                langkah() // sebelum komit metadata dan konfirmasi buka
                j.selesai()
                fail()
            } catch (_: Mati) { }
            val startup = JurnalTerkunci(db)
            if (titik <= 4) {
                assertFalse(startup.tertunda)
                periksa(dir)
            } else {
                periksa(File(dir, "terkunci-lama"))
                assertEquals(titik < 12, startup.tertunda)
                if (startup.tertunda) {
                    startup.mulai("ulang")
                    assertTrue(startup.tertunda)
                    db.writeText("baru")
                    startup.selesai()
                }
                assertEquals("baru", db.readText())
                assertFalse(startup.tertunda)
                periksa(File(dir, "terkunci-lama"))
            }
        }
    }

    @Test fun gagalSalinTidakMelepasSumberAtauMenimpaArsip() {
        for (titik in 1..4) {
            val dir = tmp.newFolder()
            val db = siapkan(dir)
            var n = 0
            try {
                JurnalTerkunci(db) { if (++n == titik) throw IOException() }.mulai("lama")
                fail()
            } catch (_: IOException) { }
            periksa(dir)
            assertFalse(JurnalTerkunci(db).tertunda)
            val arsip = File(dir, "terkunci-lama")
            assertTrue(arsip.mkdir())
            File(arsip, "pos").writeText("arsip")
            try {
                JurnalTerkunci(db).mulai("lama")
                fail()
            } catch (_: IllegalStateException) { }
            assertEquals("arsip", File(arsip, "pos").readText())
            periksa(dir)
        }
    }
}
