package cv.offcash.pos.sync

import cv.offcash.pos.net.HttpClientPalsu
import cv.offcash.pos.net.JsonSederhana
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SyncPusatTest {
    private val proof = BuktiSync("TEST-DEVICE", "TEST-LICENSE")
    private val outlet = listOf("outlet")
    private val kode = "23456789AB"
    private val token = "a".repeat(64)

    @Test fun loginAndProvisionUseFixedEndpointAndVerifiedResponse() = runBlocking {
        val http = HttpClientPalsu()
        http.antre(http.ok(200, """{"access_token":"header.payload.signature"}"""),
            http.ok(200, """{"token":"$token","deviceCode":"A1"}"""))
        val api = ApiSyncPusat(http)
        val masuk = api.masuk("owner@example.test", "password-fixture")
        assertTrue(masuk is LoginSync.Berhasil)
        val h = api.daftarkan((masuk as LoginSync.Berhasil).jwt, "hp1", proof)
        assertTrue(h is HasilDaftarSync.Berhasil)
        assertEquals(SyncPusat.AUTH + "/auth/v1/token?grant_type=password", http.permintaan[0].url)
        assertEquals(SyncPusat.URL + "/v1/provision", http.permintaan[1].url)
        assertEquals("Bearer header.payload.signature", http.permintaan[1].header["Authorization"])
        assertEquals(SyncPusat.PUBLIC_KEY, http.permintaan[1].header["apikey"])
        assertFalse(http.permintaan[1].body!!.contains("password-fixture"))
        assertEquals("TEST-LICENSE", JsonSederhana.str(JsonSederhana.parseObjekAman(http.permintaan[1].body!!)!!, "activationCode"))
        assertFalse(h.toString().contains(token))
    }

    @Test fun redemptionOnlySendsLicenseToPinnedCentralEndpoint() = runBlocking {
        val http = HttpClientPalsu()
        val api = PairingSyncApi(http)
        assertEquals(HasilPairing.Gagal.AKSES, api.sambung(SyncPusat.URL,kode,"hp2",outlet))
        assertTrue(http.permintaan.isEmpty())
        http.antre(http.ok(200,"""{"token":"$token","deviceCode":"00","outletIds":["outlet"]}"""),
            http.ok(200,"""{"token":"$token","deviceCode":"00","outletIds":["outlet"]}"""))
        assertTrue(api.sambung(SyncPusat.URL,kode,"hp2",outlet,proof) is HasilPairing.Terhubung)
        assertTrue(api.sambung("https://merchant.example.test",kode,"hp2",outlet,proof) is HasilPairing.Terhubung)
        assertTrue(http.permintaan[0].body!!.contains("TEST-LICENSE"))
        assertEquals(SyncPusat.PUBLIC_KEY,http.permintaan[0].header["apikey"])
        assertFalse(http.permintaan[1].body!!.contains("TEST-LICENSE"))
        assertNull(http.permintaan[1].header["apikey"])
        assertNull(KodePairing.server("https://merchant.example.test/functions/v1/offcash-sync"))
        assertEquals(SyncPusat.URL, KodePairing.baca(KodePairing.qr(SyncPusat.URL,kode)!!)!!.url)
    }

    @Test fun signupAndInvalidResponseFailClosed() = runBlocking {
        val http = HttpClientPalsu()
        val api = ApiSyncPusat(http)
        http.antre(http.ok(200,"""{"user":{"id":"pending"}}"""),http.ok(200,"""{"token":"tiny","deviceCode":"A1"}"""),
            http.ok(403,"{}"))
        assertEquals(LoginSync.VerifikasiEmail, api.masuk("owner@example.test","password-fixture",daftar=true))
        assertEquals(HasilDaftarSync.Gagal, api.daftarkan("header.payload.signature","hp1",proof))
        assertEquals(HasilDaftarSync.Lisensi, api.daftarkan("header.payload.signature","hp1",proof))
    }
}
