package cv.offcash.pos.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.printToString
import androidx.room.Room
import cv.offcash.pos.OffCashPosApp
import cv.offcash.pos.data.AppDatabase
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.ui.screens.crm.BagianCrm
import cv.offcash.pos.ui.theme.LocalPremium
import cv.offcash.pos.ui.theme.OffCashPosTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.cancel
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import cv.offcash.pos.ui.screens.auth.AktivasiScreen
import cv.offcash.pos.ui.screens.auth.GantiPinScreen
import cv.offcash.pos.ui.screens.auth.KeamananAkunScreen
import cv.offcash.pos.ui.screens.auth.LupaPinScreen
import cv.offcash.pos.ui.screens.backup.BackupScreen
import cv.offcash.pos.ui.screens.backup.PaketBackupScreen
import cv.offcash.pos.ui.screens.backup.PulihkanScreen
import cv.offcash.pos.ui.screens.crm.CrmScreen
import cv.offcash.pos.ui.screens.hpp.HitungHppScreen
import cv.offcash.pos.ui.screens.inventori.ImporProdukScreen
import cv.offcash.pos.ui.screens.inventori.PembelianScreen
import cv.offcash.pos.ui.screens.inventori.StockOpnameScreen
import cv.offcash.pos.ui.screens.kasir.DitahanScreen
import cv.offcash.pos.ui.screens.kasir.QrisScreen
import cv.offcash.pos.ui.screens.laporan.CekMutasiScreen
import cv.offcash.pos.ui.screens.laporan.LaporanPajakScreen
import cv.offcash.pos.ui.screens.meja.MejaKelolaScreen
import cv.offcash.pos.ui.screens.meja.MejaScreen
import cv.offcash.pos.ui.screens.onboarding.KeamananScreen
import cv.offcash.pos.ui.screens.outlet.OutletScreen
import cv.offcash.pos.ui.screens.scan.ScanScreen
import cv.offcash.pos.ui.screens.settings.PembayaranScreen
import cv.offcash.pos.ui.screens.settings.PengaturanScreen
import cv.offcash.pos.ui.screens.settings.PrinterScreen
import cv.offcash.pos.ui.screens.settings.SinkronisasiScreen
import cv.offcash.pos.ui.screens.shift.ShiftScreen
import cv.offcash.pos.ui.screens.toko.PiutangScreen

