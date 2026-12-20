package cv.offcash.pos.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kompatibilitas backup dari versi POS Pintar (vc8): nama file `pospintar-...posbak`
 * dan format `POSBAK` (PBKDF2-SHA256 + AES-256-GCM) tetap bisa dikenali dan dipulihkan
 * oleh OffCash POS, sementara ekspor baru memakai prefix `offcash-`.
 */
class BackupKompatibilitasTest {

    private class Staging : PenerimaPayload {
        var pembuka: PembukaBackup? = null
        val tabel = LinkedHashMap<String, MutableList<Array<Any?>>>()
        private var aktif: String? = null

        override fun pembuka(p: PembukaBackup) { pembuka = p }
        override fun mulaiTabel(s: SkemaTabel) { tabel[s.nama] = ArrayList(); aktif = s.nama }
        override fun baris(nilai: Array<Any?>) { tabel.getValue(aktif!!).add(nilai) }
        override fun selesaiTabel(nama: String) { aktif = null }
        override fun rahasia(isi: Map<String, String>) {}
    }

    private class AcakTetap : SecureRandom() {
        private var v = 0
        override fun nextBytes(bytes: ByteArray) {
            for (i in bytes.indices) bytes[i] = (v++).toByte()
        }
    }

    private fun buatBackupLama(): ByteArray {
        val bos = ByteArrayOutputStream()
        val pos = PosbakFormat.penulis(bos, "password-lama-123".toCharArray(), AcakTetap())
        val w = PenulisPayload(pos)
        w.tulisPembuka(PembukaBackup(12, "1.0.0", 1_733_300_000_000L))
        w.mulaiTabel(
            SkemaTabel(
                "outlets",
                "CREATE TABLE `outlets` (`id` TEXT NOT NULL, `nama` TEXT, PRIMARY KEY(`id`))",
                emptyList(),
                listOf("id", "nama"),
            ),
        )
        w.tulisBaris(arrayOf<Any?>("o1", "Toko Lama"))
        w.selesaiTabel()
        w.tulisRahasia(emptyMap())
        w.selesai("1.0.0", listOf(OutletRingkas("o1", "Toko Lama")))
        pos.selesai()
        pos.close()
        return bos.toByteArray()
    }

    @Test fun payloadBackupLamaBisaDipulihkan() {
        val file = buatBackupLama()
        assertEquals("POSBAK", String(file.copyOfRange(0, 6), Charsets.US_ASCII))
        val staging = Staging()
        val manifest = PosbakFormat.pembaca(ByteArrayInputStream(file), "password-lama-123".toCharArray()).use {
            PayloadPosbak.bacaSemua(it, staging)
        }
        assertEquals(12, manifest.versiSkema)
        assertEquals("Toko Lama", staging.tabel.getValue("outlets").single()[1])
    }

    @Test fun namaFileLamaDanBaruDikenaliRotasiOtomatis() {
        assertTrue(RotasiBackupOtomatis.milikOtomatis("pospintar-TKO-20261207-1830-otomatis.posbak"))
        assertTrue(RotasiBackupOtomatis.milikOtomatis("offcash-TKO-20261207-1830-otomatis.posbak"))
        assertFalse(RotasiBackupOtomatis.milikOtomatis("offcash-TKO-20261207-1830.posbak"))
        assertFalse(RotasiBackupOtomatis.milikOtomatis("lain-TKO-20261207-1830-otomatis.posbak"))
    }

    @Test fun namaInternalBaruTidakMemuatNamaLama() {
        assertEquals("offcash.db", cv.offcash.pos.data.AppDatabase.NAMA_FILE)
        assertEquals("offcash-pulihkan.db", BackupRestorer.NAMA_SEMENTARA)
    }
}
