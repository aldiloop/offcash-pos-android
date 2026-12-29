package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import cv.offcash.pos.data.*
import cv.offcash.pos.ui.navigation.*
import cv.offcash.pos.ui.screens.kasir.FotoProduk
import cv.offcash.pos.ui.screens.kasir.KasirIsi
import cv.offcash.pos.ui.theme.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class C2TemaNavigasiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bingkaiTanpaFotoDanFotoHilang() {
        val tema = mutableStateOf(PilihanTema())
        val foto = mutableStateOf<String?>(null)
        compose.setContent {
            OffCashPosTheme(pilihan = tema.value) {
                Box(Modifier.size(width = 170.dp, height = 72.dp)) {
                    FotoProduk(foto.value, Modifier.fillMaxSize(), bingkai = true) { Text("AM") }
                }
            }
        }
        compose.onNodeWithText("AM").assertIsDisplayed()
        compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertDoesNotExist()
        for (b in Bingkai.entries.filter { it != Bingkai.TANPA }) {
            compose.runOnIdle { tema.value = PilihanTema(bingkai = b) }
            compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertExists()
            compose.onNodeWithText("AM").assertIsDisplayed()
        }
        compose.runOnIdle { foto.value = "foto-tidak-ada.jpg" }
        compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("AM").assertIsDisplayed()
        compose.runOnIdle { tema.value = PilihanTema() }
        compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun pilihTemaDanTerapkanPadaFotoKosong() {
        val tema = mutableStateOf(PilihanTema())
        compose.setContent {
            CompositionLocalProvider(LocalSimpanTema provides { pilihan -> tema.value = pilihan }) {
                OffCashPosTheme(pilihan = tema.value) {
                    Column {
                        TombolTema()
                        Box(Modifier.size(width = 170.dp, height = 72.dp)) {
                            FotoProduk(null, Modifier.fillMaxSize(), bingkai = true) { Text("AM") }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Tema aplikasi").performClick()
        compose.onNodeWithText("Salju").performScrollTo().performClick()
        compose.onNodeWithText("Terapkan tema").performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(Bingkai.SALJU, tema.value.bingkai) }
        compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertExists()
    }

    @Test fun retailListDanFnbTanpaFoto() {
        val mode = mutableStateOf(ModeUsaha.RETAIL)
        val tema = mutableStateOf(PilihanTema(PaletTema.COFFEE, bingkai = Bingkai.API))
        val daftar = DataContohScreenshot.daftarKasir.take(6).map { it.copy(fotoPath = null) }
        val tambah = mutableListOf<String>()
        compose.setContent {
            BingkaiTab(Rute.KASIR, pilihan = tema.value) {
                KasirIsi(namaOutlet = "Toko Uji", shiftTerbuka = true, kata = "", ubahKata = {},
                    kategori = DataContohScreenshot.kategori, kategoriTerpilih = null, pilihKategori = {},
                    favorit = emptyList(), produk = daftar, b1g1 = emptySet(), qtyDiKeranjang = emptyMap(),
                    ditahanJumlah = 0, deskripsiDitahan = "", jumlahItem = 0, total = 0L, tampilBilahKeranjang = true,
                    pesanTeks = null, pesanGalat = false, onPesanTutup = {}, onScan = {}, onDitahan = {},
                    onRiwayat = {}, onKeranjang = {}, onItemCepat = {}, onTambah = { tambah.add(it.id) },
                    tambahBesarAktif = { false }, onTambahBesar = {}, modeUsaha = mode.value)
            }
        }
        compose.onAllNodesWithTag("bingkai-fitur", useUnmergedTree = true).onFirst().assertExists()
        compose.onNodeWithTag("bingkai-foto", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText(daftar.first().nama).performClick()
        compose.runOnIdle { assertEquals(listOf(daftar.first().id), tambah) }
        compose.rekam("vc13-ritel-api-list")
        compose.runOnIdle { mode.value = ModeUsaha.FNB }
        compose.onAllNodesWithTag("bingkai-foto", useUnmergedTree = true).onFirst().assertExists()
        compose.rekam("vc13-fnb-api-tanpa-foto")
        compose.runOnIdle { tema.value = PilihanTema(PaletTema.COFFEE) }
        compose.rekam("vc13-fnb-latte-tanpa-foto")
    }

    @Test fun swipeNavigasiDanKetukTetapBerfungsi() {
        val aktif = mutableStateOf(Rute.KASIR)
        val tab = tabUtamaUntuk(Peran.OWNER)
        compose.setContent {
            OffCashPosTheme {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth().testTag("halaman").geserTab(aktif.value, tab) { aktif.value = it }) {
                        Text(aktif.value.name)
                    }
                    BarNavigasiUtama(aktif.value, { aktif.value = Rute.KASIR }, { aktif.value = Rute.PRODUK },
                        { aktif.value = Rute.HITUNG_HPP }, { aktif.value = Rute.KELOLA }, { aktif.value = Rute.AKUN },
                        modifier = Modifier.geserTab(aktif.value, tab) { aktif.value = it })
                }
            }
        }
        compose.onNodeWithTag("halaman").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(Rute.PRODUK, aktif.value) }
        compose.onNodeWithTag("halaman").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(Rute.HITUNG_HPP, aktif.value) }
        compose.onNodeWithText("HPP").assertIsSelected()
        tab.forEach { compose.onNodeWithTag("nav-icon-" + it.name, useUnmergedTree = true).assertExists() }
        val hpp = compose.onNodeWithTag("nav-utama").fetchSemanticsNode().boundsInRoot.height
        compose.onNodeWithText("Kelola").performClick()
        compose.runOnIdle { assertEquals(Rute.KELOLA, aktif.value) }
        assertEquals(hpp, compose.onNodeWithTag("nav-utama").fetchSemanticsNode().boundsInRoot.height)
        compose.onNodeWithTag("nav-utama").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(Rute.AKUN, aktif.value) }
        compose.onNodeWithTag("halaman").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(Rute.AKUN, aktif.value) }
        compose.onNodeWithTag("halaman").performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(Rute.KELOLA, aktif.value) }
        compose.rekam("vc13-navbar-seragam")
    }

    @Test fun scrollKategoriTidakMemindahkanTab() {
        val aktif = mutableStateOf(Rute.KASIR)
        val tab = tabUtamaUntuk(Peran.OWNER)
        compose.setContent {
            OffCashPosTheme {
                Column(Modifier.fillMaxSize().geserTab(aktif.value, tab) { aktif.value = it }) {
                    Row(Modifier.fillMaxWidth().testTag("kategori-scroll").horizontalScroll(rememberScrollState())) {
                        repeat(10) { Box(Modifier.width(120.dp).height(60.dp)) { Text("Kat " + it) } }
                    }
                    Text(aktif.value.name)
                }
            }
        }
        compose.onNodeWithTag("kategori-scroll").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(Rute.KASIR, aktif.value) }
    }

    @Test fun swipeTidakMelewatiHakAksesAtauBatas() {
        val tab = tabUtamaUntuk(Peran.CASHIER)
        assertEquals(listOf(Rute.KASIR, Rute.KELOLA, Rute.AKUN), tab)
        assertEquals(Rute.KELOLA, tujuanGeserTab(Rute.KASIR, tab, -90f, 56f))
        assertNull(tujuanGeserTab(Rute.KASIR, tab, -15f, 56f))
        assertNull(tujuanGeserTab(Rute.AKUN, tab, -90f, 56f))
        assertNull(tujuanGeserTab(Rute.CHECKOUT, tab, -90f, 56f))
        assertTrue(tabUtamaUntuk(null).isEmpty())
    }
}