/** Titik masuk composable dan ViewModel asli. Fixture owner lokal, tanpa navigasi atau lisensi nyata. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = OffCashPosApp::class,
    shadows = [AplikasiTanpaJadwal::class])
class C2LayarTest {
    private val compose = createComposeRule()
    private val galat = java.util.concurrent.ConcurrentLinkedQueue<Throwable>()
    @get:Rule val aturan: org.junit.rules.TestRule = RuleChain.outerRule(object : ExternalResource() {
        private var lama: Thread.UncaughtExceptionHandler? = null
        override fun before() {
            lama = Thread.getDefaultUncaughtExceptionHandler()
            // Kumpulkan galat job di host sebagai kegagalan JUnit, tanpa keluar dari JVM lewat layar crash.
            Thread.setDefaultUncaughtExceptionHandler { _, e -> galat.add(e) }
        }
        override fun after() {
            try {
                (RuntimeEnvironment.getApplication() as OffCashPosApp).container.appScope.cancel()
                if (::db.isInitialized) db.close()
                galat.peek()?.let { throw AssertionError("Galat latar layar", it) }
            } finally {
                Thread.setDefaultUncaughtExceptionHandler(lama)
            }
        }
    }).around(compose)
    private lateinit var db: AppDatabase

    @Before fun siapkan() {
        val app = RuntimeEnvironment.getApplication() as OffCashPosApp
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        val c = app.container
        // Host tanpa AndroidKeyStore. Hanya preferensi kosong sementara untuk render. Tidak ada PIN/token.
        c.secureStore.javaClass.getDeclaredField("prefsCache").apply {
            isAccessible = true
            set(c.secureStore, app.getSharedPreferences("c2-empty", 0))
        }
        // Ganti hanya handle DB untuk mengisolasi penyimpanan asli dari SQLCipher di host.
        c.databaseManager.javaClass.getDeclaredField("database").apply {
            isAccessible = true
            set(c.databaseManager, db)
        }
        runBlocking(Dispatchers.IO) {
            db.isiUjiC2()
            c.settingsStore.setOutletAktif("o", ModeUsaha.FNB)
        }
        c.sessionManager.masuk(pemilikUji)
    }

    private fun rekamRute(rute: String, layar: @Composable () -> Unit) {
        compose.setContent {
            OffCashPosTheme {
                CompositionLocalProvider(LocalPremium provides true) { layar() }
            }
        }
        compose.waitForIdle()
        compose.waitUntil(5000) { compose.onRoot().printToString().contains("Text =") }
        compose.mainClock.advanceTimeBy(500)
        if (rute == "PERPANJANG_AKTIVASI") {
            val app = RuntimeEnvironment.getApplication()
            val belum = app.getString(cv.offcash.pos.R.string.masa_belum_aktif)
            compose.waitUntil(5000) { compose.onRoot().printToString().contains(belum) }
            compose.onNodeWithText(belum).assertIsDisplayed()
            compose.onNodeWithText(app.getString(cv.offcash.pos.R.string.masa_status_selamanya)).assertDoesNotExist()
        }
        compose.rekam("c2-$rute")
    }

    @Test fun aktivasi() = rekamRute("AKTIVASI") { AktivasiScreen({}) }
    @Test fun perpanjang_aktivasi() = rekamRute("PERPANJANG_AKTIVASI") { AktivasiScreen({}, perpanjang = true) }
    @Test fun keamanan() = rekamRute("KEAMANAN") { KeamananScreen({}) }
    @Test fun pulihkan_backup() = rekamRute("PULIHKAN_BACKUP") { PulihkanScreen({}, {}, {}) }
    @Test fun lupa_pin() = rekamRute("LUPA_PIN") { LupaPinScreen({}) }
    @Test fun pengaturan() = rekamRute("PENGATURAN") { PengaturanScreen({}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun backup() = rekamRute("BACKUP") { BackupScreen({}, {}) }
    @Test fun keamanan_akun() = rekamRute("KEAMANAN_AKUN") { KeamananAkunScreen({}, {}) }
    @Test fun ganti_pin() = rekamRute("GANTI_PIN") { GantiPinScreen({}) }
    @Test fun ditahan() = rekamRute("DITAHAN") { DitahanScreen({}, {}) }
    @Test fun scan() = rekamRute("SCAN") { ScanScreen({}, {}) }
    @Test fun printer() = rekamRute("PRINTER") { PrinterScreen({}) }
    @Test fun sinkronisasi() {
        rekamRute("SINKRONISASI") { SinkronisasiScreen({}, {}) }
        compose.onNodeWithTag("pair-scan-qr").assertIsDisplayed()
        compose.onNodeWithTag("pair-buat-qr").assertIsDisplayed()
        compose.onNodeWithText("Koneksi server").assertDoesNotExist()
        compose.onNodeWithTag("pair-buat-qr").performClick()
        compose.onNodeWithText("Email akun OffCash").assertExists()
        compose.onNodeWithText("Koneksi server").assertDoesNotExist()
        compose.onNodeWithTag("sync-pusat-login").assertExists()
        compose.rekam("vc14-pair-primary-login")
        compose.onNodeWithContentDescription("Kembali").performClick()
        compose.onNodeWithTag("pair-lanjutan").performClick()
        compose.onNodeWithText("Koneksi server").assertExists()
        compose.rekam("vc14-pair-advanced")
    }
    @Test fun meja() = rekamRute("MEJA") { MejaScreen("t", {}, {}) }
    @Test fun meja_kelola() = rekamRute("MEJA_KELOLA") { MejaKelolaScreen({}) }
    @Test fun pembayaran() = rekamRute("PEMBAYARAN") { PembayaranScreen({}) }
    @Test fun qris() = rekamRute("QRIS") { QrisScreen("a", {}, {}) }
    @Test fun cek_mutasi() = rekamRute("CEK_MUTASI") { CekMutasiScreen({}) }
    @Test fun impor_produk() = rekamRute("IMPOR_PRODUK") { ImporProdukScreen({}) }
    @Test fun stock_opname() = rekamRute("STOCK_OPNAME") { StockOpnameScreen({}) }
    @Test fun piutang() = rekamRute("PIUTANG") { PiutangScreen({}) }
    @Test fun hitung_hpp_menu() = rekamRute("HITUNG_HPP_MENU") { HitungHppScreen({}, produkIdAwal = "p") }
    @Test fun pembelian() = rekamRute("PEMBELIAN") { PembelianScreen({}) }
    @Test fun shift() = rekamRute("SHIFT") { ShiftScreen({}) }
    @Test fun outlet() = rekamRute("OUTLET") { OutletScreen({}, {}, {}) }
    @Test fun crm() = rekamRute("CRM") { CrmScreen({}, bagian = BagianCrm.PELANGGAN) }
    @Test fun promo() = rekamRute("PROMO") { CrmScreen({}, bagian = BagianCrm.PROMO) }
    @Test fun laporan_pajak() = rekamRute("LAPORAN_PAJAK") { LaporanPajakScreen({}) }
    @Test fun paket_backup() = rekamRute("PAKET_BACKUP") { PaketBackupScreen({}, {}, {}) }
}

// Penjadwalan periodik tidak tersedia dalam harness host dan tidak boleh memanggil layanan luar.
@org.robolectric.annotation.Implements(OffCashPosApp::class, isInAndroidSdk = false)
class AplikasiTanpaJadwal : org.robolectric.shadows.ShadowApplication() {
    @org.robolectric.annotation.RealObject lateinit var aplikasi: OffCashPosApp
    @org.robolectric.annotation.Implementation
    fun onCreate() {
        android.provider.Settings.Secure.putString(aplikasi.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID, "0123456789abcdef")
        OffCashPosApp::class.java.getDeclaredField("container").apply {
            isAccessible = true
            set(aplikasi, cv.offcash.pos.AppContainer(aplikasi))
        }
    }
}
