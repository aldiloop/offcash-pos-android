package cv.offcash.pos.backup

import java.io.File
import org.junit.*
import org.junit.rules.TemporaryFolder

class JurnalPulihTest {
    @get:Rule val tmp = TemporaryFolder()
    private class Mati : Error()

    @Test fun matiSaatPasangDanRollback() {
        for (putus in 1..13) for (ulang in 1..8) {
            val dir = tmp.newFolder()
            val db = File(dir, "db").apply { writeText("lama") }
            val wal = File(dir, "db-wal").apply { writeText("log") }
            val baru = File(dir, "baru").apply { writeText("baru") }
            val nilai = mutableMapOf("pin" to "A")
            fun jurnal(batas: Int): JurnalPulih {
                var n = 0
                return JurnalPulih(db, nilai::get, { k,v -> if (v == null) nilai.remove(k) else nilai[k] = v }) {
                    if (++n == batas) throw Mati()
                }
            }
            try {
                val j = jurnal(putus)
                j.pasang(baru, mapOf("pin" to "B","kode" to "C"))
                j.selesai()
            } catch (_: Mati) {}
            try { jurnal(ulang).pulihkan() } catch (_: Mati) {}
            jurnal(0).pulihkan()
            val komit = putus == 13
            Assert.assertEquals(if (komit) "baru" else "lama", db.readText())
            Assert.assertEquals(if (komit) "B" else "A", nilai["pin"])
            Assert.assertEquals(if (komit) "C" else null, nilai["kode"])
            if (!komit) Assert.assertEquals("log", wal.readText())
        }
    }
}
