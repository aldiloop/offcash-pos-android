package cv.offcash.pos.util

/** UPC-A dan EAN-13 awalan 0 adalah representasi GTIN yang sama. Selalu coba kode persis dahulu. */
fun barcodeProdukAlternatif(kode: String): String? {
    if (!kode.all { it in '0'..'9' }) return null
    if (kode.length != 12 && (kode.length != 13 || !kode.startsWith("0"))) return null
    val digit = kode.map { it - '0' }
    val jumlah = digit.dropLast(1).asReversed().mapIndexed { i, n -> n * if (i % 2 == 0) 3 else 1 }.sum()
    if ((10 - jumlah % 10) % 10 != digit.last()) return null
    return if (kode.length == 12) "0$kode" else kode.drop(1)
}
