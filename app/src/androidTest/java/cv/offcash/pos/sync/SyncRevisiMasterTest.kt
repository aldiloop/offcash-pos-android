package cv.offcash.pos.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cv.offcash.pos.data.*
import cv.offcash.pos.data.repository.PayloadSync
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Derived stock changes must not mask a newer master record pulled from another HP. */
@RunWith(AndroidJUnit4::class)
class SyncRevisiMasterTest {
    private lateinit var db: AppDatabase
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun buka() {
        context.deleteDatabase("uji-revisi-sync.db")
        db = Room.databaseBuilder(context, AppDatabase::class.java, "uji-revisi-sync.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-revisi-sync".toByteArray())).build()
    }
    @After fun tutup() { db.close(); context.deleteDatabase("uji-revisi-sync.db") }

    @Test fun stokCacheTidakMenutupiEditMaster() = runBlocking {
        val p = Product(id="p1", outletId="o1", categoryId="k1", nama="Kopi", hargaJual=1000,
            stokAwal=10, stok=10, createdAt=1, updatedAt=10)
        db.produkDao().upsert(p)
        db.produkDao().tambahStok("p1", -1)
        assertEquals(10L, db.produkDao().ambil("p1")!!.updatedAt)
        db.produkDao().setStok("p1", 8)
        assertEquals(10L, db.produkDao().ambil("p1")!!.updatedAt)
        val q = PayloadSync.produk(p.copy(hargaJual=2000, updatedAt=20), 20)
        val c = PerubahanSync(q.entityType,q.entityId,q.outletId,q.operasi,q.updatedAt,q.payload)
        PenerapPull(db).terapkan("o1", listOf(c), 1000)
        assertEquals(2000L, db.produkDao().ambil("p1")!!.hargaJual)
        assertEquals(20L, db.produkDao().ambil("p1")!!.updatedAt)
    }

    @Test fun pendaftaranAwalTidakMenstempelUlangVersiLama() = runBlocking {
        db.outletDao().upsert(Outlet(id="o1",nama="Toko",kodeStruk="TOK",mode=ModeUsaha.RETAIL,createdAt=1,updatedAt=10))
        PendaftaranAwal(db).daftarkanSemua(1000)
        val q = db.syncDao().ambilSemua().single { it.entityType == "outlets" }
        assertEquals(10L,q.updatedAt)
        assertEquals(1000L,q.createdAt)
        assertEquals(0,PendaftaranAwal(db).daftarkanSemua(2000))
    }
}
