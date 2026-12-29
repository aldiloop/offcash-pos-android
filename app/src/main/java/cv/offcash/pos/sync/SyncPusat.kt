package cv.offcash.pos.sync

import cv.offcash.pos.net.HasilHttp
import cv.offcash.pos.net.HttpClient
import cv.offcash.pos.net.JsonSederhana

/** Fixed tenant endpoint. Publishable key is public; a service-role key must never be in the APK. */
internal object SyncPusat {
    const val AUTH = "https://gdaehooywdvotcxwgmlc.supabase.co"
    const val URL = "$AUTH/functions/v1/offcash-sync"
    const val PUBLIC_KEY = "sb_publishable_fZKqrZ1MEe96DvjI7LjwwA_8ThR4nS4"
    fun header(url: String): Map<String, String> = if (url == URL) mapOf("apikey" to PUBLIC_KEY) else emptyMap()
}

internal class BuktiSync(val activationId: String, val activationCode: String) {
    override fun toString(): String = "BuktiSync(redacted)"
}

internal sealed interface LoginSync {
    class Berhasil(val jwt: String) : LoginSync {
        override fun toString(): String = "LoginSync(redacted)"
    }
    data object VerifikasiEmail : LoginSync
    data object Gagal : LoginSync
    data object Jaringan : LoginSync
}

internal sealed interface HasilDaftarSync {
    class Berhasil(val token: String, val kodePerangkat: String) : HasilDaftarSync {
        override fun toString(): String = "HasilDaftarSync(redacted)"
    }
    data object Lisensi : HasilDaftarSync
    data object Konflik : HasilDaftarSync
    data object Gagal : HasilDaftarSync
    data object Jaringan : HasilDaftarSync
}

/** Account login is one-time for provisioning. Credentials/JWT are not saved to preferences/logs. */
internal class ApiSyncPusat(private val http: HttpClient) {
    suspend fun masuk(email: String, password: String, daftar: Boolean = false): LoginSync {
        if (email.isBlank() || email.length > 254 || password.length !in 8..128) return LoginSync.Gagal
        val path = if (daftar) "/auth/v1/signup" else "/auth/v1/token?grant_type=password"
        return when (val r = http.post(SyncPusat.AUTH + path, mapOf("apikey" to SyncPusat.PUBLIC_KEY),
            JsonSederhana.tulis(mapOf("email" to email.trim(), "password" to password)))) {
            is HasilHttp.Ok -> {
                if (!r.respon.sukses) return LoginSync.Gagal
                val p = JsonSederhana.parseObjekAman(r.respon.isi) ?: return LoginSync.Gagal
                val jwt = JsonSederhana.str(p, "access_token")
                if (jwt != null && jwt.length <= 4096 && jwt.split('.').size == 3) LoginSync.Berhasil(jwt)
                else if (daftar) LoginSync.VerifikasiEmail else LoginSync.Gagal
            }
            else -> LoginSync.Jaringan
        }
    }

    suspend fun daftarkan(jwt: String, deviceId: String, bukti: BuktiSync): HasilDaftarSync {
        if (jwt.length > 4096 || jwt.split('.').size != 3 || deviceId.isBlank()) return HasilDaftarSync.Gagal
        val body = JsonSederhana.tulis(mapOf("deviceId" to deviceId,
            "activationId" to bukti.activationId, "activationCode" to bukti.activationCode))
        return when (val r = http.post(SyncPusat.URL + "/v1/provision",
            SyncPusat.header(SyncPusat.URL) + ("Authorization" to "Bearer $jwt"), body)) {
            is HasilHttp.Ok -> {
                if (!r.respon.sukses) return when (r.respon.kode) {
                    403 -> HasilDaftarSync.Lisensi
                    409 -> HasilDaftarSync.Konflik
                    else -> HasilDaftarSync.Gagal
                }
                val p = JsonSederhana.parseObjekAman(r.respon.isi) ?: return HasilDaftarSync.Gagal
                val token = JsonSederhana.str(p, "token") ?: return HasilDaftarSync.Gagal
                val kode = JsonSederhana.str(p, "deviceCode") ?: return HasilDaftarSync.Gagal
                if (!Regex("[a-f0-9]{64}").matches(token) || kode != "A1") return HasilDaftarSync.Gagal
                HasilDaftarSync.Berhasil(token, kode)
            }
            else -> HasilDaftarSync.Jaringan
        }
    }
}
