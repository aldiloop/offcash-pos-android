package cv.offcash.pos.backup

import android.content.Context
import android.net.Uri
import cv.offcash.pos.AppContainer
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bagian Android dari paket `.posbackup` (R49-AC3): file, foto, pengaturan printer. */
object PaketBackupAndroid {
    private const val FOLDER_SEMENTARA = "pulih_paket"
    private const val FOLDER_FOTO = "foto_produk"

    /** Ekspor paket ke [uri] (SAF). Mengembalikan manifest database bila berhasil. */
    suspend fun ekspor(context: Context, c: AppContainer, uri: Uri, password: CharArray): ManifestBackup = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, FOLDER_FOTO)
        var total = 0L
        val foto = linkedMapOf<String, ByteArray>()
        c.repositori.db.openHelper.readableDatabase.query(
            "SELECT DISTINCT fotoPath FROM products WHERE deletedAt IS NULL AND fotoPath IS NOT NULL"
        ).use { rows ->
            while (rows.moveToNext()) {
                val nama = rows.getString(0)
                val file = File(dir, nama)
                require(file.name == nama && file.length() in 1..(8L * 1024 * 1024))
                total += file.length()
                require(total <= PaketBackup.FOTO_MAKS && foto.size < 10000)
                foto[nama] = file.readBytes()
            }
        }
        val printer = c.printerStore.ambil()
        var manifest: ManifestBackup? = null
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: context.contentResolver.openOutputStream(uri, "w")
            ?: error("stream")
        PaketBackup.tulis(
            tujuan = out,
            password = password,
            versiApp = BackupExporter.versiAplikasi(context),
            dibuatPada = System.currentTimeMillis(),
            foto = foto,
            printer = printer,
        ) { tujuanData -> manifest = c.backupExporter.ekspor(tujuanData, password) }
        manifest!!.also { c.backupExporter.catatBerhasil(it) }
    }

    /** Salin paket pilihan ke cache (tetap terenkripsi) agar bisa dibaca dua kali. */
    suspend fun salinKeSementara(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, FOLDER_SEMENTARA).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val tujuan = File(dir, "paket.tmp")
        context.contentResolver.openInputStream(uri)?.use { masuk ->
            tujuan.outputStream().use { keluar ->
                val buf = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val n = masuk.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > PaketBackup.UKURAN_MAKS) throw PaketBackup.PaketRusakException("terlalu besar")
                    keluar.write(buf, 0, n)
                }
            }
        } ?: error("stream")
        tujuan
    }

    fun hapusSementara(context: Context) {
        File(context.cacheDir, FOLDER_SEMENTARA).listFiles()?.forEach { it.delete() }
    }

}
