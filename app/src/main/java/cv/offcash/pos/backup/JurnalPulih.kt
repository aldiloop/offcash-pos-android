package cv.offcash.pos.backup

import java.io.*

/**
 * Semua panggilan di bawah mutex DatabaseManager, dengan DB tertutup saat menyalin.
 * Snapshot file SQLCipher tetap utuh sampai penanda komit dihapus. Nilai lama hanya
 * boleh disimpan oleh penyimpanan terenkripsi, tidak di file penanda.
 */
internal class JurnalPulih(
    private val db: File,
    private val baca: (String) -> String?,
    private val tulis: (String, String?) -> Unit,
    private val titik: (String) -> Unit = {},
) {
    private val tanda = File(db.path + ".restore-v1")
    private val cadangan = listOf("", "-wal", "-shm", "-journal").map {
        File(db.path + it) to File(db.path + ".restore-v1.old" + it)
    }
    private val kunci = "restore_journal_encrypted_v1"

    private fun salin(dari: File, tujuan: File) {
        dari.inputStream().use { input ->
            tujuan.outputStream().use { output -> input.copyTo(output); output.fd.sync() }
        }
    }

    fun pasang(baru: File, nilai: Map<String, String?>) {
        check(!tanda.exists() && db.isFile && baru.isFile)
        for ((asli, lama) in cadangan) {
            if (lama.exists()) check(lama.delete())
            if (asli.exists()) salin(asli, lama)
            titik("salin")
        }
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(nilai.size)
            for (nama in nilai.keys) {
                out.writeUTF(nama)
                val isi = baca(nama)
                out.writeBoolean(isi != null)
                if (isi != null) out.writeUTF(isi)
            }
        }
        tulis(kunci, java.util.Base64.getEncoder().encodeToString(bytes.toByteArray()))
        check(tanda.createNewFile())
        titik("mulai")
        for ((nama, isi) in nilai) { tulis(nama, isi); titik("pin") }
        for ((asli, _) in cadangan) {
            if (asli.exists()) check(asli.delete())
            titik("lepas")
        }
        check(baru.renameTo(db))
        titik("pasang")
    }

    fun pulihkan() {
        if (!tanda.exists()) return
        check(cadangan.first().second.isFile)
        val isi = java.util.Base64.getDecoder().decode(checkNotNull(baca(kunci)))
        DataInputStream(isi.inputStream()).use { input ->
            repeat(input.readInt()) {
                val nama = input.readUTF()
                tulis(nama, if (input.readBoolean()) input.readUTF() else null)
                titik("pin lama")
            }
        }
        for ((asli, lama) in cadangan) {
            if (lama.exists()) salin(lama, asli) else if (asli.exists()) check(asli.delete())
            titik("file lama")
        }
        selesai()
    }

    fun selesai() {
        check(tanda.delete())
        titik("komit")
        cadangan.forEach { it.second.delete() }
        runCatching { tulis(kunci, null) }
    }
}
