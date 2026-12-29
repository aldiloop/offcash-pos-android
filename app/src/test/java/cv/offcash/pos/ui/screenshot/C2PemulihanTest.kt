package cv.offcash.pos.ui.screenshot

import android.app.Application
import androidx.room.Room
import cv.offcash.pos.data.*
import cv.offcash.pos.data.repository.*
import cv.offcash.pos.ui.viewmodel.CheckoutState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

internal val pemilikUji = User("u", null, "Pemilik Uji", Peran.OWNER, createdAt = 1, updatedAt = 1)
internal suspend fun AppDatabase.isiUjiC2() {
    outletDao().insert(Outlet("o", "Kedai Uji", kodeStruk = "UJI", mode = ModeUsaha.FNB, createdAt = 1, updatedAt = 1))
    userDao().upsert(pemilikUji)
    shiftDao().upsert(Shift("s", "o", "u", 1, modalAwal = 0, createdAt = 1, updatedAt = 1))
    mejaDao().upsert(DiningTable("t", "o", 1, "Teras", createdAt = 1, updatedAt = 1))
    produkDao().upsertKategori(Category("k", "o", nama = "Menu", createdAt = 1, updatedAt = 1))
    produkDao().upsert(Product(id = "p", outletId = "o", categoryId = "k", nama = "Paket makan",
        hargaJual = 39_000, stokAwal = 10, stok = 10, createdAt = 1, updatedAt = 1))
    orderDao().insertOrder(Order("a", "o", kasirId = "u", shiftId = "s", subtotal = 39_000, total = 39_000, createdAt = 2, updatedAt = 2))
    orderDao().upsertItem(OrderItem("i", "o", "a", "p", "Paket makan", 39_000, 0, 1, createdAt = 2, updatedAt = 2))
}

/** Room + SQLite berkas sementara, tanpa SQLCipher atau simulasi penghentian proses Android. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class C2PemulihanTest {
    @Test fun cicilanBukaUlangRoom() {
        val ctx = RuntimeEnvironment.getApplication()
        fun buka() = Room.databaseBuilder(ctx, AppDatabase::class.java, "c2-ulang.db").build()
        suspend fun denganDb(blok: suspend (AppDatabase) -> Unit) {
            val db = buka()
            try { blok(db) } finally { db.close() }
        }
        fun layanan(db: AppDatabase): PaymentUseCase {
            val port = RoomPortKasir(db)
            return PaymentUseCase(port, CheckoutUseCase(port))
        }
        runBlocking(Dispatchers.IO) {
            denganDb { db ->
                db.isiUjiC2()
                assertEquals(HasilBayarSebagian.Berhasil(false, 0, null), layanan(db).bayarTunaiSebagian("a", "u", 20_000, false))
            }
            denganDb { db ->
                val p = layanan(db)
                val ulang = CheckoutState(sisa = p.sisaBayar("a"), pembayaran = db.orderDao().ambilPayment("a"))
                assertNull(ulang.diterima)
                assertEquals(19_000L, ulang.sisa)
                assertEquals(20_000L, ulang.pembayaran.single().jumlah)
                val awal = db.orderDao().ambilOrder("a")!!
                assertNull(awal.nomorStruk)
                assertEquals(StatusOrder.OPEN, awal.status)
                assertEquals(10, db.produkDao().ambil("p")!!.stok)
                assertTrue(db.stokDao().daftarMutasi("o").isEmpty())
                assertEquals(0L, db.laporanDao().omzet("o", 0, Long.MAX_VALUE))
                assertTrue((p.bayarTunaiSebagian("a", "u", 19_000, false) as HasilBayarSebagian.Berhasil).lunas)
                assertFalse(p.bayarTunaiSebagian("a", "u", 19_000, false) is HasilBayarSebagian.Berhasil)
            }
            denganDb { db ->
                val akhir = db.orderDao().ambilOrder("a")!!
                assertEquals(StatusOrder.PAID, akhir.status)
                assertFalse(akhir.nomorStruk.isNullOrBlank())
                assertEquals(listOf(19_000L, 20_000L), db.orderDao().ambilPayment("a").map { it.jumlah }.sorted())
                assertEquals(9, db.produkDao().ambil("p")!!.stok)
                assertEquals(1, db.stokDao().daftarMutasi("o").size)
                assertEquals(39_000L, db.laporanDao().omzet("o", 0, Long.MAX_VALUE))
            }
        }
    }
}
