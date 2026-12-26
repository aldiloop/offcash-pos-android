package cv.offcash.pos.data.repository

import cv.offcash.pos.data.MetodeBayar
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Order
import cv.offcash.pos.data.OrderItem
import cv.offcash.pos.data.Outlet
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.PenyediaGateway
import cv.offcash.pos.data.Product
import cv.offcash.pos.data.Shift
import cv.offcash.pos.data.StatusBayar
import cv.offcash.pos.data.StatusOrder
import cv.offcash.pos.data.TipeProduk
import cv.offcash.pos.data.User
import cv.offcash.pos.data.Verifikasi
import cv.offcash.pos.ui.viewmodel.SumberQris
import cv.offcash.pos.ui.viewmodel.gatewayTersediaKonfirmasiManualQris
import cv.offcash.pos.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi A2: gagal membuat QR gateway tidak boleh jatuh ke Mode Demo. Flag `demo` dari UI
 * hanya sah bila gateway TIDAK terkonfigurasi (R16-AC2c); bila terkonfigurasi, QRIS demo ditolak
 * dan metode lain tercatat MANUAL, tidak pernah Verifikasi.DEMO.
 */
class KonfirmasiManualDemoTest {

    private lateinit var port: PortKasirMemori
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }
    private val kasir = "kasir-1"
    private val orderId = "ord-1"
    private val input = ManualInput("REF1234", "1234", "QRIS statis", null)

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 50_000,
            stokAwal = 10, stok = 10, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = kasir, status = StatusOrder.OPEN,
            subtotal = 50_000, total = 50_000, createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 50_000, hppSnapshot = 20_000, qty = 1, createdAt = waktu, updatedAt = waktu,
        )
    }

    private fun useCase(gatewayTerkonfigurasi: Boolean, modeDemo: Boolean = true): PaymentUseCase {
        val checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
        return PaymentUseCase(port, checkout, jam = jam, gatewayTerkonfigurasi = { gatewayTerkonfigurasi }, modeDemo = modeDemo)
    }

    private suspend fun PaymentUseCase.manual(metode: MetodeBayar, gatewayTersedia: Boolean, demo: Boolean) =
        konfirmasiManual(
            orderId, kasir, metode, null, 50_000, input, penyetujuId = null,
            gatewayTersedia = gatewayTersedia, batasManual = 500_000L, demo = demo,
        )

    @Test
    fun a_qrisDemoDitolakBilaGatewayTerkonfigurasi() = runBlocking {
        // Kondisi lama: QR gateway gagal dibuat, layar mengirim demo=true & gatewayTersedia=false.
        val h = useCase(gatewayTerkonfigurasi = true).manual(MetodeBayar.QRIS, gatewayTersedia = false, demo = true)

        assertEquals(HasilManual.ManualDitolakGatewayTersedia, h)
        assertTrue(port.payment.isEmpty())
        assertEquals(StatusOrder.OPEN, port.order.getValue(orderId).status)
    }

    @Test
    fun b_kartuDenganFlagDemoTercatatManualBilaGatewayTerkonfigurasi() = runBlocking {
        val h = useCase(gatewayTerkonfigurasi = true).manual(MetodeBayar.CARD, gatewayTersedia = false, demo = true)

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        val p = port.payment.values.single()
        assertEquals(StatusBayar.SUCCESS, p.status)
        assertEquals(Verifikasi.MANUAL, p.verifikasi)
    }

    @Test
    fun c_modeDemoTanpaKonfigurasiGatewayTetapBerjalan() = runBlocking {
        val h = useCase(gatewayTerkonfigurasi = false).manual(MetodeBayar.QRIS, gatewayTersedia = false, demo = true)

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        assertEquals(Verifikasi.DEMO, port.payment.values.single().verifikasi)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
    }

    @Test
    fun prodTanpaGatewayTidakMembuatPaymentQrDemo() = runBlocking {
        val hasil = useCase(gatewayTerkonfigurasi = false, modeDemo = false).buatPaymentQris(
            orderId, kasir, 50_000, "PP-demo", "qr-demo", waktu + 900_000, PenyediaGateway.MIDTRANS,
            demo = true,
        )
        assertNull(hasil)
        assertTrue(port.payment.isEmpty())
        assertEquals(StatusOrder.OPEN, port.order.getValue(orderId).status)
        assertEquals(10, port.produk.getValue("p1").stok)
    }

    @Test
    fun prodTanpaGatewayTidakMenerimaKonfirmasiDemo() = runBlocking {
        val h = useCase(gatewayTerkonfigurasi = false, modeDemo = false).manual(
            MetodeBayar.QRIS, gatewayTersedia = false, demo = true,
        )
        assertEquals(HasilManual.ManualDitolakGatewayTersedia, h)
        assertTrue(port.payment.isEmpty())
        assertEquals(StatusOrder.OPEN, port.order.getValue(orderId).status)
        assertEquals(10, port.produk.getValue("p1").stok)
    }

    @Test
    fun prodQrStatisTanpaGatewayTetapBisaDikonfirmasi() = runBlocking {
        val h = useCase(gatewayTerkonfigurasi = false, modeDemo = false).manual(
            MetodeBayar.QRIS, gatewayTersedia = false, demo = false,
        )
        assertEquals(HasilManual.Berhasil(lunas = true), h)
        assertEquals(Verifikasi.MANUAL, port.payment.values.single().verifikasi)
    }

    @Test
    fun d_qrisStatisOfflineTetapBolehManual() = runBlocking {
        // Gateway terkonfigurasi tetapi offline (gatewayTersedia=false), QR statis (demo=false).
        val h = useCase(gatewayTerkonfigurasi = true).manual(MetodeBayar.QRIS, gatewayTersedia = false, demo = false)

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        assertEquals(Verifikasi.MANUAL, port.payment.values.single().verifikasi)
    }

    @Test
    fun f_qrisStatisOfflineTetapDicatatWalauInternetKembaliSebelumKonfirmasi() = runBlocking {
        // Review A2 #2: QR statis tampil saat offline (gateway terkonfigurasi), pelanggan membayar,
        // lalu internet kembali sebelum kasir menekan konfirmasi. V11 dari layar QRIS mengikuti
        // sumber QR yang ditampilkan, bukan status online terbaru.
        val gatewayTersedia = gatewayTersediaKonfirmasiManualQris(SumberQris.STATIS)
        val h = useCase(gatewayTerkonfigurasi = true).manual(
            MetodeBayar.QRIS, gatewayTersedia = gatewayTersedia, demo = false,
        )

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        assertEquals(Verifikasi.MANUAL, port.payment.values.single().verifikasi)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
    }

    @Test
    fun g_qrDemoDariLayarTetapDitolakBilaGatewayDikonfigurasiBelakangan() = runBlocking {
        // V11 layar = false untuk DEMO, tetapi domain tetap menolak lewat demoSah (A2).
        val h = useCase(gatewayTerkonfigurasi = true).manual(
            MetodeBayar.QRIS, gatewayTersedia = gatewayTersediaKonfirmasiManualQris(SumberQris.DEMO), demo = true,
        )

        assertEquals(HasilManual.ManualDitolakGatewayTersedia, h)
        assertTrue(port.payment.isEmpty())
    }

    @Test
    fun e_qrisManualDitolakSelamaGatewayTersediaV11() = runBlocking {
        val h = useCase(gatewayTerkonfigurasi = true).manual(MetodeBayar.QRIS, gatewayTersedia = true, demo = false)

        assertEquals(HasilManual.ManualDitolakGatewayTersedia, h)
        assertTrue(port.payment.isEmpty())
    }
}
