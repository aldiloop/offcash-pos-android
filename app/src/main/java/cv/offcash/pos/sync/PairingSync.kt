package cv.offcash.pos.sync

import cv.offcash.pos.net.HasilHttp
import cv.offcash.pos.net.HttpClient
import cv.offcash.pos.net.JsonSederhana
import java.net.URI

/** QR hanya membawa alamat HTTPS dan undangan sekali pakai, bukan token server. */
internal object KodePairing {
    private val pola = Regex("[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{10}")
    private const val PREFIX = "OFFCASH-PAIR1"
    fun normal(v: String): String = v.filterNot { it == ' ' || it == '-' }.uppercase()
    fun valid(v: String): Boolean = pola.matches(normal(v))
    fun server(v: String): String? = runCatching {
        val u = URI(v.trim().removeSuffix("/"))
        check(u.scheme == "https" && u.host != null && u.userInfo == null &&
            (u.rawPath.isNullOrEmpty() || u.rawPath == "/" || u.toString() == SyncPusat.URL) &&
            u.rawQuery == null && u.rawFragment == null &&
            (u.port == -1 || u.port in 1..65535) && v.length <= 240)
        u.toString().removeSuffix("/")
    }.getOrNull()

    class Alamat(val url: String, val kode: String) {
        override fun toString(): String = "AlamatPairing(redacted)"
    }
    fun qr(url: String, kode: String): String? {
        val alamat = server(url) ?: return null
        if (!valid(kode)) return null
        return "$PREFIX|$alamat|${normal(kode)}"
    }
    fun baca(teks: String): Alamat? {
        if (teks.length > 300) return null
        val bagian = teks.trim().split('|')
        if (bagian.size != 3 || bagian[0] != PREFIX) return null
        val url = server(bagian[1]) ?: return null
        if (!valid(bagian[2])) return null
        return Alamat(url, normal(bagian[2]))
    }
}

internal sealed interface HasilPairing {
    class Undangan(
        val kode: String, val kadaluarsa: Long, val url: String,
        private val mulaiMs: Long,
    ) : HasilPairing {
        // Rotasi atau jam lokal mundur tidak boleh memulai ulang hitung mundur.
        // Server tetap memutuskan apakah undangan sudah dipakai atau kedaluwarsa.
        fun sisaDetik(monotonMs: Long, waktuMs: Long): Int {
            if (monotonMs < mulaiMs || waktuMs >= kadaluarsa || waktuMs < 0) return 0
            val sisa = minOf(kadaluarsa - waktuMs, 300_000L - (monotonMs - mulaiMs))
            return ((sisa.coerceAtLeast(0) + 999) / 1000).toInt()
        }

        override fun toString() = "UndanganPairing(redacted)"
    }
    class Terhubung(val token: String, val kodePerangkat: String) : HasilPairing {
        override fun toString() = "TerhubungPairing(redacted)"
    }
    enum class Gagal : HasilPairing { INPUT, OUTLET, AKSES, KODE, BATAS, SERVER, JARINGAN }
}

