package cv.offcash.pos.ui.navigation

import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.User
import cv.offcash.pos.util.Jam
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Pengguna yang sedang login. Tidak berisi PIN atau hash. */
data class Sesi(val userId: String, val nama: String, val peran: Peran, val outletId: String?)

/**
 * Sesi login (T5.5, R25-AC5). Satu instance per proses (AppContainer).
 *
 * - Kunci otomatis setelah tidak ada sentuhan selama timeout (default 15 menit, dari SettingsStore).
 * - Kunci TIDAK menghapus sesi maupun layar di bawahnya: MainActivity menampilkan layar PIN di
 *   atas NavHost sehingga keranjang dan isian layar tetap ada.
 * - [keluar] menghapus sesi (contoh setelah restore backup, R38-AC9); navigasi kembali ke login.
 *
 * [jamMonoton] memakai `SystemClock.elapsedRealtime` di aplikasi agar mengubah jam HP tidak
 * memperpanjang sesi.
 */
class SessionManager(
    private val scope: CoroutineScope,
    timeoutMenit: Flow<Int>,
    private val jamMonoton: Jam,
) : PenyediaSesi {

    private val _sesi = MutableStateFlow<Sesi?>(null)
    val sesi: StateFlow<Sesi?> = _sesi.asStateFlow()

    private val _peran = MutableStateFlow<Peran?>(null)
    override val peranAktif: StateFlow<Peran?> = _peran.asStateFlow()

    private val _terkunci = MutableStateFlow(false)
    val terkunci: StateFlow<Boolean> = _terkunci.asStateFlow()

    @Volatile
    private var timeoutMs: Long = TIMEOUT_DEFAULT_MS

    @Volatile
    private var aktivitasTerakhir: Long = 0L

    private var pemantau: Job? = null

    init {
        scope.launch {
            timeoutMenit.collect { menit -> timeoutMs = when (menit) {
                0 -> Long.MAX_VALUE
                in 1..120 -> menit * 60_000L
                else -> TIMEOUT_DEFAULT_MS
            } }
        }
    }

    fun masuk(user: User) {
        _sesi.value = Sesi(user.id, user.nama, user.peran, user.outletId)
        _peran.value = user.peran
        _terkunci.value = false
        aktivitasTerakhir = jamMonoton.sekarang()
        mulaiPemantau()
    }

    /**
     * Identitas pelaku untuk otorisasi di repository (perbaikan C-01): id pengguna yang login
     * lewat verifikasi PIN dan sesinya tidak terkunci; null bila tanpa sesi atau terkunci.
     */
    fun userIdTerautentikasi(): String? {
        periksaTimeout()
        return _sesi.value?.userId?.takeIf { !_terkunci.value }
    }

    fun masihAktif(awal: Sesi, user: User): Boolean =
        userIdTerautentikasi() == awal.userId && _sesi.value === awal && cocok(awal, user)

    private fun cocok(awal: Sesi, user: User) = user.id == awal.userId && user.peran == awal.peran &&
        user.outletId == awal.outletId && user.aktif && user.deletedAt == null

    fun bukaSetelahPin(awal: Sesi, user: User) {
        if (_sesi.value !== awal || !_terkunci.value) return
        if (cocok(awal, user)) bukaKunci() else keluar()
    }

    /** Buka kunci setelah PIN pengguna yang sama cocok. */
    private fun bukaKunci() {
        _terkunci.value = false
        aktivitasTerakhir = jamMonoton.sekarang()
    }

    fun kunciSekarang() {
        if (_sesi.value != null) _terkunci.value = true
    }

    fun keluar() {
        pemantau?.cancel()
        pemantau = null
        _sesi.value = null
        _peran.value = null
        _terkunci.value = false
    }

    /** Dipanggil setiap interaksi pengguna (MainActivity.onUserInteraction). Periksa sebelum memperbarui waktu agar sentuhan terlambat tidak memperpanjang sesi. */
    fun catatAktivitas() {
        if (_sesi.value == null || _terkunci.value) return
        val t = jamMonoton.sekarang()
        if (harusDikunci(t)) kunciSekarang() else aktivitasTerakhir = t
    }

    /** Kunci bila sudah melewati timeout. Dipanggil berkala dan saat aplikasi kembali ke depan. */
    fun periksaTimeout() {
        if (_sesi.value != null && !_terkunci.value && harusDikunci(jamMonoton.sekarang())) {
            _terkunci.value = true
        }
    }

    internal fun harusDikunci(sekarang: Long): Boolean = sekarang < aktivitasTerakhir || sekarang - aktivitasTerakhir >= timeoutMs

    private fun mulaiPemantau() {
        pemantau?.cancel()
        pemantau = scope.launch {
            while (isActive) {
                delay(INTERVAL_PERIKSA_MS)
                periksaTimeout()
            }
        }
    }

    companion object {
        const val TIMEOUT_DEFAULT_MS = 15 * 60_000L
        private const val INTERVAL_PERIKSA_MS = 5_000L
    }
}
