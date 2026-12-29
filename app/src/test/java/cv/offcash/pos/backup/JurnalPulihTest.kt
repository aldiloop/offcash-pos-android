package cv.offcash.pos.backup

import java.io.File
import org.junit.*
import org.junit.rules.TemporaryFolder

class JurnalPulihTest {
    @get:Rule val tmp = TemporaryFolder()
    private class Mati : Error()

    @Test fun matiSaatPasangDanRollback() {
        val lama = mapOf("pin" to "A", "drive" to "akun", "izin" to "lama", "status" to "ok")
        val perubahan = mapOf("pin" to "B", "kode" to "C", "metadata" to "123|RETAIL|T", "printer" to "profil",
            "drive" to null, "izin" to null, "status" to null, "terakhir" to null)
        val akhir = 11 + perubahan.size
        for (putus in 1..akhir) for (ulang in 1..(perubahan.size + 6)) {
            val dir = tmp.newFolder()
            val db = File(dir, "db").apply { writeText("lama") }
            val wal = File(dir, "db-wal").apply { writeText("log") }
            val baru = File(dir, "baru").apply { writeText("baru") }
            val nilai = lama.toMutableMap()
            fun jurnal(batas: Int): JurnalPulih {
                var n = 0
                return JurnalPulih(db, nilai::get, { k,v -> if (v == null) nilai.remove(k) else nilai[k] = v }) {
                    if (++n == batas) throw Mati()
                }
            }
            try {
                val j = jurnal(putus)
                j.pasang(baru, perubahan)
                j.selesai()
            } catch (_: Mati) {}
            try { jurnal(ulang).pulihkan() } catch (_: Mati) {}
            jurnal(0).pulihkan()
            val komit = putus == akhir
            for ((k, v) in perubahan) Assert.assertEquals(if (komit) v else lama[k], nilai[k])
            Assert.assertEquals(if (komit) "baru" else "lama", db.readText())
            Assert.assertEquals(if (komit) "B" else "A", nilai["pin"])
            Assert.assertEquals(if (komit) "C" else null, nilai["kode"])
            if (!komit) Assert.assertEquals("log", wal.readText())
        }
    }
}
