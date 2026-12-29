package cv.offcash.pos.sync

import cv.offcash.pos.net.HttpClientPalsu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PairingSyncTest {
    private val url = "https://sync.example.com"
    private val kode = "ABCD234567"
    private val outlet = listOf("outlet-1")
    private val token = "x".repeat(43)

    @Test fun batasServerDanWaktuMonotonTetapBerlakuSaatDialogDibukaUlang() {
        val u = HasilPairing.Undangan(kode, 900_000L, url, 100_000L)
        assertEquals(300, u.sisaDetik(100_000, 600_000))
        assertEquals(80, u.sisaDetik(320_000, 820_000))
        assertEquals(80, u.sisaDetik(320_000, 400_000))
        assertEquals(1, u.sisaDetik(320_000, 899_999))
        assertEquals(0, u.sisaDetik(320_000, 900_000))
        assertEquals(0, u.sisaDetik(400_000, 300_000))
        assertEquals(0, u.sisaDetik(1, 400_000))
        assertFalse(KodePairing.valid(kode + "X"))
    }

    @Test fun QRHanyaUndanganDanAlamat() {
        val qr = requireNotNull(KodePairing.qr(url, "abcd2-34567"))
        val isi = requireNotNull(KodePairing.baca(qr))
        assertEquals(url, isi.url)
        assertEquals(kode, isi.kode)
        assertFalse(qr.contains(token))
        for (s in listOf("http://sync.example.com", "https://owner@sync.example.com", "$url?token=x", "$url/path", "$url#frag"))
            assertNull(KodePairing.qr(s, kode))
        assertNull(KodePairing.baca("8997225843067"))
        assertNull(KodePairing.baca("OFFCASH-PAIR1|$url|0000000000"))
    }

    @Test fun undanganMemakaiTokenHanyaKeServerUtama() = runBlocking {
        val h = HttpClientPalsu()
        h.antre(h.ok(isi = """{"code":"$kode","expiresAt":123456789,"outletIds":["outlet-1"]}"""))
        val res = PairingSyncApi(h) { 500L }.undang(KonfigurasiSync(url, token, "hp1", "A1"), outlet)
        assertTrue(res is HasilPairing.Undangan)
        assertEquals("$url/v1/pairing/invite", h.permintaan.single().url)
        assertEquals("Bearer $token", h.permintaan.single().header["Authorization"])
        assertFalse(res.toString().contains(kode))
    }

    @Test fun redeemTidakMengirimTokenLamaDanValidasiOutlet() = runBlocking {
        val h = HttpClientPalsu()
        val ok = """{"token":"$token","deviceCode":"00","outletIds":["outlet-1"]}"""
        h.antre(h.ok(isi = ok))
        val res = PairingSyncApi(h).sambung(url, kode, "hp2", outlet)
        assertTrue(res is HasilPairing.Terhubung)
        assertEquals("00", (res as HasilPairing.Terhubung).kodePerangkat)
        assertFalse(res.toString().contains(token))
        assertEquals("$url/v1/pairing/redeem", h.permintaan.single().url)
        assertTrue(h.permintaan.single().header.isEmpty())
        assertFalse(h.permintaan.single().body.orEmpty().contains(token))
        h.antre(h.ok(isi = ok.replace("outlet-1", "outlet-b")))
        assertEquals(HasilPairing.Gagal.SERVER, PairingSyncApi(h).sambung(url, kode, "hp2", outlet))
    }

    @Test fun kesalahanTidakMengaktifkanSinkronisasi() = runBlocking {
        val h = HttpClientPalsu()
        h.antre(h.ok(409), h.ok(404), h.ok(429), h.ok(302), h.ok(200, "{}"))
        val api = PairingSyncApi(h)
        assertEquals(HasilPairing.Gagal.OUTLET, api.sambung(url, kode, "hp2", outlet))
        assertEquals(HasilPairing.Gagal.KODE, api.sambung(url, kode, "hp2", outlet))
        assertEquals(HasilPairing.Gagal.BATAS, api.sambung(url, kode, "hp2", outlet))
        assertEquals(HasilPairing.Gagal.SERVER, api.sambung(url, kode, "hp2", outlet))
        assertEquals(HasilPairing.Gagal.SERVER, api.sambung(url, kode, "hp2", outlet))
        assertEquals(HasilPairing.Gagal.INPUT, api.sambung("http://sync.example.com", kode, "hp2", outlet))
        assertEquals(5, h.permintaan.size)
    }

    @Test fun pencabutanHarusDikonfirmasiUntukHpTujuan() = runBlocking {
        val h = HttpClientPalsu()
        val api = PairingSyncApi(h)
        val k = KonfigurasiSync(url, token, "hp1", "A1")
        h.antre(h.ok(200, """{"revoked":true,"deviceCode":"B2"}"""),
            h.ok(200, """{"revoked":true,"deviceCode":"B1"}"""))
        org.junit.Assert.assertFalse(api.cabut(k, "A1"))
        org.junit.Assert.assertFalse(api.cabut(k, "B1"))
        org.junit.Assert.assertTrue(api.cabut(k, "B1"))
    }
}
