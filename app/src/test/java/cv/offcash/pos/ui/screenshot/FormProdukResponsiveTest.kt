package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import cv.offcash.pos.ui.screens.inventori.IsiFormProduk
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
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-mdpi", application = Application::class)
class FormProdukResponsiveTest {
    @get:Rule val compose = createComposeRule()

    private fun form(fontScale: Float) {
        compose.setContent {
            OffCashPosTheme {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    IsiFormProduk(
                        ada = null, kategori = emptyList(), barcodeAwal = "8997225843067",
                        modalResep = null, onSimpan = { _, _ -> }, onBatal = {},
                    )
                }
            }
        }
    }

    @Test fun hargaDanModalSejajarDiHp() {
        form(1f)
        val harga = compose.onNodeWithText("Harga jual (Rp)", useUnmergedTree = true)
        val modal = compose.onNodeWithText("Modal (Rp)", useUnmergedTree = true)
        harga.performScrollTo()
        harga.assertIsDisplayed(); modal.assertIsDisplayed()
        assertEquals(harga.fetchSemanticsNode().boundsInRoot.top, modal.fetchSemanticsNode().boundsInRoot.top, 1f)
        compose.onNodeWithText("Simpan").assertIsNotEnabled()
        compose.rekam("form-produk-360-harga")
    }

    @Test fun fontBesarKolomBerurutan() {
        form(1.4f)
        val harga = compose.onNodeWithText("Harga jual (Rp)", useUnmergedTree = true)
        val modal = compose.onNodeWithText("Modal (Rp)", useUnmergedTree = true)
        modal.performScrollTo()
        assertTrue(modal.fetchSemanticsNode().boundsInRoot.top > harga.fetchSemanticsNode().boundsInRoot.top)
        compose.rekam("form-produk-font-besar")
    }

    @Test fun tambahCepatDenganBarcode() {
        val hasil = mutableListOf<List<Any>>()
        compose.setContent {
            OffCashPosTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.4f)) {
                    cv.offcash.pos.ui.screens.inventori.FormProdukCepat("8997225843067", false, null, {}) {
                            nama, harga, modal, stok, barcode ->
                        hasil.add(listOf(nama, harga, modal, stok, barcode))
                    }
                }
            }
        }
        compose.onNodeWithText("8997225843067").performScrollTo().assertIsDisplayed()
        val input = compose.onAllNodes(hasSetTextAction())
        input[1].performScrollTo().performTextReplacement("Kopi")
        input[2].performScrollTo().performTextReplacement("10000000001")
        val simpan = compose.onNodeWithText("Simpan")
        simpan.assertIsNotEnabled()
        input[2].performTextReplacement("12500")
        input[3].performScrollTo().performTextReplacement("4")
        val tambah = compose.onNodeWithText("Simpan dan tambah 1")
        tambah.assertIsDisplayed().assertIsEnabled()
        compose.rekam("produk-cepat-barcode")
        assertTrue(hasil.isEmpty())
        tambah.performClick()
        compose.runOnIdle { assertEquals(listOf("Kopi", 12500L, 0L, 4, "8997225843067"), hasil.single()) }
    }
}
