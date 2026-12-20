package cv.offcash.pos.data.repository

import cv.offcash.pos.data.JenisPajak
import cv.offcash.pos.data.Order
import cv.offcash.pos.data.SyncStatus
import cv.offcash.pos.util.BiayaTambahan
import cv.offcash.pos.util.PriceCalculator
import cv.offcash.pos.util.RincianHarga

/** Service charge + pajak outlet untuk satu perhitungan Order (R45). */
data class BiayaOutlet(val biaya: BiayaTambahan = BiayaTambahan.TIDAK_ADA, val jenisPajak: JenisPajak = JenisPajak.PB1)

/** Baca pengaturan service/pajak outlet; outlet tidak ditemukan = tanpa biaya. */
suspend fun PortKasir.biayaOutlet(outletId: String): BiayaOutlet {
    val o = ambilOutlet(outletId) ?: return BiayaOutlet()
    return BiayaOutlet(BiayaTambahan.aman(o.servicePersen, o.pajakPersen, o.pembulatan), o.jenisPajak)
}

/** [kalkulator] dengan service/pajak outlet Order ini. */
suspend fun PortKasir.kalkulatorOutlet(kalkulator: PriceCalculator, outletId: String): Pair<PriceCalculator, BiayaOutlet> {
    val b = biayaOutlet(outletId)
    return kalkulator.denganBiaya(b.biaya) to b
}

/** Salin hasil hitung ke kolom uang Order, termasuk snapshot persen service/pajak (R45). */
fun Order.denganRincian(r: RincianHarga, b: BiayaOutlet, waktu: Long): Order = copy(
    subtotal = r.subtotal, diskonPromo = r.potonganPromo, diskonMember = r.diskonMember,
    diskonVoucher = r.diskonVoucher, potonganPoin = r.potonganPoin, diskon = r.totalDiskon,
    service = r.service, servicePersen = b.biaya.servicePersen,
    pajak = r.pajak, pajakPersen = b.biaya.pajakPersen, jenisPajak = b.jenisPajak, pembulatan = r.pembulatan,
    total = r.total, updatedAt = waktu, syncStatus = SyncStatus.PENDING,
)
