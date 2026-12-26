package cv.offcash.pos

import android.content.Context
import android.os.SystemClock
import cv.offcash.pos.backup.BackupExporter
import cv.offcash.pos.backup.BackupOtomatis
import cv.offcash.pos.backup.KonfigurasiBackupOtomatis
import cv.offcash.pos.backup.BackupRestorer
import cv.offcash.pos.data.AppDatabase
import cv.offcash.pos.data.DemoSeeder
import cv.offcash.pos.data.PenyediaGateway
import cv.offcash.pos.data.PenjagaAktivasi
import cv.offcash.pos.data.SettingsStore
import kotlinx.coroutines.flow.first
import cv.offcash.pos.data.crypto.DatabaseKeyProvider
import cv.offcash.pos.data.crypto.DatabaseManager
import cv.offcash.pos.data.repository.AuditRepository
import cv.offcash.pos.data.repository.AuthRepository
import cv.offcash.pos.data.repository.BahanBakuRepository
import cv.offcash.pos.data.repository.BillMejaUseCase
import cv.offcash.pos.data.repository.CrmRepository
import cv.offcash.pos.data.repository.InventoryRepository
import cv.offcash.pos.data.repository.KaryawanRepository
import cv.offcash.pos.data.repository.KasirRepository
import cv.offcash.pos.data.repository.LaporanRepository
import cv.offcash.pos.data.repository.MejaRepository
import cv.offcash.pos.data.repository.MergeSplitUseCase
import cv.offcash.pos.data.repository.OrderRepository
import cv.offcash.pos.data.repository.OutletRepository
import cv.offcash.pos.data.repository.PaymentUseCase
import cv.offcash.pos.data.repository.PembelianRepository
import cv.offcash.pos.data.repository.ProdukRepository
import cv.offcash.pos.data.repository.RoomPortKasir
import cv.offcash.pos.data.repository.RoomPortMeja
import cv.offcash.pos.data.repository.ShiftRepository
import cv.offcash.pos.data.repository.UserRepository
import cv.offcash.pos.printer.LayananCetak
import cv.offcash.pos.printer.PengaturanPrinterStore
import cv.offcash.pos.printer.PrinterManager
import cv.offcash.pos.net.HttpClientNyata
import cv.offcash.pos.payment.KunciGatewayStore
import cv.offcash.pos.payment.MidtransGateway
import cv.offcash.pos.payment.PaymentGateway
import cv.offcash.pos.payment.XenditGateway
import cv.offcash.pos.sync.KonfigurasiSyncStore
import cv.offcash.pos.sync.PenyediaSyncApi
import cv.offcash.pos.sync.StatusKoneksi
import cv.offcash.pos.sync.SyncWorker
import cv.offcash.pos.ui.navigation.SessionManager
import cv.offcash.pos.util.EncryptedPrefsSecureStore
import cv.offcash.pos.util.Jam
import cv.offcash.pos.util.KredensialStore
import cv.offcash.pos.util.LayananKodePemulihan
import cv.offcash.pos.util.LayananPin
import cv.offcash.pos.util.Pbkdf2PinHasher
import cv.offcash.pos.util.SafeLog
import cv.offcash.pos.util.PinHasher
import cv.offcash.pos.util.SecureStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * DI manual (T2.2, spec §2.1: tanpa Hilt/Dagger). Satu instance per proses, dibuat di [OffCashPosApp].
 *
 * Objek ringan (SecureStore, DataStore, DatabaseManager, SessionManager) dibuat langsung. Database
 * baru tersedia setelah [DatabaseManager.buka] sukses (dipanggil di luar main thread oleh
 * StartupViewModel); [repositori] dibuat sesudahnya dan dibuat ulang otomatis bila database
 * diganti (contoh setelah restore backup).
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Scope proses untuk kerja yang tidak boleh ikut batal saat layar ditutup. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val secureStore: SecureStore = EncryptedPrefsSecureStore(appContext)
    val kredensial = KredensialStore(secureStore)
    val databaseKeyProvider = DatabaseKeyProvider(secureStore)
    val settingsStore = SettingsStore(appContext)
    val databaseManager = DatabaseManager(appContext, secureStore, databaseKeyProvider, metadata = settingsStore::terapkanMetadata)
    val kunciPertukaran = kotlinx.coroutines.sync.Mutex()

    /** Masa berlaku aktivasi (prod); demo selalu boleh berjualan. */
    val penjagaAktivasi = PenjagaAktivasi(settingsStore, BuildConfig.IS_DEMO)
    val pinHasher: PinHasher = Pbkdf2PinHasher()
    val layananPin = LayananPin(kredensial, pinHasher)
    val layananKode = LayananKodePemulihan(kredensial, pinHasher)

    /** Sesi login (T5.5); jam monoton agar mengubah jam HP tidak memperpanjang sesi. */
    val sessionManager = SessionManager(
        scope = appScope,
        timeoutMenit = settingsStore.timeoutSesiMenit,
        jamMonoton = Jam { SystemClock.elapsedRealtime() },
    )

    /** Printer thermal Bluetooth opsional (T9A); tidak membuka koneksi apa pun saat dibuat. */
    val printerStore = PengaturanPrinterStore(appContext)
    val printerManager = PrinterManager(appContext)
    val layananCetak = LayananCetak(printerManager, printerStore)

    /** Status koneksi internet untuk indikator online/offline (T10.5). */
    val statusKoneksi = StatusKoneksi(appContext, appScope)

    /** Klien HTTP + konfigurasi sync (T10A.1–T10A.3). */
    val httpClient = HttpClientNyata()
    val konfigurasiSync = KonfigurasiSyncStore(settingsStore, secureStore)

    /** Kunci gateway pembayaran (T13.6): Server Key Midtrans / Secret Key Xendit. */
    val kunciGateway = KunciGatewayStore(secureStore)

    /** Gateway aktif sesuai pengaturan Owner (T13.7): gateway nyata bila kunci ada, null bila tidak. */
    suspend fun gatewayAktif(): PaymentGateway? {
        val penyedia = settingsStore.gatewayPenyedia.first() ?: return null
        val kunci = kunciGateway.ambil(penyedia) ?: return null
        val sandbox = settingsStore.gatewaySandbox.first()
        return when (penyedia) {
            PenyediaGateway.MIDTRANS -> MidtransGateway(httpClient, kunci, sandbox)
            PenyediaGateway.XENDIT -> XenditGateway(httpClient, kunci)
        }
    }

    /** true bila gateway nyata tersedia (penyedia + kunci terisi). */
    suspend fun gatewayTersedia(): Boolean = gatewayAktif() != null

    /** Kode perangkat aktif untuk nomor struk (T10A.9): diset saat sync diaktifkan (R43-AC10). */
    @Volatile
    var kodePerangkatAktif: String? = null
        private set

    /** Terapkan konfigurasi sync terbaru ke [PenyediaSyncApi] (T10A.3). Dipanggil saat aplikasi
     *  start dan setiap kali Owner mengubah/menghapus konfigurasi sync. */
    fun perbaruiSync() {
        appScope.launch { terapkanSyncSekarang() }
    }

    /** Pairing must install the API and receipt-device code before scheduling the first sync. */
    suspend fun terapkanSyncSekarang() {
        val konfigurasi = konfigurasiSync.baca()
        val aktif = settingsStore.syncAktif.first()
        kodePerangkatAktif = if (aktif) konfigurasi?.kodePerangkat else null
        PenyediaSyncApi.perbarui(if (aktif) konfigurasi else null, httpClient, settingsStore::premium)
    }

    /** Pop-up pengingat → layar Shift langsung membuka dialog tutup shift (R26-AC8). */
    val mintaTutupShift = MutableStateFlow(false)

    /** Jadwalkan satu kali jalan SyncWorker setelah transaksi berhasil (T10.3). */
    fun jadwalkanSyncSekali() = SyncWorker.jadwalkanSekali(appContext)

    val backupExporter = BackupExporter(appContext, databaseManager, kredensial, settingsStore)
    val backupRestorer = BackupRestorer(appContext, databaseManager, databaseKeyProvider, kredensial, settingsStore)

    /** Backup otomatis saat tutup shift (R38-AC15): folder + password diatur Owner. */
    val backupOtomatis = KonfigurasiBackupOtomatis(settingsStore, secureStore)

    /** Antrekan backup otomatis bila aktif. true = dijadwalkan. */
    suspend fun jadwalkanBackupOtomatisBilaAktif(): Boolean {
        val drive = cv.offcash.pos.backup.DriveBackup
        val antre = runCatching {
            if (drive.aktif && secureStore.ada(drive.PEMILIK) && settingsStore.premium()) {
                drive.jadwalkan(this)
                true
            } else false
        }.getOrDefault(false)
        if (!backupOtomatis.aktif()) return antre
        BackupOtomatis.jadwalkan(appContext)
        return true
    }

    /**
     * Keputusan Owner 1: sekali per instalasi (dan sekali lagi setelah restore backup), hitung ulang
     * HPP semua menu ber-resep menjadi HPP lengkap (bahan + tenaga kerja + overhead). Dijalankan di
     * [appScope] setelah database terbuka (StartupViewModel) dan langsung setelah restore berhasil
     * (PulihkanViewModel). Tanda di [SettingsStore.hppLengkapSelesai] baru diset
     * setelah berhasil; gagal hanya dicatat (tidak membuat aplikasi berhenti) dan dicoba lagi saat
     * start berikutnya. Aman diulang: produk yang HPP-nya sudah benar tidak ditulis ulang.
     * hppSnapshot penjualan lama tidak disentuh.
     */
    fun hitungUlangHppSekali() {
        appScope.launch {
            try {
                if (settingsStore.hppLengkapSelesai.first()) return@launch
                repositori.bahanBaku.hitungUlangHppSemuaMenuBerResep()
                settingsStore.setHppLengkapSelesai(true)
            } catch (e: Exception) {
                SafeLog.w("Hitung ulang HPP lengkap gagal; dicoba lagi saat start berikutnya", e)
            }
        }
    }

    @Volatile
    private var cache: Repositori? = null

    /** Repository untuk database yang sedang terbuka. Melempar bila database belum dibuka. */
    val repositori: Repositori
        get() {
            val db = databaseManager.database ?: error("Database belum dibuka")
            cache?.takeIf { it.db === db }?.let { return it }
            synchronized(this) {
                cache?.takeIf { it.db === db }?.let { return it }
                return Repositori(
                    db, settingsStore, secureStore, pinHasher, kredensial, layananPin, layananKode,
                    kodePerangkat = { kodePerangkatAktif },
                    // C-01: pelaku kelola akun = pengguna yang login lewat PIN dan tidak terkunci.
                    sesiPelaku = sessionManager::userIdTerautentikasi,
                    // A2: dievaluasi saat konfirmasi manual (bukan saat Repositori dibuat).
                    gatewayTerkonfigurasi = { gatewayTersedia() },
                    // Masa aktivasi habis / jam mundur: tolak penjualan tunai baru.
                    bolehPenjualanBaru = penjagaAktivasi::bolehPenjualan,
                )
                    .also { cache = it }
            }
        }
}

