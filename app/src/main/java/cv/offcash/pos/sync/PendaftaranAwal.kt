package cv.offcash.pos.sync

import androidx.room.withTransaction
import cv.offcash.pos.data.AppDatabase
import cv.offcash.pos.data.repository.PayloadSync
import kotlinx.coroutines.flow.first

/**
 * Pendaftaran awal sync (T10A.10, R44-AC2): saat Owner mengaktifkan sinkronisasi untuk pertama
 * kali (setelah "Tes Koneksi" berhasil), semua data dalam cakupan (R43-AC7) didaftarkan ke
 * SyncQueue agar push pertama mengirim seluruh isi HP ini ke server.
 *
 * - Berjalan dalam satu transaksi; bila sudah ada antrean untuk record yang sama, tidak
 *   diduplikasi (idempotensi: aktivasi ulang tidak menggandakan antrean).
 * - Cakupan sama dengan pull: master, transaksi final (PAID/VOID/MERGED + item + payment),
 *   shift tertutup, pengeluaran, PO, mutasi stok, kas, ledger poin, audit, promo, voucher.
 *   Bill OPEN/HELD, status meja, hash PIN, dan kode pemulihan TIDAK didaftarkan (R43-AC7).
 * - Mengembalikan jumlah entri baru yang didaftarkan (untuk indikator progres di layar).
 */
class PendaftaranAwal(private val db: AppDatabase) {

    suspend fun daftarkanSemua(jamSekarang: Long): Int {
        var jumlah = 0
        db.withTransaction {
            val sudahAda = db.syncDao().ambilSemua()
                .map { it.entityType to it.entityId }.toMutableSet()
            suspend fun antrekan(entri: cv.offcash.pos.data.SyncQueue): Boolean {
                if (!sudahAda.add(entri.entityType to entri.entityId)) return false
                db.syncDao().antrekan(entri.copy(createdAt = jamSekarang))
                jumlah++
                return true
            }
            for (outlet in db.outletDao().observeSemua().first()) {
                val outletId = outlet.id
                antrekan(PayloadSync.outlet(outlet, outlet.updatedAt))
                for (user in db.userDao().ambilSemua()) {
                    if (user.outletId == null || user.outletId == outletId) {
                        antrekan(PayloadSync.pengguna(user, user.updatedAt))
                    }
                }
                for (kategori in db.produkDao().ambilKategori(outletId)) {
                    antrekan(PayloadSync.kategori(kategori, kategori.updatedAt))
                }
                for (produk in db.produkDao().daftarProduk(outletId)) {
                    antrekan(PayloadSync.produk(produk, produk.updatedAt))
                }
                for (meja in db.mejaDao().observeMeja(outletId).first()) {
                    antrekan(PayloadSync.meja(meja, meja.updatedAt))
                }
                for (pelanggan in db.pelangganDao().daftarPelanggan(outletId)) {
                    antrekan(PayloadSync.pelanggan(pelanggan, pelanggan.updatedAt))
                }
                for (ledger in db.pelangganDao().daftarLedger(outletId)) {
                    antrekan(PayloadSync.ledger(ledger, ledger.updatedAt))
                }
                for (promo in db.promoDao().observePromo(outletId).first()) {
                    antrekan(PayloadSync.promo(promo, promo.updatedAt))
                }
                for (voucher in db.promoDao().daftarVoucher(outletId)) {
                    antrekan(PayloadSync.voucher(voucher, voucher.updatedAt))
                }
                for (supplier in db.pembelianDao().observeSupplier(outletId).first()) {
                    antrekan(PayloadSync.supplier(supplier, supplier.updatedAt))
                }
                for (po in db.pembelianDao().observePo(outletId).first()) {
                    antrekan(PayloadSync.purchaseOrder(po, po.updatedAt))
                    for (item in db.pembelianDao().ambilItemPo(po.id)) {
                        antrekan(PayloadSync.purchaseOrderItem(item, item.updatedAt))
                    }
                }
                for (mutasi in db.stokDao().daftarMutasi(outletId)) {
                    antrekan(PayloadSync.mutasi(mutasi, mutasi.updatedAt))
                }
                for (shift in db.shiftDao().daftarShift(outletId)) {
                    if (shift.selesai != null) antrekan(PayloadSync.shift(shift, shift.updatedAt))
                    for (kas in db.shiftDao().observeKas(shift.id).first()) {
                        antrekan(PayloadSync.kas(kas, kas.updatedAt))
                    }
                }
                for (pengeluaran in db.expenseDao().daftarExpense(outletId)) {
                    antrekan(PayloadSync.expense(pengeluaran, pengeluaran.updatedAt))
                }
                for (order in db.orderDao().daftarOrderFinal(outletId)) {
                    antrekan(PayloadSync.order(order, order.updatedAt))
                    for (item in db.orderDao().ambilItem(order.id)) {
                        antrekan(PayloadSync.item(item, item.updatedAt))
                    }
                    for (payment in db.orderDao().ambilPayment(order.id)) {
                        antrekan(PayloadSync.payment(payment, payment.updatedAt))
                    }
                }
                for (audit in db.auditDao().daftarAudit(outletId)) {
                    antrekan(PayloadSync.audit(audit, audit.updatedAt))
                }
            }
        }
        return jumlah
    }
}
