package cv.offcash.pos.ui.screenshot

import android.Manifest
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import cv.offcash.pos.OffCashPosApp
import cv.offcash.pos.data.*
import cv.offcash.pos.ui.screens.scan.ScanScreen
import cv.offcash.pos.ui.theme.OffCashPosTheme
import cv.offcash.pos.util.RupiahFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.ConcurrentLinkedQueue

/** Screen and CartViewModel use an isolated Room DB; only camera decoding is injected. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = OffCashPosApp::class,
    shadows = [AplikasiTanpaJadwal::class])
class ScanCartUxTest {
    private val compose = createComposeRule()
    private val errors = ConcurrentLinkedQueue<Throwable>()
    @get:Rule val aturan: org.junit.rules.TestRule = RuleChain.outerRule(object : ExternalResource() {
        private var previous: Thread.UncaughtExceptionHandler? = null
        override fun before() {
            previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { _, e -> errors.add(e) }
        }
        override fun after() {
            try {
                (RuntimeEnvironment.getApplication() as OffCashPosApp).container.appScope.cancel()
                if (::db.isInitialized) db.close()
                errors.peek()?.let { throw AssertionError("Galat latar layar", it) }
            } finally {
                Thread.setDefaultUncaughtExceptionHandler(previous)
            }
        }
    }).around(compose)

    private lateinit var db: AppDatabase
    private var tarikKode: ((String) -> Unit)? = null
    private var kameraMenerima = false
    private var bayar = 0
    private var kembali = 0
    private val kode = "8991234567890"
    private val kodeLain = "8991234567891"

    @Before fun siapkan() {
        val app = RuntimeEnvironment.getApplication() as OffCashPosApp
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
        val c = app.container
        c.secureStore.javaClass.getDeclaredField("prefsCache").apply {
            isAccessible = true
            set(c.secureStore, app.getSharedPreferences("scan-cart-test", 0))
        }
        c.databaseManager.javaClass.getDeclaredField("database").apply {
            isAccessible = true
            set(c.databaseManager, db)
        }
        runBlocking(Dispatchers.IO) {
            db.isiUjiC2()
            db.produkDao().upsert(db.produkDao().ambil("p")!!.copy(barcode = kode))
            db.produkDao().upsert(db.produkDao().ambil("p")!!.copy(id = "p2", nama = "Minuman", barcode = kodeLain, hargaJual = 7000L))
            db.orderDao().upsertOrder(db.orderDao().ambilOrder("a")!!.copy(subtotal = 0, total = 0))
            val i = db.orderDao().ambilItem("a").single()
            db.orderDao().upsertItem(i.copy(deletedAt = 3))
            c.settingsStore.setOutletAktif("o", ModeUsaha.RETAIL)
        }
        c.sessionManager.masuk(pemilikUji)
    }

    private fun bukaLayar() {
        compose.setContent {
            OffCashPosTheme {
                ScanScreen(onKembali = { kembali++ }, onTambahProduk = { fail("Unexpected unknown barcode") },
                    onBayar = { bayar++ },
                    pemindai = { menerima, modifier, onKode, _ ->
                        SideEffect {
                            tarikKode = onKode
                            kameraMenerima = menerima
                        }
                        Box(modifier)
                    })
            }
        }
        compose.waitUntil(5000) { tarikKode != null }
    }

    private fun pindai() {
        compose.runOnIdle { tarikKode!!(kode) }
        val expected = RupiahFormatter.format(39_000)
        compose.waitUntil(5000) { compose.onAllNodesWithText(expected, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun cekOrderBelumBayar() {
        runBlocking(Dispatchers.IO) {
            val o = db.orderDao().keranjangAktif("o", "u")!!
            assertEquals("a", o.id)
            assertEquals(39_000L, o.total)
            assertEquals(StatusOrder.OPEN, o.status)
            assertNull(o.nomorStruk)
            assertEquals(1, db.orderDao().ambilItem(o.id).sumOf { it.qty })
            assertTrue(db.orderDao().ambilPayment(o.id).isEmpty())
            assertEquals(10, db.produkDao().ambil("p")!!.stok)
        }
    }

    @Test fun scanLangsungBayarDanTidakKembali() {
        bukaLayar()
        compose.onNodeWithTag("scan-cart-open").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("0 item", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("scan-cart-checkout").assertIsNotEnabled()
        pindai()
        compose.onNodeWithText("1 item", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("scan-cart-checkout").assertIsEnabled().assertIsDisplayed()
        cekOrderBelumBayar()
        compose.rekam("vc14-scan-cart")
        compose.onNodeWithTag("scan-cart-checkout").performClick()
        compose.runOnIdle {
            // Decoder callback yang antre saat navigation tidak boleh mengubah cart.
            tarikKode!!(kodeLain) // bukan kode pertama: debounce tidak bisa menyembunyikan bug
            assertEquals(1, bayar)
            assertEquals(0, kembali)
        }
        compose.onNodeWithTag("scan-cart-checkout").assertIsNotEnabled()
        cekOrderBelumBayar()
    }

    @Test fun inputManualTetapBisaBayarTanpaKembali() {
        bukaLayar()
        compose.onNodeWithText("Ketik barcode").performTextInput(kode)
        compose.onNodeWithText("Cari").performClick()
        val total = RupiahFormatter.format(39_000)
        compose.waitUntil(5000) { compose.onAllNodesWithText(total, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("scan-cart-checkout").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, bayar); assertEquals(0, kembali) }
        cekOrderBelumBayar()
    }

    @Test fun bukaKeranjangDanFrameTertundaTidakMenggandakanItem() {
        bukaLayar()
        pindai()
        compose.onNodeWithTag("scan-cart-open").performClick()
        compose.onNodeWithText("Keranjang", substring = false).assertIsDisplayed()
        compose.onNodeWithText("Paket makan", substring = false).assertIsDisplayed()
        compose.runOnIdle {
            assertFalse(kameraMenerima)
            // Simulasikan frame decoder berbeda yang dikirim telat saat keranjang sudah terbuka.
            // Kode berbeda tidak terkena debounce, jadi guard keranjang benar-benar diuji.
            tarikKode!!(kodeLain)
        }
        cekOrderBelumBayar()
        compose.onAllNodesWithText("Bayar").filter(isEnabled()).onFirst().performClick()
        compose.runOnIdle {
            assertEquals(1, bayar)
            assertEquals(0, kembali)
        }
        cekOrderBelumBayar()
    }
}
