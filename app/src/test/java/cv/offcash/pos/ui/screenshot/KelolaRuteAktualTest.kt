package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.screens.kelola.KelolaScreen
import cv.offcash.pos.ui.theme.OffCashPosTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w360dp-h800dp-port-mdpi",application=Application::class)
class KelolaRuteAktualTest {
 @get:Rule val compose=createComposeRule()
 @Test fun cariPromoTanpaMemilihProdukPertamaSecaraOtomatis() {
    val pilihan = androidx.compose.runtime.mutableStateOf<String?>(null)
    val daftar = (1..100).map {
        DataContohScreenshot.daftar.first().copy(id = "id$it", nama = "Menu $it", barcode = "SKU$it")
    }
    compose.setContent {
        OffCashPosTheme {
            androidx.compose.foundation.layout.Column {
                cv.offcash.pos.ui.screens.crm.PilihProdukPromo(daftar, pilihan.value) { pilihan.value = it }
            }
        }
    }
    val cari = compose.onNodeWithText("Cari nama atau barcode")
    cari.performTextReplacement("SKU99")
    compose.onNodeWithText("Menu 99").assertIsNotSelected().performClick().assertIsSelected()
    compose.runOnIdle { assertEquals("id99", pilihan.value) }
    cari.performTextReplacement("Tidak ada")
    compose.onNodeWithText("Produk tidak ditemukan").assertIsDisplayed()
    compose.runOnIdle { assertNull(pilihan.value) }
 }
 @Test fun pelangganDanPromoBedaTujuan() {
    val tujuan=mutableListOf<Rute>()
    compose.setContent {
        OffCashPosTheme {
            KelolaScreen(mode=ModeUsaha.RETAIL,peran=Peran.OWNER,onLaporan={},onPembelian={},onShift={},onPiutang={},onOutlet={},onSinkronisasi={},onCrm={tujuan.add(Rute.CRM)},onPromo={tujuan.add(Rute.PROMO)},onMeja={},onKelolaMeja={},onLaporanPajak={},onPaketBackup={},onCekMutasi={})
        }
    }
    compose.onNodeWithTag("kelola-list").performScrollToNode(hasText("Pelanggan"))
    compose.onNode(hasText("Pelanggan") and hasClickAction()).assertIsDisplayed().performClick()
    compose.onNodeWithTag("kelola-list").performScrollToNode(hasText("Promo & Voucher"))
    compose.onNode(hasText("Promo & Voucher") and hasClickAction()).assertIsDisplayed().performClick()
    compose.runOnIdle { assertEquals(listOf(Rute.CRM,Rute.PROMO),tujuan);assertNotEquals(Rute.CRM.path,Rute.PROMO.path) }
    compose.rekam("kelola-pelanggan-voucher-aktual")
 }
}
