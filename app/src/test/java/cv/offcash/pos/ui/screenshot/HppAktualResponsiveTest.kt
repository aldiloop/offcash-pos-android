package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cv.offcash.pos.ui.navigation.Rute
import cv.offcash.pos.ui.screens.hpp.HitungHppIsi
import cv.offcash.pos.ui.viewmodel.DraftBaris
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class HppAktualResponsiveTest {
    @get:Rule val compose = createComposeRule()
    private val simpan = mutableListOf<List<Any>>()

    private fun layar() {
        compose.setContent {
            BingkaiTab(Rute.HITUNG_HPP) {
                var batch by remember { mutableIntStateOf(10) }
                var draft by remember { mutableStateOf(listOf(DraftBaris("b1", 1000.0))) }
                HitungHppIsi(
                    menu = DataContohScreenshot.daftar,
                    bahan = DataContohScreenshot.bahan,
                    bahanAktif = DataContohScreenshot.bahan,
                    riwayat = emptyList(),
                    menuTerpilihId = "f2",
                    produkTerpilih = DataContohScreenshot.favorit[1],
                    draftBaris = draft,
                    draftHasilBatch = batch,
                    biayaTenaga = emptyList(),
                    biayaOverhead = emptyList(),
                    sedangMenyimpan = false,
                    pesan = null, onKembali = {}, onPilihMenu = {},
                    onSetJumlahProduksi = { batch = it },
                    onUbahDraftQty = { id, qty -> draft = draft.map { if (it.bahanId == id) it.copy(qtyTampil = qty) else it } },
                    onHapusDraftBaris = { id -> draft = draft.filter { it.bahanId != id } },
                    onTambahDraftBaris = { id, qty -> draft = draft + DraftBaris(id, qty) },
                    onTambahBiaya = { _, _ -> }, onUbahBiaya = { _, _, _, _ -> }, onHapusBiaya = { _, _ -> },
                    onSimpan = { n, t, o, h, j -> simpan.add(listOf(n, t, o, h, j)) },
                    onSimpanBahan = { _, _, _, _, _, _, _, _ -> }, onBeliBahan = { _, _, _ -> },
                    onNonaktifkanBahan = {}, onPesanDitampilkan = {},
                )
            }
        }
    }

    @Test fun ringkasanDanTombolSimpanTetapTerlihatDenganAksiAsli() {
        layar()
        compose.onNodeWithText("HPP per porsi").assertIsDisplayed()
        compose.onNodeWithText("Rp3.600").assertIsDisplayed()
        compose.onNodeWithText("Simpan produk").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Harga jual (Rp)").assertIsDisplayed()
        compose.onNodeWithText("Laba Rp11.400/porsi").assertIsDisplayed()
        compose.onNodeWithText("Tambah bahan").assertIsDisplayed()
        compose.rekam("hpp-aktual-360")
        val jumlah = compose.onNodeWithText("Porsi", substring = false)
        jumlah.performTextReplacement("0")
        compose.onNodeWithText("Simpan produk").assertIsNotEnabled()
        jumlah.performTextReplacement("20")
        compose.onNodeWithText("Rp1.800").assertIsDisplayed()
        compose.onNodeWithText("Simpan produk").performClick()
        compose.runOnIdle { assertEquals(listOf("",0L,0L,15000L,"20"), simpan.single()) }
    }

    @Test fun pilihBahanDariMasterBukanChipYangMeluap() {
        layar()
        compose.onNodeWithText("Tambah bahan").performClick()
        compose.onNodeWithText("Cari bahan").performScrollTo().performTextReplacement("Nasi")
        compose.onNode(hasText("Nasi") and hasClickAction() and !hasSetTextAction()).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Jumlah Nasi").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Jumlah (g)").performScrollTo().performTextReplacement("100")
        compose.onNodeWithText("Tambah", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Rp3.700").assertIsDisplayed()
    }
}
