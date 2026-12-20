package cv.offcash.pos.ui.screenshot

import cv.offcash.pos.data.BahanBaku
import cv.offcash.pos.data.Category
import cv.offcash.pos.data.Product

/**
 * Data contoh KHUSUS screenshot test (bukan data produksi). Meniru isi acuan vc9
 * design-terapan-2026-12-16: outlet "aldi store", produk Air Mineral 600ml, Ayam Geprek,
 * Es Teh Manis, Bakso Sapi, Beras 5kg, Cokelat Batang, dan resep Ayam Geprek Rp65.000.
 * Dipakai hanya oleh screenshot test headless di paket ini.
 */
object DataContohScreenshot {

    const val OUTLET_ID = "outlet-demo"

    private fun produk(
        id: String,
        nama: String,
        harga: Long,
        kategori: String = "makanan",
        favorit: Boolean = false,
        stok: Int = 20,
        stokMinimum: Int = 5,
        lacakStok: Boolean = true,
    ) = Product(
        id = id,
        outletId = OUTLET_ID,
        categoryId = kategori,
        nama = nama,
        hargaJual = harga,
        isFavorit = favorit,
        stok = stok,
        stokMinimum = stokMinimum,
        lacakStok = lacakStok,
        createdAt = 1L,
        updatedAt = 1L,
    )

    val kategori = listOf(
        Category(id = "makanan", outletId = OUTLET_ID, nama = "Makanan", urutan = 1, createdAt = 1L, updatedAt = 1L),
        Category(id = "minuman", outletId = OUTLET_ID, nama = "Minuman", urutan = 2, createdAt = 1L, updatedAt = 1L),
        Category(id = "snack", outletId = OUTLET_ID, nama = "Snack", urutan = 3, createdAt = 1L, updatedAt = 1L),
        Category(id = "sembako", outletId = OUTLET_ID, nama = "Sembako", urutan = 4, createdAt = 1L, updatedAt = 1L),
    )

    /** Tiga favorit acuan: Air Mineral 600ml, Ayam Geprek, Es Teh Manis. */
    val favorit = listOf(
        produk("f1", "Air Mineral 600ml", 4_000, "minuman", favorit = true, stok = 46),
        produk("f2", "Ayam Geprek", 15_000, favorit = true, stok = 0),
        produk("f3", "Es Teh Manis", 5_000, "minuman", favorit = true),
    )

    /** Daftar Produk acuan: dua habis (Ayam Geprek, Bakso Sapi) + Keripik menipis. */
    val daftar = favorit + listOf(
        produk("p4", "Bakso Sapi", 15_000, stok = 0),
        produk("p5", "Beras 5kg", 65_000, "sembako"),
        produk("p6", "Cokelat Batang", 10_000, "snack", stok = 35),
        produk("p7", "Keripik Singkong", 8_000, "snack", stok = 3, stokMinimum = 5),
    )

    /** Urutan grid Kasir acuan: Bakso Sapi, Beras 5kg di baris pertama. */
    val daftarKasir = listOf(daftar[3], daftar[4], daftar[5], daftar[6], daftar[0], daftar[1], daftar[2])

    /** Bahan resep Ayam Geprek acuan: total Rp65.000 untuk 10 porsi (HPP Rp6.500). */
    val bahan = listOf(
        BahanBaku(id = "b1", outletId = OUTLET_ID, nama = "Ayam", satuan = "g", satuanBeli = "kg", faktorKonversi = 1000.0, hargaPerSatuan = 36, stok = 2_000.0, stokMinimum = 500.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b2", outletId = OUTLET_ID, nama = "Nasi", satuan = "g", satuanBeli = "kg", faktorKonversi = 1000.0, hargaPerSatuan = 10, stok = 5_000.0, stokMinimum = 1_000.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b3", outletId = OUTLET_ID, nama = "Tepung & bumbu", satuan = "paket", hargaPerSatuan = 8_000, stok = 10.0, stokMinimum = 2.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b4", outletId = OUTLET_ID, nama = "Sambal", satuan = "resep", hargaPerSatuan = 6_000, stok = 10.0, stokMinimum = 2.0, createdAt = 1L, updatedAt = 1L),
        BahanBaku(id = "b5", outletId = OUTLET_ID, nama = "Minyak", satuan = "ml", satuanBeli = "liter", faktorKonversi = 1000.0, hargaPerSatuan = 10, stok = 1_000.0, stokMinimum = 200.0, createdAt = 1L, updatedAt = 1L),
    )
}
