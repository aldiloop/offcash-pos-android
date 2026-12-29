package cv.offcash.pos.backup

import java.io.File

/**
 * Hanya untuk DB terkunci (kunci lama tidak dapat dipakai). Salin seluruh grup
 * dahulu. Penanda kosong menghalangi startup kosong sampai DB pengganti siap.
 * Jika proses mati, pengguna harus memilih ulang backup atau mengetik HAPUS.
 * Arsip tidak pernah dipakai ulang atau dihapus oleh percobaan berikutnya.
 */
internal class JurnalTerkunci(private val db: File, private val langkah: () -> Unit = {}) {
    private val tanda = File(db.path + ".locked-restore")
    val tertunda get() = tanda.exists()

    fun mulai(akhiran: String) {
        val sumber = listOf("", "-wal", "-shm", "-journal").map { File(db.path + it) }.filter { it.exists() }
        check(db.isFile || tertunda)
        if (sumber.isNotEmpty()) {
            val tujuan = File(db.parentFile, "terkunci-$akhiran")
            check(tujuan.mkdir())
            try {
                for (asal in sumber) {
                    asal.inputStream().use { input ->
                        File(tujuan, asal.name).outputStream().use { out ->
                            input.copyTo(out)
                            out.fd.sync()
                        }
                    }
                    langkah()
                }
            } catch (e: Exception) {
                // Belum ada sumber yang dilepas.
                tujuan.deleteRecursively()
                throw e
            }
        }
        if (!tertunda) check(tanda.createNewFile())
        langkah()
        for (asal in sumber) {
            check(asal.delete())
            langkah()
        }
    }

    fun selesai() {
        if (tertunda) check(tanda.delete())
        langkah()
    }
}