/** Server milik Owner. Semua undangan diredeem satu kali oleh server (bukan validasi lokal). */
internal class PairingSyncApi(
    private val http: HttpClient,
    private val monoton: () -> Long = { android.os.SystemClock.elapsedRealtime() },
) {
    private fun galat(kode: Int): HasilPairing.Gagal = when (kode) {
        401, 403 -> HasilPairing.Gagal.AKSES
        404 -> HasilPairing.Gagal.KODE
        409 -> HasilPairing.Gagal.OUTLET
        429 -> HasilPairing.Gagal.BATAS
        else -> HasilPairing.Gagal.SERVER
    }
    private fun outletSama(obj: Map<String, Any?>, lokal: List<String>): Boolean =
        (obj["outletIds"] as? List<*>)?.let { it.size == lokal.size && it.all { id -> id is String } && it.toSet() == lokal.toSet() } == true

    suspend fun cabut(k: KonfigurasiSync, kode: String): Boolean {
        val url = KodePairing.server(k.urlDasar) ?: return false
        if (kode == k.kodePerangkat || !kode.matches(Regex("[A-Z0-9]{2}"))) return false
        val respon = http.post("$url/v1/pairing/revoke",
            SyncPusat.header(url) + mapOf("Authorization" to "Bearer ${k.token}", "X-Device-Id" to k.deviceId),
            JsonSederhana.tulis(mapOf("deviceCode" to kode))) as? HasilHttp.Ok ?: return false
        if (!respon.respon.sukses) return false
        val obj = JsonSederhana.parseObjekAman(respon.respon.isi) ?: return false
        return JsonSederhana.str(obj, "deviceCode") == kode && JsonSederhana.bool(obj, "revoked") == true
    }

    suspend fun undang(konfigurasi: KonfigurasiSync, outlet: List<String>): HasilPairing {
        val url = KodePairing.server(konfigurasi.urlDasar) ?: return HasilPairing.Gagal.INPUT
        if (outlet.isEmpty()) return HasilPairing.Gagal.OUTLET
        val mulai = monoton()
        val body = JsonSederhana.tulis(mapOf("outletIds" to outlet))
        return when (val h = http.post("$url/v1/pairing/invite",
            SyncPusat.header(url) + mapOf("Authorization" to "Bearer ${konfigurasi.token}", "X-Device-Id" to konfigurasi.deviceId), body)) {
            is HasilHttp.Ok -> {
                if (!h.respon.sukses) return galat(h.respon.kode)
                val obj = JsonSederhana.parseObjekAman(h.respon.isi) ?: return HasilPairing.Gagal.SERVER
                val kode = JsonSederhana.str(obj, "code") ?: return HasilPairing.Gagal.SERVER
                val habis = JsonSederhana.num(obj, "expiresAt") ?: return HasilPairing.Gagal.SERVER
                if (!KodePairing.valid(kode) || habis <= 0 || !outletSama(obj, outlet)) return HasilPairing.Gagal.SERVER
                HasilPairing.Undangan(KodePairing.normal(kode), habis, url, mulai)
            }
            else -> HasilPairing.Gagal.JARINGAN
        }
    }

    suspend fun sambung(urlInput: String, kode: String, deviceId: String, outlet: List<String>, bukti: BuktiSync? = null): HasilPairing {
        val url = KodePairing.server(urlInput) ?: return HasilPairing.Gagal.INPUT
        if (!KodePairing.valid(kode) || deviceId.isBlank()) return HasilPairing.Gagal.INPUT
        if (outlet.isEmpty()) return HasilPairing.Gagal.OUTLET
        // Never send activation evidence to a custom/self-hosted server.
        val ekstra = if (url == SyncPusat.URL) {
            if (bukti == null) return HasilPairing.Gagal.AKSES
            mapOf("activationId" to bukti.activationId, "activationCode" to bukti.activationCode)
        } else emptyMap()
        val body = JsonSederhana.tulis(mapOf("code" to KodePairing.normal(kode), "deviceId" to deviceId, "outletIds" to outlet) + ekstra)
        return when (val h = http.post("$url/v1/pairing/redeem", header = SyncPusat.header(url), body = body)) {
            is HasilHttp.Ok -> {
                if (!h.respon.sukses) return galat(h.respon.kode)
                val obj = JsonSederhana.parseObjekAman(h.respon.isi) ?: return HasilPairing.Gagal.SERVER
                val token = JsonSederhana.str(obj, "token") ?: return HasilPairing.Gagal.SERVER
                val perangkat = JsonSederhana.str(obj, "deviceCode") ?: return HasilPairing.Gagal.SERVER
                if (!Regex("[A-Za-z0-9_-]{40,128}").matches(token) || !Regex("[A-Z0-9]{2}").matches(perangkat) ||
                    !outletSama(obj, outlet)) return HasilPairing.Gagal.SERVER
                HasilPairing.Terhubung(token, perangkat)
            }
            else -> HasilPairing.Gagal.JARINGAN
        }
    }
}
