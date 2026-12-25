package cv.offcash.pos.data.repository

import cv.offcash.pos.data.DiningTable
import cv.offcash.pos.data.ModeUsaha
import cv.offcash.pos.data.Outlet
import cv.offcash.pos.data.PenyediaGateway
import cv.offcash.pos.data.Peran
import cv.offcash.pos.data.Product
import cv.offcash.pos.data.Shift
import cv.offcash.pos.data.StatusMeja
import cv.offcash.pos.data.StatusOrder
import cv.offcash.pos.data.TipeProduk
import cv.offcash.pos.data.User
import cv.offcash.pos.payment.StatusGateway
import cv.offcash.pos.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi F8: bill meja yang dilunasi lewat QRIS gateway (dicek oleh VerifikasiWorker atau
 * layar QRIS) harus membuat meja Kosong. Urutan yang diuji sama dengan worker: hasil gateway
 * SUCCESS diterapkan, lalu [BillMejaUseCase.kosongkanMejaUntukOrder] dipanggil. QRIS untuk
 * sebagian tagihan juga SUCCESS, jadi meja wajib tetap Terisi selama bill masih OPEN.
 */
class MejaSetelahQrisTest {

    private lateinit var port: PortKasirMemori
    private lateinit var meja: PortMejaMemori
    private lateinit var bill: BillMejaUseCase
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        meja = PortMejaMemori(port)
        port.outlet["o1"] = Outlet(id = "o1", nama = "Kafe Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi", hargaJual = 50_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        meja.meja["m1"] = DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L)
        bill = BillMejaUseCase(port, meja, premium = { true }, jam = jam)
        payment = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)
    }

    private fun m1() = meja.meja.getValue("m1")

    private suspend fun bukaBill(): String {
        val o = (bill.bukaBill("o1", "m1", kasir) as HasilBukaBill.Berhasil).order
        assertTrue(bill.tambahRonde(o.id, listOf(ItemRonde("p1", 1))) is HasilRonde.Berhasil)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        return o.id
    }

    /** QRIS [jumlah] dibayar pelanggan, gateway melapor SUCCESS, lalu meja dirapikan. */
    private suspend fun qrisSukses(orderId: String, jumlah: Long, ke: Int) {
        val qr = payment.buatPaymentQris(
            orderId, kasir, jumlah, "PP-$orderId-$ke", "qr", waktu + 900_000, PenyediaGateway.MIDTRANS,
        )!!
        assertTrue(payment.terapkanHasilGateway(qr.id, StatusGateway.SUCCESS, jumlah, kasir, izinkanStokMinus = false))
        bill.kosongkanMejaUntukOrder(orderId)
    }

    @Test
    fun qrisLunasMengosongkanMeja() = runBlocking {
        val id = bukaBill()

        qrisSukses(id, port.order.getValue(id).total, ke = 1)

        assertEquals(StatusOrder.PAID, port.order.getValue(id).status)
        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)
    }

    @Test
    fun qrisSebagianMejaTetapTerisiSampaiLunas() = runBlocking {
        val id = bukaBill()
        val total = port.order.getValue(id).total

        qrisSukses(id, total - 10_000, ke = 1)

        assertEquals(StatusOrder.OPEN, port.order.getValue(id).status)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(id, m1().billAktifId)

        qrisSukses(id, 10_000, ke = 2)

        assertEquals(StatusOrder.PAID, port.order.getValue(id).status)
        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)
    }
}