/** Kumpulan repository per domain (T4.1) untuk satu instance database. */
class Repositori(
    val db: AppDatabase,
    settingsStore: SettingsStore,
    secureStore: SecureStore,
    pinHasher: PinHasher,
    kredensial: KredensialStore,
    layananPin: LayananPin,
    layananKode: LayananKodePemulihan,
    /** Kode perangkat 2 karakter bila sync aktif (T10A.9, R43-AC10). */
    kodePerangkat: () -> String? = { null },
    /** Id pengguna sesi login sah (lolos PIN, tidak terkunci) untuk otorisasi kelola akun (C-01). */
    sesiPelaku: () -> String?,
    /** A2: true bila gateway nyata terkonfigurasi; Mode Demo hanya sah bila false (R16-AC2c). */
    gatewayTerkonfigurasi: suspend () -> Boolean = { false },
    /** Masa aktivasi masih memperbolehkan penjualan baru (prod); default true. */
    bolehPenjualanBaru: suspend () -> Boolean = { true },
) {
    val audit = AuditRepository(db)
    val outlet = OutletRepository(db, settingsStore, audit)
    val user = UserRepository(db, secureStore)
    val auth = AuthRepository(db, kredensial, layananPin, layananKode, audit, settingsStore)
    val produk = ProdukRepository(db)
    val bahanBaku = BahanBakuRepository(db, premium = settingsStore::premium)
    val inventory = InventoryRepository(db, audit)
    val order = OrderRepository(db)
    val kasir = KasirRepository(
        db, kodePerangkat = kodePerangkat, settingsStore = settingsStore, bolehPenjualanBaru = bolehPenjualanBaru,
    )
    val meja = MejaRepository(db, premium = settingsStore::premium)
    val billMeja = BillMejaUseCase(RoomPortKasir(db), RoomPortMeja(db), pembangunKalkulator = kasir.pembangunKalkulator, premium = settingsStore::premium)
    val mergeSplit = MergeSplitUseCase(RoomPortKasir(db), RoomPortMeja(db), pembangunKalkulator = kasir.pembangunKalkulator, premium = settingsStore::premium)
    val payment = PaymentUseCase(
        RoomPortKasir(db), kasir.checkout, gatewayTerkonfigurasi = gatewayTerkonfigurasi,
        modeDemo = BuildConfig.IS_DEMO,
    )
    val laporan = LaporanRepository(db, premium = settingsStore::premium)
    val crm = CrmRepository(db)
    val pembelian = PembelianRepository(db, audit)
    val shift = ShiftRepository(db, audit)
    val toko = cv.offcash.pos.data.repository.TokoRepository(db)
    val karyawan = KaryawanRepository(db, layananPin, audit, sesiPelaku)
    val demoSeeder = DemoSeeder(db, user, pinHasher)
}
