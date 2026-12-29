package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import cv.offcash.pos.data.MetodeBayar
import cv.offcash.pos.data.Order
import cv.offcash.pos.data.OrderItem
import cv.offcash.pos.printer.DataStruk
import cv.offcash.pos.printer.ItemStruk
import cv.offcash.pos.printer.PembayaranStruk
import cv.offcash.pos.printer.ReceiptRenderer
import cv.offcash.pos.ui.screens.kasir.KeranjangAktif
import cv.offcash.pos.ui.screens.kasir.PembayaranIsi
import cv.offcash.pos.ui.screens.kasir.StrukTerbit
import cv.offcash.pos.ui.theme.OffCashPosTheme
import cv.offcash.pos.ui.viewmodel.CheckoutState
import cv.offcash.pos.ui.viewmodel.setelahPembayaranTercatat
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Data uji, komponen transaksi produksi. Tidak membuat pembayaran dan tidak menghubungi printer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-port-mdpi", application = Application::class)
class TransaksiC2Test {
    @get:Rule val compose = createComposeRule()
    private val order = Order(id = "a", outletId = "t", subtotal = 39_000, total = 39_000, createdAt = 0, updatedAt = 0)
    private val produk = listOf("Ayam geprek", "Es teh manis", "Air mineral").mapIndexed { i, nama ->
        OrderItem("i$i", "t", "a", "p$i", nama, listOf(15_000L, 5_000L, 4_000L)[i], 0, if (i == 0) 2 else 1,
            createdAt = 0, updatedAt = 0)
    }

    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun keranjangPendek() {
        var qty = 0
        var bayar = 0
        compose.setContent {
            OffCashPosTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KeranjangAktif(order, produk, null, null, onBayar = { bayar++ },
                        tahan = {}, pilihPelanggan = {}, lepasPelanggan = {}, voucher = {}, poin = {},
                        hapus = {}, ubahQty = { _, n -> qty = n }, ketikQty = {}, ubahCatatan = {})
                }
            }
        }
        compose.rekam("keranjang-360-pendek")
        compose.onAllNodesWithContentDescription("Tambah jumlah")[0].performClick()
        compose.onNodeWithText("Bayar").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(3, qty)
            assertEquals(1, bayar)
        }
    }

    private fun tunai(nominal: Long, nama: String, tombol: String) {
        val uang = mutableStateOf<Long?>(nominal)
        var bayar = 0
        compose.setContent {
            OffCashPosTheme {
                PembayaranIsi(order, produk, CheckoutState(diterima = uang.value, sisa = order.total),
                    MetodeBayar.CASH, setOf(MetodeBayar.CASH, MetodeBayar.QRIS), false, order.total,
                    onKembali = {}, onQris = {}, pilihMetode = {}, pilihKasbon = {},
                    ubahDiterima = { uang.value = it.toLongOrNull() }, nominalCepat = { uang.value = it },
                    bayar = { bayar++ }, bukaSplit = {}, bukaManual = {}, panelKasbon = {}, tombolKasbon = {})
            }
        }
        compose.rekam(nama)
        compose.onNodeWithText(tombol).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, bayar) }
        compose.onNodeWithText("Lainnya").performClick()
        compose.onNodeWithText("Split Bayar", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun tunaiPenuh() = tunai(50_000, "bayar-360", "Bayar Rp39.000")

    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi")
    fun tunaiSebagian() = tunai(20_000, "bayar-sebagian-pendek", "Bayar sebagian Rp20.000")

    @Test fun uangSebagianTidakTerpakaiDuaKali() {
        val state = mutableStateOf(CheckoutState(diterima = 20_000, sisa = 39_000))
        val catatan = mutableListOf<Long>()
        compose.setContent {
            OffCashPosTheme {
                PembayaranIsi(order, produk, state.value, MetodeBayar.CASH, setOf(MetodeBayar.CASH),
                    false, state.value.sisa, onKembali = {}, onQris = {}, pilihMetode = {}, pilihKasbon = {},
                    ubahDiterima = {}, nominalCepat = { state.value = state.value.copy(diterima = it) },
                    bayar = {
                        catatan.add(requireNotNull(state.value.diterima))
                        state.value = state.value.setelahPembayaranTercatat(19_000, emptyList())
                    }, bukaSplit = {}, bukaManual = {}, panelKasbon = {}, tombolKasbon = {})
            }
        }
        compose.onNodeWithText("Bayar sebagian Rp20.000").performClick()
        val bayar = compose.onNodeWithText("Bayar Rp19.000")
        bayar.assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle { assertEquals(listOf(20_000L), catatan) }
        compose.rekam("sisa-setelah-cicilan")
        compose.onNodeWithText("Uang pas").performClick()
        bayar.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(listOf(20_000L, 19_000L), catatan) }
    }

    @Test fun struk() {
        val d = DataStruk("Kedai Uji", nomorStruk = "UJI-0128", waktu = "20 Des 2026, 12.05",
            item = produk.map { ItemStruk(it.namaSnapshot, it.qty, it.hargaSnapshot, it.qty * it.hargaSnapshot) },
            subtotal = order.subtotal, total = order.total, pembayaran = listOf(PembayaranStruk("Tunai", 50_000)),
            kembalian = 11_000)
        val teks = ReceiptRenderer.keTeks(ReceiptRenderer.tataLetak(d), 32)
        var cetak = 0
        compose.setContent {
            OffCashPosTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StrukTerbit(d, teks, true, false, false, true, { cetak++ }, {}, {}, {})
                    }
                }
            }
        }
        compose.rekam("struk-360")
        for (label in listOf("Bagikan sebagai teks", "Bagikan sebagai gambar")) {
            val hasil = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            compose.onNodeWithText(label, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(hasil) }
            check(!hasil.single().hasVisualOverflow) { "Teks terpotong: $label" }
        }
        compose.onNodeWithText("Cetak struk", ignoreCase = true).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, cetak) }
    }
}
