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
    private fun buat(tier: String, t: Long = hari): String {
        val prefix = when (tier) { "STANDARD" -> "V3S"; "PREMIUM" -> "V3P"; else -> "" }
        val akhir = hari + 30
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(pair.private)
            update(if (prefix.isEmpty()) Aktivasi.pesan("hp", t, akhir)
                else "offcash-aktivasi-v3:$tier:hp:$t:$akhir".toByteArray())
            sign()
        }
        return prefix + Aktivasi.susunKode(t, akhir, checkNotNull(Aktivasi.derKeMentah(der)))
    }

    @Test fun perangkatPaketDanRestart() = runBlocking {
        val lokasi = temp.root.resolve("uji.preferences_pb")
        var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        fun buka() = PreferenceDataStoreFactory.create(scope = scope) { lokasi }
        var db = buka()
        try {
            val standar = buat("STANDARD", hari - 1)
            val uji = SettingsStore(db,"hp",pk,false,true)
            assertFalse(uji.premium())
            assertNull(SettingsStore(db,"hp",pk,false,false).terapkanKode(standar,now).isi)
            assertNotNull(uji.terapkanKode(standar,now).isi)
            assertFalse(uji.premium())
            uji.setPilihanTema(PilihanTema(PaletTema.CUSTOM))
            assertEquals(PaletTema.ASLI,uji.pilihanTema.first().palet)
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
}
