package cv.offcash.pos.ui.screens.auth

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import cv.offcash.pos.OffCashPosApp
import cv.offcash.pos.R
import cv.offcash.pos.data.repository.AuthRepository.HasilMasuk
import cv.offcash.pos.ui.viewmodel.BufferPin
import cv.offcash.pos.ui.viewmodel.pesanPinSalah
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Persetujuan sekali pakai. Tidak disimpan dalam Bundle, ViewModel atau antrean navigasi. */
@Composable
fun PinUlang(tujuan: String, batal: () -> Unit, disetujui: () -> Unit) {
    val app = (LocalContext.current.applicationContext as OffCashPosApp).container
    val manager = app.sessionManager
    val awal = remember { manager.sesi.value }
    val scope = rememberCoroutineScope()
    val pin = remember { BufferPin() }
    var n by remember { mutableIntStateOf(0) }
    var pesan by remember { mutableStateOf<Pesan?>(null) }
    var sibuk by remember { mutableStateOf(false) }
    var ditutup by remember { mutableStateOf(false) }
    val lanjut by rememberUpdatedState(disetujui)
    DisposableEffect(Unit) { onDispose { pin.bersihkan() } }
    fun periksa() {
        if (awal == null || sibuk || ditutup || n < 4) return
        sibuk = true
        scope.launch {
            val angka = pin.ambilDanBersihkan()
            n = 0
            val hasil = try {
                app.repositori.auth.masuk(awal.userId, angka)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
            finally { angka.fill(0.toChar()); sibuk = false }
            if (ditutup) return@launch
            when (hasil) {
                is HasilMasuk.Berhasil -> {
                    ditutup = true
                    if (manager.masihAktif(awal, hasil.user)) lanjut() else batal()
                }
                is HasilMasuk.Salah -> pesan = pesanPinSalah(hasil.sisaPercobaan)
                is HasilMasuk.Terkunci -> pesan = pesanTerkunci(hasil.sisaMs)
                else -> pesan = Pesan(R.string.galat_umum)
            }
        }
    }
    DialogPin(tujuan, awal?.nama, n, pesan, sibuk,
        onAngka = { if (!sibuk && pin.tambah(it)) { pesan = null; n = pin.panjang; if (n == 6) periksa() } },
        onHapus = { pin.hapus(); n = pin.panjang }, onOk = ::periksa,
        onBatal = { ditutup = true; batal() }, minimum = 4)
}
