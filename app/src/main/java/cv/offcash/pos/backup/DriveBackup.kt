package cv.offcash.pos.backup

import android.accounts.Account
import android.content.Context
import androidx.work.*
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import cv.offcash.pos.AppContainer
import cv.offcash.pos.BuildConfig
import cv.offcash.pos.OffCashPosApp
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.crypto.DatabaseManager
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.*
import java.net.*
import java.security.MessageDigest

/** Hanya aplikasi di akun yang dipilih dapat membaca appDataFolder. Tidak menyimpan token. */
internal object DriveBackup {
    const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val AKUN = "drive_account_v1"
    const val PEMILIK = "drive_owner_v1"
    const val SANDI = "drive_recovery_v1"
    const val STATUS = "drive_status_v1"
    const val TERAKHIR = "drive_success_v1"
    const val KERJA = "drive-offcash"
    private const val API = "https://www.googleapis.com/"
    private const val LIMIT = 256L * 1024 * 1024
    internal fun tersedia(client: String, demo: Boolean): Boolean =
        !demo && client.matches(Regex("[0-9]+-[A-Za-z0-9_-]+[.]apps[.]googleusercontent[.]com"))
    val aktif get() = tersedia(BuildConfig.DRIVE_CLIENT, BuildConfig.IS_DEMO)
    val mutex = Mutex()

    suspend fun pemilik(c: AppContainer): String {
        check(aktif && c.settingsStore.premium())
        val id = checkNotNull(c.sessionManager.userIdTerautentikasi())
        check(c.sessionManager.peranAktif.value == Peran.OWNER)
        check(c.repositori.auth.ownerAktif().singleOrNull()?.id == id)
        return id
    }

    suspend fun izin(context: Context, email: String) =
        Identity.getAuthorizationClient(context).authorize(AuthorizationRequest.builder()
            .setAccount(Account(email, "com.google"))
            .setRequestedScopes(listOf(Scope(SCOPE))).build()).await()

