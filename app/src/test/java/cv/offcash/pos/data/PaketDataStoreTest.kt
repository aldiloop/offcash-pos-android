package cv.offcash.pos.data

import androidx.datastore.preferences.core.*
import cv.offcash.pos.util.Aktivasi
import cv.offcash.pos.util.Fitur
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.time.LocalDate
import java.util.Base64
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

class PaketDataStoreTest {
    @get:Rule val temp = TemporaryFolder()
    private val pair = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()
    private val pk = Base64.getEncoder().encodeToString(pair.public.encoded)
    private val hari = LocalDate.now().toEpochDay()
    private val now = System.currentTimeMillis()
    private fun buat(tier: String, t: Long = hari, akhir: Long = hari + 30): String {
        val prefix = when (tier) { "STANDARD" -> "V3S"; "PREMIUM" -> "V3P"; else -> "" }
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(pair.private)
            update(if (prefix.isEmpty()) Aktivasi.pesan("hp", t, akhir)
                else "offcash-aktivasi-v3:$tier:hp:$t:$akhir".toByteArray())
            sign()
        }
        return prefix + Aktivasi.susunKode(t, akhir, checkNotNull(Aktivasi.derKeMentah(der)))
    }

    @Test fun statusPerpanjanganMemerlukanIdentitasSah() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val db = PreferenceDataStoreFactory.create(scope = scope) { temp.root.resolve("status.preferences_pb") }
        try {
            val s = SettingsStore(db, "hp", pk, false, true)
            val guard = PenjagaAktivasi(s, false)
            assertEquals(Aktivasi.StatusMasa.BelumAktif, guard.statusSekarang())
            assertFalse(guard.bolehPenjualan())
            assertNotNull(s.terapkanKode(buat("STANDARD"), now).isi)
            val lewat = PenjagaAktivasi(s, false, cv.offcash.pos.util.Jam { now + 40 * Aktivasi.MS_PER_HARI })
            assertTrue(lewat.status.first() is Aktivasi.StatusMasa.Habis)
            assertFalse(lewat.bolehPenjualan())
            db.edit { it.remove(longPreferencesKey("aktivasi_berlaku_sampai")) }
            assertEquals(Aktivasi.StatusMasa.BelumAktif, guard.status.first())
            assertFalse(guard.bolehPenjualan())
            db.edit { it.clear() }
            assertNotNull(s.terapkanKode(buat("V2", akhir = Aktivasi.HARI_SELAMANYA), now).isi)
            assertEquals(Aktivasi.StatusMasa.Selamanya, guard.status.first())
            assertTrue(guard.bolehPenjualan())
            val beda = PenjagaAktivasi(SettingsStore(db, "lain", pk, false, true), false)
            assertEquals(Aktivasi.StatusMasa.BelumAktif, beda.status.first())
            assertFalse(beda.bolehPenjualan())
        } finally { scope.coroutineContext.job.cancelAndJoin() }
    }

    @Test fun perangkatPaketDanRestart() = runBlocking {
        val lokasi = temp.root.resolve("uji.preferences_pb")
        var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        fun buka() = PreferenceDataStoreFactory.create(scope = scope) { lokasi }
        var db = buka()
        try {
            val standar = buat("STANDARD", hari - 1)
            val uji = SettingsStore(db,"hp",pk,false,true)
            assertEquals("hp", uji.idPerangkatAktivasi)
            assertEquals("", SettingsStore(db).idPerangkatAktivasi)
            assertFalse(uji.premium())
            assertNull(SettingsStore(db,"hp",pk,false,false).terapkanKode(standar,now).isi)
            assertNotNull(uji.terapkanKode(standar,now).isi)
            assertFalse(uji.premium())
            uji.setPilihanTema(PilihanTema(PaletTema.CUSTOM))
            assertEquals(PaletTema.ASLI,uji.pilihanTema.first().palet)
            val temaDipilih = PilihanTema(PaletTema.COFFEE, bingkai = Bingkai.SALJU)
            uji.setPilihanTema(temaDipilih)
            assertEquals(temaDipilih, uji.pilihanTema.first())
            uji.setOutletAktif("A",ModeUsaha.RETAIL)
            uji.setOutletAktif("B",ModeUsaha.RETAIL)
            assertEquals("A",uji.outletAktifId.first())
            assertFalse(SettingsStore(db,"lain",pk,false,true).migrasiAktif())
            assertNull(uji.terapkanKode(buat("V2"),now).isi)
            assertNull(uji.terapkanKode(buat("PREMIUM",hari-1),now).isi)
            assertNotNull(uji.terapkanKode(buat("PREMIUM"),now).isi)
            assertTrue(uji.premium())
            assertNull(uji.terapkanKode(standar,now).isi)
            scope.coroutineContext.job.cancelAndJoin()
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            db = buka()
            val ulang = SettingsStore(db,"hp",pk,false,true)
            assertTrue(ulang.migrasiAktif())
            assertTrue(ulang.premium())
            assertEquals(temaDipilih, ulang.pilihanTema.first())
            val d = ulang.dataMasaAktivasi.first()
            val nanti = now + 40 * Aktivasi.MS_PER_HARI
            assertFalse(ulang.diizinkan(d,Fitur.SYNC,nanti))
            assertTrue(ulang.diizinkan(d,Fitur.REKONSILIASI,nanti))
            assertTrue(ulang.diizinkan(d,Fitur.BACKUP_LOKAL,nanti))
            db.edit { it.remove(stringPreferencesKey("aktivasi_kode")) }
            assertFalse(ulang.premium())
            assertFalse(ulang.migrasiAktif())
        } finally { scope.coroutineContext.job.cancelAndJoin() }
    }

    @Test fun migrasiTanpaMenggantiHak() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val db = PreferenceDataStoreFactory.create(scope = scope) { temp.root.resolve("lama.preferences_pb") }
        try {
            val s = SettingsStore(db,"hp",pk,false,true)
            db.edit {
                it[booleanPreferencesKey("aktivasi_selesai")] = true
                it[stringPreferencesKey("aktivasi_device_id")] = "hp"
            }
            assertTrue(s.migrasiAktif())
            assertTrue(s.premium())
            assertEquals(1,s.dataMasaAktivasi.first().versi)
            db.edit {
                it.remove(intPreferencesKey("versi_aktivasi"))
                it[stringPreferencesKey("aktivasi_kode")] = buat("V2")
                it[longPreferencesKey("aktivasi_terbit")] = hari
                it[longPreferencesKey("aktivasi_berlaku_sampai")] = hari + 30
            }
            assertTrue(s.migrasiAktif())
            assertEquals(2,s.dataMasaAktivasi.first().versi)
            assertEquals(Aktivasi.Paket.WARISAN_V2,s.paket.first())
            assertTrue(s.premium())
        } finally { scope.coroutineContext.job.cancelAndJoin() }
    }

    @Test fun metadataUlangAmanDanTidakMenghidupkanSync() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val db = PreferenceDataStoreFactory.create(scope = scope) { temp.root.resolve("meta.preferences_pb") }
            val s = SettingsStore(db, "hp", pk, false, true)
            assertEquals(15, s.timeoutSesiMenit.first())
            s.setTimeoutSesiMenit(0)
            s.setSyncAktif(true)
            repeat(2) { s.terapkanMetadata("12345|RETAIL|toko") }
            assertFalse(s.syncAktif.first())
            assertEquals("toko", s.outletAktifId.first())
            assertEquals(12345L, s.backupTerakhir.first())
            assertTrue(s.onboardingSelesai.first())
            assertEquals(0, s.timeoutSesiMenit.first())
            assertTrue(runCatching { s.terapkanMetadata("0|tidak_valid|lain") }.isFailure)
            assertEquals("toko", s.outletAktifId.first())
        } finally { scope.cancel() }
    }

    @Test fun driveTanpaKonfigurasiTertutup() {
        if (cv.offcash.pos.BuildConfig.DRIVE_CLIENT.isEmpty() || cv.offcash.pos.BuildConfig.IS_DEMO)
            assertFalse(cv.offcash.pos.backup.DriveBackup.aktif)
    }

    @Test fun batasProBisnisDanPerpanjanganOffline() = runBlocking {
        for (tier in listOf("STANDARD", "PREMIUM")) {
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            try {
                val db = PreferenceDataStoreFactory.create(scope = scope) { temp.root.resolve("$tier.preferences_pb") }
                val s = SettingsStore(db, "hp", pk, false, true)
                val pertama = buat(tier, hari-2, hari+1)
                assertNotNull(s.terapkanKode(pertama, now).isi)
                val d = s.dataMasaAktivasi.first()
                for (fitur in Fitur.entries) {
                    val khusus = fitur in setOf(Fitur.HPP_RESEP, Fitur.LAPORAN_LANJUT, Fitur.MEJA,
                        Fitur.MULTI_OUTLET, Fitur.SYNC, Fitur.TEMA_CUSTOM)
                    val arsip = fitur in setOf(Fitur.RIWAYAT, Fitur.STRUK, Fitur.REKONSILIASI,
                        Fitur.BACKUP_LOKAL, Fitur.EKSPOR)
                    assertEquals(fitur.name, !khusus || tier == "PREMIUM", s.diizinkan(d, fitur, now))
                    assertEquals(fitur.name, arsip, s.diizinkan(d, fitur, now + 10 * Aktivasi.MS_PER_HARI))
                }
                val ubah = (if (tier == "STANDARD") "V3P" else "V3S") + pertama.drop(3)
                assertNull(s.terapkanKode(ubah, now).isi)
                assertEquals(d, s.dataMasaAktivasi.first())
                assertNotNull(s.terapkanKode(buat(tier, hari, hari+30), now).isi)
                assertNull(s.terapkanKode(pertama, now).isi)
                assertEquals(hari+30, s.dataMasaAktivasi.first().berlakuSampaiHari)
                assertEquals(tier == "PREMIUM", s.premium())
            } finally { scope.coroutineContext.job.cancelAndJoin() }
        }
    }
}
