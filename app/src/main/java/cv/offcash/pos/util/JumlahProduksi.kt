package cv.offcash.pos.util

fun jumlahProduksiValid(teks: String): Int? =
    teks.takeIf { it.length in 1..5 && it.all { c -> c in '0'..'9' } }?.toIntOrNull()?.takeIf { it > 0 }