    fun jadwalkan(c: AppContainer) {
        val kerja = OneTimeWorkRequestBuilder<DriveWorker>().setConstraints(
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(c.appContext).enqueueUniqueWork(KERJA, ExistingWorkPolicy.APPEND_OR_REPLACE, kerja)
    }

    fun lepas(c: AppContainer) {
        val s = c.secureStore
        s.hapus(PEMILIK)
        WorkManager.getInstance(c.appContext).cancelUniqueWork(KERJA)
        for (k in listOf(AKUN, SANDI, STATUS, TERAKHIR)) s.hapus(k)
    }

    class IzinUlang : Exception()
    class GagalTetap : Exception()
    private fun <T> akses(token: String, path: String, aksi: (HttpURLConnection) -> T): T {
        val h = URL(API + path).openConnection() as HttpURLConnection
        return try {
            h.connectTimeout = 15000
            h.readTimeout = 45000
            h.instanceFollowRedirects = false
            h.useCaches = false
            h.setRequestProperty("Authorization", "Bearer $token")
            h.setRequestProperty("Accept-Encoding", "identity")
            aksi(h)
        } finally { h.disconnect() }
    }

    private fun HttpURLConnection.periksa() {
        when (responseCode) {
            in 200..299 -> Unit
            401, 403 -> throw IzinUlang()
            408, 429, in 500..599 -> throw IOException()
            else -> throw GagalTetap()
        }
    }

    private fun HttpURLConnection.json(): JSONObject {
        periksa()
        return JSONObject(inputStream.bufferedReader().use { it.readText() })
    }

    private fun sha(f: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { stream ->
            val buf = ByteArray(65536)
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun kirim(token: String, f: File) {
        if (f.length() !in 1..LIMIT) throw GagalTetap()
        val hash = sha(f)
        akses(token, "upload/drive/v3/files?uploadType=multipart&fields=id,size,sha256Checksum") { h ->
            val batas = java.util.UUID.randomUUID().toString()
            val awal = ("--$batas\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n" +
                """{"name":"OffCash-v1.posbak","parents":["appDataFolder"]}""" +
                "\r\n--$batas\r\nContent-Type: application/octet-stream\r\n\r\n").toByteArray()
            val akhir = "\r\n--$batas--\r\n".toByteArray()
            h.requestMethod = "POST"
            h.doOutput = true
            h.setFixedLengthStreamingMode(awal.size + f.length() + akhir.size)
            h.setRequestProperty("Content-Type", "multipart/related; boundary=$batas")
            h.outputStream.buffered().use { out ->
                out.write(awal)
                f.inputStream().use { it.copyTo(out) }
                out.write(akhir)
            }
            val hasil = h.json()
            check(hasil.getString("id").isNotBlank() && hasil.getLong("size") == f.length() &&
                hasil.getString("sha256Checksum") == hash)
        }
    }

    fun unduhTerbaru(token: String, f: File) {
        val meta = akses(token, "drive/v3/files?spaces=appDataFolder&q=trashed%3Dfalse%20and%20name%3D%27OffCash-v1.posbak%27&orderBy=createdTime%20desc&pageSize=1&fields=files(id,size,sha256Checksum)") {
            it.json().getJSONArray("files").getJSONObject(0)
        }
        val id = meta.getString("id")
        val panjang = meta.getLong("size")
        require(id.matches(Regex("[A-Za-z0-9_-]+")) && panjang in 1..LIMIT)
        akses(token, "drive/v3/files/$id?alt=media") { h ->
            h.periksa()
            h.inputStream.use { input ->
                f.outputStream().use { out ->
                    val buf = ByteArray(65536)
                    var n = 0L
                    while (true) {
                        val count = input.read(buf)
                        if (count < 0) break
                        n += count
                        require(n <= panjang)
                        out.write(buf, 0, count)
                    }
                    require(n == panjang)
                }
            }
        }
        check(sha(f) == meta.getString("sha256Checksum"))
    }
}

class DriveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val c = (applicationContext as OffCashPosApp).container
        val s = c.secureStore
        val d = DriveBackup
        if (!d.aktif) return@withContext Result.success()
        d.mutex.withLock {
            val f = File(applicationContext.cacheDir, "drive-upload.tmp")
            try {
                val id = s.ambilString(d.PEMILIK) ?: return@withLock Result.success()
                val email = checkNotNull(s.ambilString(d.AKUN))
                check(c.settingsStore.premium() && c.databaseManager.buka() is DatabaseManager.Status.Siap)
                check(c.repositori.auth.ownerAktif().singleOrNull()?.id == id)
                val izin = d.izin(applicationContext, email)
                if (izin.hasResolution() || d.SCOPE !in izin.grantedScopes) throw DriveBackup.IzinUlang()
                val token = izin.accessToken ?: throw DriveBackup.IzinUlang()
                val sandi = checkNotNull(s.ambilString(d.SANDI)).toCharArray()
                try {
                    f.outputStream().use { c.backupExporter.ekspor(it, sandi, drive = true) }
                } finally { sandi.fill(0.toChar()) }
                ensureActive()
                check(c.settingsStore.premium() && s.ambilString(d.PEMILIK) == id && s.ambilString(d.AKUN) == email)
                d.kirim(token, f)
                s.simpanString(d.TERAKHIR, System.currentTimeMillis().toString())
                s.simpanString(d.STATUS, "Cadangan terverifikasi di Drive.")
                Result.success()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val ulang = (e is IOException || (e is com.google.android.gms.common.api.ApiException &&
                    e.statusCode == 7)) && runAttemptCount < 4
                val pesan = when {
                    ulang -> "Jaringan bermasalah. Akan dicoba lagi."
                    e is DriveBackup.IzinUlang -> "Izin Google dicabut. Hubungkan ulang."
                    else -> "Backup Drive gagal. Periksa paket, izin dan ruang Drive."
                }
                runCatching { s.simpanString(d.STATUS, pesan) }
                if (ulang) Result.retry() else Result.failure()
            } finally { f.delete() }
        }
    }
}
