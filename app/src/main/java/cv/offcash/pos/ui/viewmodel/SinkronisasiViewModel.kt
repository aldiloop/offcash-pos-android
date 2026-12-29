package cv.offcash.pos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cv.offcash.pos.AppContainer
import cv.offcash.pos.R
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.Permission
import cv.offcash.pos.data.RoleGuard
import cv.offcash.pos.sync.HasilTesKoneksi
import cv.offcash.pos.sync.ApiSyncPusat
import cv.offcash.pos.sync.BuktiSync
import cv.offcash.pos.sync.HasilDaftarSync
import cv.offcash.pos.sync.LoginSync
import cv.offcash.pos.sync.SyncPusat
import cv.offcash.pos.sync.PemrosesAntrean
import cv.offcash.pos.sync.PendaftaranAwal
import cv.offcash.pos.sync.RestSyncApi
import cv.offcash.pos.sync.KodePairing
import cv.offcash.pos.sync.HasilPairing
import cv.offcash.pos.sync.PairingSyncApi
import cv.offcash.pos.sync.KonfigurasiSync
import cv.offcash.pos.util.idBaru
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SinkronisasiState(
    val url: String = "",
    val tokenInput: String = "",
    val tokenTersimpan: String? = null,
    val kode: String = "",
    val aktif: Boolean = false,
    val sedangTes: Boolean = false,
    val tesOk: Boolean = false,
    val selisihJamMs: Long? = null,
    val sedangAktifkan: Boolean = false,
    /** Jumlah entri yang didaftarkan push awal (T10A.10); null = belum pernah diaktifkan. */
    val jumlahDidaftarkan: Int? = null,
    val tampilHapus: Boolean = false,
    val sedangKirimUlang: Boolean = false,
    val pesan: Int? = null,
    val sedangPairing: Boolean = false,
    val perangkatTambahan: Boolean = false,
    val sedangMasukPusat: Boolean = false,
    val pesanMasukPusat: Int? = null,
)

data class SinkronisasiStatus(
    val statusTerakhir: String?,
    val syncTerakhir: Long?,
    val jumlahPending: Int,
    val jumlahDitolak: Int,
    /** Alasan penolakan terbaru dari server (tanpa awalan "DITOLAK: "), null bila tidak ada. */
    val alasanDitolak: String? = null,
)

/**
 * Pengaturan → Sinkronisasi (T10A.10–T10A.11, R44). Hanya Owner (R44-AC1, RoleGuard
 * PENGATURAN_SINKRONISASI; guard navigasi juga memeriksa).
 *
 * Alur: isi URL + token + kode → "Tes Koneksi" (GET /v1/health) → bila berhasil, tombol
 * "Aktifkan" menyala → aktivasi menyimpan konfigurasi, mendaftarkan semua data ke antrean
 * (initial push, T10A.10), lalu menjadwalkan SyncWorker. Token tidak pernah ditampilkan utuh
 * dan tidak pernah masuk pesan/log (R44-AC6).
 */
class SinkronisasiViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val konfigurasiSync = container.konfigurasiSync
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    fun boleh(izin: Permission): Boolean = sesi.userIdTerautentikasi() != null && RoleGuard.boleh(sesi.peranAktif.value, izin)

    private val _state = MutableStateFlow(SinkronisasiState())
    val state: StateFlow<SinkronisasiState> = _state.asStateFlow()
    private val _undangan = MutableStateFlow<HasilPairing.Undangan?>(null)
    internal val undangan = _undangan.asStateFlow()

    fun tutupUndangan() { _undangan.value = null }
    private fun pesanPairing(g: HasilPairing.Gagal): Int = when (g) {
        HasilPairing.Gagal.INPUT -> R.string.sync_pair_input
        HasilPairing.Gagal.OUTLET -> R.string.sync_pair_outlet
        HasilPairing.Gagal.AKSES -> R.string.sync_pair_akses
        HasilPairing.Gagal.KODE -> R.string.sync_pair_kode_gagal
        HasilPairing.Gagal.BATAS -> R.string.sync_pair_batas
        HasilPairing.Gagal.SERVER -> R.string.sync_pair_server
        HasilPairing.Gagal.JARINGAN -> R.string.sync_pair_jaringan
    }
    private suspend fun bolehPairing() = sesi.userIdTerautentikasi() != null && boleh(Permission.PENGATURAN_SINKRONISASI) && settings.premium()
    private suspend fun dataSiapPairing(): Boolean {
        val db = container.repositori.db
        return db.outletDao().daftarId().all { id ->
            db.shiftDao().daftarShift(id).none { it.selesai == null } &&
                db.orderDao().jumlahBillTerbuka(id) == 0
        }
    }

    private suspend fun buktiPusat(): BuktiSync? {
        val d = settings.dataMasaAktivasi.first()
        val kode = d.kode ?: return null
        if (settings.identitas(d) == null || !settings.premium()) return null
        return BuktiSync(settings.idPerangkatAktivasi, kode)
    }

    fun hapusPesanPusat() = _state.update { it.copy(pesanMasukPusat = null) }

    /** Once per primary device: verified cloud account + signed activation, fixed endpoint.
     * Password and JWT remain in memory for this request only. No manual URL/token required. */
    fun hubungkanPusat(email: String, password: String, daftar: Boolean = false) {
        val s = _state.value
        if (s.aktif || s.sedangPairing || s.sedangTes || s.sedangAktifkan || s.sedangMasukPusat) return
        _state.update { it.copy(sedangMasukPusat = true, pesanMasukPusat = null) }
        viewModelScope.launch {
            try {
                if (!bolehPairing()) {
                    _state.update { it.copy(pesanMasukPusat = R.string.sync_pair_akses) }; return@launch
                }
                val bukti = buktiPusat() ?: run {
                    _state.update { it.copy(pesanMasukPusat = R.string.sync_pusat_lisensi) }; return@launch
                }
                if (!dataSiapPairing()) {
                    _state.update { it.copy(pesanMasukPusat = R.string.sync_pair_shift) }; return@launch
                }
                // Never overwrite an existing different server configuration.
                val awal = konfigurasiSync.baca()
                if (awal != null && awal.urlDasar != SyncPusat.URL || settings.syncPerangkatTambahan.first()) {
                    _state.update { it.copy(pesanMasukPusat = R.string.sync_pusat_konfigurasi_lama) }; return@launch
                }
                val api = ApiSyncPusat(container.httpClient)
                val login = api.masuk(email, password, daftar)
                val jwt = when (login) {
                    is LoginSync.Berhasil -> login.jwt
                    LoginSync.VerifikasiEmail -> { _state.update { it.copy(pesanMasukPusat = R.string.sync_pusat_verifikasi_email) }; return@launch }
                    LoginSync.Jaringan -> { _state.update { it.copy(pesanMasukPusat = R.string.sync_pair_jaringan) }; return@launch }
                    LoginSync.Gagal -> { _state.update { it.copy(pesanMasukPusat = R.string.sync_pusat_masuk_gagal) }; return@launch }
                }
                if (!bolehPairing() || settings.syncAktif.first()) return@launch
                val deviceId = settings.syncDeviceId.first() ?: idBaru().also { settings.setSyncDeviceId(it) }
                val h = api.daftarkan(jwt, deviceId, bukti)
                if (h !is HasilDaftarSync.Berhasil) {
                    _state.update { it.copy(pesanMasukPusat = when (h) {
                        HasilDaftarSync.Lisensi -> R.string.sync_pusat_lisensi
                        HasilDaftarSync.Konflik -> R.string.sync_pusat_konflik
                        HasilDaftarSync.Jaringan -> R.string.sync_pair_jaringan
                        else -> R.string.sync_pair_server
                    }) }
                    return@launch
                }
                val k = KonfigurasiSync(SyncPusat.URL, h.token, deviceId, h.kodePerangkat)
                if (!bolehPairing() || !dataSiapPairing() || settings.syncAktif.first() ||
                    RestSyncApi(container.httpClient, k, settings::premium).tesKoneksi() !is HasilTesKoneksi.Ok) {
                    _state.update { it.copy(pesanMasukPusat = R.string.sync_pair_server) }; return@launch
                }
                // Registration idempotent; if app stops here, retry with same cloud account + license.
                val jumlah = PendaftaranAwal(container.repositori.db).daftarkanSemua(System.currentTimeMillis())
                if (!bolehPairing() || settings.syncAktif.first()) return@launch
                konfigurasiSync.simpanUrl(k.urlDasar)
                konfigurasiSync.simpanKode(k.kodePerangkat)
                konfigurasiSync.simpanToken(k.token)
                settings.setSyncPerangkatTambahan(false)
                settings.setSyncAktif(true)
                if (!settings.syncAktif.first()) throw IllegalStateException("Sync inactive")
                container.terapkanSyncSekarang()
                container.jadwalkanSyncSekali()
                _state.update { it.copy(url = k.urlDasar, kode = k.kodePerangkat, tokenInput = "",
                    tokenTersimpan = konfigurasiSync.empatTerakhirToken(), aktif = true, perangkatTambahan = false,
                    tesOk = true, jumlahDidaftarkan = jumlah, pesan = R.string.sync_pusat_siap) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _state.update { it.copy(pesanMasukPusat = R.string.sync_pair_server) } }
            finally { _state.update { it.copy(sedangMasukPusat = false) } }
        }
    }

    fun cabut(kode: String) {
        if (_state.value.sedangPairing) return
        _state.update { it.copy(sedangPairing = true) }
        viewModelScope.launch {
            val ok = try {
                val k = konfigurasiSync.baca()
                k != null && settings.syncAktif.first() && !settings.syncPerangkatTambahan.first() &&
                    bolehPairing() && PairingSyncApi(container.httpClient).cabut(k, kode)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { false }
            if (ok) tutupUndangan()
            _state.update { it.copy(sedangPairing = false, pesan = if (ok) R.string.sync_dicabut else R.string.sync_gagal_cabut) }
        }
    }

    fun buatUndangan() {
        if (_state.value.sedangPairing) return
        _state.update { it.copy(sedangPairing = true) }
        viewModelScope.launch {
            try {
                if (!bolehPairing() || !settings.syncAktif.first() || settings.syncPerangkatTambahan.first()) {
                    _state.update { it.copy(pesan = R.string.sync_pair_akses) }; return@launch
                }
                if (!dataSiapPairing()) {
                    _state.update { it.copy(pesan = R.string.sync_pair_shift) }; return@launch
                }
                val dao = container.repositori.db.syncDao()
                if (dao.observeJumlahPending().first() != 0 || dao.observeJumlahDitolak().first() != 0) {
                    _state.update { it.copy(pesan = R.string.sync_pair_pending) }; return@launch
                }
                val k = konfigurasiSync.baca() ?: run {
                    _state.update { it.copy(pesan = R.string.sync_pair_server) }; return@launch
                }
                when (val hasil = PairingSyncApi(container.httpClient).undang(k, container.repositori.db.outletDao().daftarId())) {
                    is HasilPairing.Undangan -> _undangan.value = hasil
                    is HasilPairing.Gagal -> _state.update { it.copy(pesan = pesanPairing(hasil)) }
                    else -> _state.update { it.copy(pesan = R.string.sync_pair_server) }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _state.update { it.copy(pesan = R.string.sync_pair_server) } }
            finally { _state.update { it.copy(sedangPairing = false) } }
        }
    }

    /** The server checks the exact outlet IDs before spending the invite. No local records
     * are removed or re-registered with fresh timestamps; existing queue is preserved. */
    fun sambungPairing(urlInput: String, kode: String) {
        if (_state.value.sedangPairing || _state.value.sedangTes || _state.value.sedangAktifkan) return
        val url = KodePairing.server(urlInput)
        if (url == null || !KodePairing.valid(kode)) {
            _state.update { it.copy(pesan = R.string.sync_pair_input) }; return
        }
        _state.update { it.copy(sedangPairing = true) }
        viewModelScope.launch {
            try {
                if (!bolehPairing() || settings.syncAktif.first() || konfigurasiSync.empatTerakhirToken() != null) {
                    _state.update { it.copy(pesan = R.string.sync_pair_akses) }; return@launch
                }
                if (!dataSiapPairing()) {
                    _state.update { it.copy(pesan = R.string.sync_pair_shift) }; return@launch
                }
                val antrean = container.repositori.db.syncDao()
                if (antrean.observeJumlahPending().first() != 0 || antrean.observeJumlahDitolak().first() != 0) {
                    _state.update { it.copy(pesan = R.string.sync_pair_pending) }
                    return@launch
                }
                val deviceId = settings.syncDeviceId.first() ?: idBaru().also { settings.setSyncDeviceId(it) }
                val db = container.repositori.db
                val bukti = if (url == SyncPusat.URL) buktiPusat() ?: run {
                    _state.update { it.copy(pesan = R.string.sync_pusat_lisensi) }; return@launch
                } else null
                when (val hasil = PairingSyncApi(container.httpClient).sambung(url, kode, deviceId, db.outletDao().daftarId(), bukti)) {
                    is HasilPairing.Terhubung -> {
                        // Never write credentials/reroute sync until the new token and device code
                        // are confirmed, and role/entitlement is still valid.
                        val k = KonfigurasiSync(url, hasil.token, deviceId, hasil.kodePerangkat)
                        if (!bolehPairing() || RestSyncApi(container.httpClient, k, settings::premium).tesKoneksi() !is HasilTesKoneksi.Ok) {
                            _state.update { it.copy(pesan = R.string.sync_pair_server) }; return@launch
                        }
                        if (!bolehPairing() || !dataSiapPairing() || antrean.observeJumlahPending().first() != 0 ||
                            antrean.observeJumlahDitolak().first() != 0) {
                            _state.update { it.copy(pesan = R.string.sync_pair_pending) }
                            return@launch
                        }
                        db.syncDao().resetCursorPairing()
                        konfigurasiSync.simpanUrl(url)
                        konfigurasiSync.simpanKode(hasil.kodePerangkat)
                        konfigurasiSync.simpanToken(hasil.token)
                        settings.setSyncPerangkatTambahan(true)
                        settings.setSyncAktif(true)
                        if (!settings.syncAktif.first()) throw IllegalStateException("Sync inactive")
                        container.terapkanSyncSekarang()
                        container.jadwalkanSyncSekali()
                        _state.update { it.copy(url = url, kode = hasil.kodePerangkat, tokenInput = "",
                            tokenTersimpan = konfigurasiSync.empatTerakhirToken(), aktif = true, perangkatTambahan = true,
                            tesOk = true, pesan = R.string.sync_pair_berhasil) }
                    }
                    is HasilPairing.Gagal -> _state.update { it.copy(pesan = pesanPairing(hasil)) }
                    else -> _state.update { it.copy(pesan = R.string.sync_pair_server) }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _state.update { it.copy(pesan = R.string.sync_pair_server) } }
            finally { _state.update { it.copy(sedangPairing = false) } }
        }
    }

    // Jumlah ditolak + alasan dibaca langsung dari antrean (entri diparkir, R44-AC5).
    val status: StateFlow<SinkronisasiStatus> = kotlinx.coroutines.flow.combine(
        settings.syncStatusTerakhir,
        settings.syncTerakhir,
        container.repositori.db.syncDao().observeJumlahPending(),
        container.repositori.db.syncDao().observeJumlahDitolak(),
        container.repositori.db.syncDao().observeAlasanDitolakTerakhir(),
    ) { statusTerakhir, syncTerakhir, pending, ditolak, alasan ->
        SinkronisasiStatus(
            statusTerakhir, syncTerakhir, pending, ditolak,
            alasan?.removePrefix(PemrosesAntrean.AWALAN_DITOLAK)?.trim()?.takeIf { it.isNotEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SinkronisasiStatus(null, null, 0, 0))

    init {
        viewModelScope.launch {
            val url = settings.syncUrl.first() ?: ""
            val kode = settings.syncKodePerangkat.first() ?: ""
            val aktif = settings.syncAktif.first()
            val tambahan = settings.syncPerangkatTambahan.first()
            _state.update {
                it.copy(
                    url = url, kode = kode, aktif = aktif, perangkatTambahan = tambahan,
                    tokenTersimpan = konfigurasiSync.empatTerakhirToken(),
                )
            }
        }
    }

    fun ubahUrl(v: String) = _state.update { it.copy(url = v, tesOk = false) }
    fun ubahToken(v: String) = _state.update { it.copy(tokenInput = v, tesOk = false) }
    fun ubahKode(v: String) = _state.update { it.copy(kode = v.uppercase().filter { c -> c.isLetterOrDigit() }.take(2), tesOk = false) }
    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }
    fun tampilHapus(v: Boolean) = _state.update { it.copy(tampilHapus = v) }

    private fun validasi(): Int? {
        val s = _state.value
        if (s.url.isBlank()) return R.string.sync_url_kosong
        if (!s.url.trim().startsWith("https://")) return R.string.sync_url_harus_https
        if (s.tokenInput.isBlank() && s.tokenTersimpan == null) return R.string.sync_token_kosong
        if (s.kode.length != 2) return R.string.sync_kode_tidak_valid
        return null
    }

    /** Simpan URL/kode/token (tanpa mengaktifkan), lalu GET /v1/health (R44-AC1). */
    fun tesKoneksi() {
        if (_state.value.aktif || _state.value.sedangPairing || !boleh(Permission.PENGATURAN_SINKRONISASI)) return
        val galat = validasi()
        if (galat != null) {
            _state.update { it.copy(pesan = galat) }
            return
        }
        if (_state.value.sedangTes) return
        _state.update { it.copy(sedangTes = true, selisihJamMs = null) }
        viewModelScope.launch {
            try {
                if (!settings.premium()) { _state.update { it.copy(sedangTes = false, pesan = R.string.sync_pair_akses) }; return@launch }
                val s = _state.value
                konfigurasiSync.simpanUrl(s.url.trim().removeSuffix("/"))
                konfigurasiSync.simpanKode(s.kode)
                if (s.tokenInput.isNotBlank()) konfigurasiSync.simpanToken(s.tokenInput.trim())
                val konfigurasi = konfigurasiSync.baca()
                if (konfigurasi == null) {
                    _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
                    return@launch
                }
                val api = RestSyncApi(container.httpClient, konfigurasi, settings::premium)
                when (val hasil = api.tesKoneksi()) {
                    is HasilTesKoneksi.Ok -> {
                        val selisih = kotlin.math.abs(hasil.selisihJamMs)
                        _state.update {
                            it.copy(
                                sedangTes = false, tesOk = true,
                                selisihJamMs = hasil.selisihJamMs,
                                tokenTersimpan = konfigurasiSync.empatTerakhirToken(),
                                tokenInput = "",
                                pesan = if (selisih > RestSyncApi.BATAS_SELISIH_JAM_MS) R.string.sync_jam_tidak_tepat else R.string.sync_tes_berhasil,
                            )
                        }
                    }
                    HasilTesKoneksi.TokenDitolak -> _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_token_ditolak) }
                    is HasilTesKoneksi.Gagal -> _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
            }
        }
    }

    /** Aktivasi hanya setelah tes berhasil (R44-AC2): initial push + jadwalkan worker. */
    fun aktifkan() {
        if (!_state.value.tesOk) {
            _state.update { it.copy(pesan = R.string.sync_tes_dulu) }
            return
        }
        if (_state.value.sedangAktifkan || _state.value.sedangPairing || !boleh(Permission.PENGATURAN_SINKRONISASI)) return
        _state.update { it.copy(sedangAktifkan = true) }
        viewModelScope.launch {
            try {
                if (!settings.premium()) { _state.update { it.copy(sedangAktifkan = false, pesan = R.string.sync_pair_akses) }; return@launch }
                val db = container.repositori.db
                val jumlah = PendaftaranAwal(db).daftarkanSemua(System.currentTimeMillis())
                settings.setSyncAktif(true)
                settings.setSyncDitolak(0)
                container.terapkanSyncSekarang()
                container.jadwalkanSyncSekali()
                _state.update { it.copy(sedangAktifkan = false, aktif = true, jumlahDidaftarkan = jumlah, pesan = R.string.sync_aktifkan_selesai) }
            } catch (e: Exception) {
                _state.update { it.copy(sedangAktifkan = false, pesan = R.string.sync_tes_gagal) }
            }
        }
    }

    fun sinkronkanSekarang() {
        container.jadwalkanSyncSekali()
    }

    /**
     * Kembalikan entri yang ditolak server ke antrean kirim, lalu jalankan sync (R43-AC2).
     * Hanya Owner (RoleGuard PENGATURAN_SINKRONISASI).
     */
    fun kirimUlangDitolak() {
        if (!boleh(Permission.PENGATURAN_SINKRONISASI)) {
            _state.update { it.copy(pesan = R.string.sync_kirim_ulang_tidak_boleh) }
            return
        }
        if (_state.value.sedangKirimUlang) return
        _state.update { it.copy(sedangKirimUlang = true) }
        viewModelScope.launch {
            try {
                if (!settings.premium()) return@launch
                container.repositori.db.syncDao().kirimUlangDitolak()
                container.jadwalkanSyncSekali()
                _state.update { it.copy(sedangKirimUlang = false, pesan = R.string.sync_kirim_ulang_selesai) }
            } catch (e: Exception) {
                _state.update { it.copy(sedangKirimUlang = false, pesan = R.string.sync_kirim_ulang_gagal) }
            }
        }
    }

    /** Hapus konfigurasi → kembali ke NoOp tanpa menghapus data lokal (R44-AC3). */
    fun hapusKonfigurasi() {
        if (_state.value.sedangPairing || !boleh(Permission.PENGATURAN_SINKRONISASI)) return
        viewModelScope.launch {
            konfigurasiSync.hapus()
            container.terapkanSyncSekarang()
            _state.update {
                it.copy(
                    tampilHapus = false, aktif = false, tesOk = false, perangkatTambahan = false,
                    url = "", tokenInput = "", tokenTersimpan = null, kode = "",
                )
            }
        }
    }

    companion object {
        val Factory = pabrikVm { SinkronisasiViewModel(it) }
    }
}
