package cv.offcash.pos.ui.screens.backup

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import cv.offcash.pos.BuildConfig
import cv.offcash.pos.OffCashPosApp
import cv.offcash.pos.backup.DriveBackup
import cv.offcash.pos.backup.PosbakFormat
import cv.offcash.pos.data.Peran
import cv.offcash.pos.ui.screens.auth.PinUlang
import cv.offcash.pos.ui.screens.auth.cariActivity
import cv.offcash.pos.util.TanggalFormatter
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock

@Composable
internal fun DrivePanel(pulihkan: ((Uri, String) -> Unit)? = null) {
    val d = DriveBackup
    if (!d.aktif || !cv.offcash.pos.ui.theme.LocalPremium.current) return
    val context = LocalContext.current
    val activity = context.cariActivity() ?: return
    val c = (context.applicationContext as? OffCashPosApp)?.container ?: return
    val sesi by c.sessionManager.sesi.collectAsState()
    if (sesi?.peran != Peran.OWNER || c.sessionManager.userIdTerautentikasi() == null) return
    val s = c.secureStore
    val scope = rememberCoroutineScope()
    var sibuk by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf<String?>(null) }
    var gagal by remember { mutableStateOf("") }
    var sandiDialog by remember { mutableStateOf(false) }
    var cekPin by remember { mutableStateOf(false) }
    var akun by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(sesi) {
        while (isActive) {
            withContext(Dispatchers.IO) {
                runCatching {
                    akun = s.ambilString(d.AKUN)
                    val t = s.ambilString(d.TERAKHIR)?.toLongOrNull()
                    status = listOfNotNull(s.ambilString(d.STATUS), t?.let { "Berhasil terakhir · " + TanggalFormatter.tanggalJam(it) }).joinToString("\n")
                }
            }
            delay(3000)
        }
    }
    fun jalankan(aksi: suspend () -> Unit) {
        val asal = sesi
        if (sibuk) return
        sibuk = true
        gagal = ""
        scope.launch {
            try {
                check(c.sessionManager.sesi.value === asal)
                d.pemilik(c)
                aksi()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { gagal = "Drive belum tersedia. Periksa izin, akun, koneksi dan cadangan. Diperlukan satu Owner aktif." }
            finally { sibuk = false }
        }
    }
    suspend fun siap(alamat: String, token: String) {
        val asal = sesi
        val id = d.pemilik(c)
        if (pulihkan == null) {
            sandiDialog = true
        } else {
            val uri = withContext(Dispatchers.IO) {
                val f = c.backupExporter.fileBagikanBaru("Drive-offcash.posbak")
                try {
                    d.unduhTerbaru(token, f)
                    FileProvider.getUriForFile(context, context.packageName + ".berkas", f)
                } catch (e: Exception) { f.delete(); throw e }
            }
            check(d.pemilik(c) == id && email == alamat && c.sessionManager.sesi.value === asal)
            pulihkan(uri, alamat)
        }
    }
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK && email != null) jalankan {
            val alamat = checkNotNull(email)
            val result = d.izin(activity, alamat)
            check(!result.hasResolution() && d.SCOPE in result.grantedScopes)
            siap(alamat, checkNotNull(result.accessToken))
        } else gagal = "Izin Drive belum diberikan."
    }
    if (cekPin) PinUlang("Konfirmasi Google Drive", { cekPin = false }) {
        cekPin = false
        jalankan {
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.DRIVE_CLIENT).build()
            val credential = CredentialManager.create(activity).getCredential(
                context = activity, request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            ).credential
            check(credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
            val alamat = GoogleIdTokenCredential.createFrom(credential.data).id
            check(alamat.isNotBlank() && (akun == null || akun == alamat))
            email = alamat
            val result = d.izin(activity, alamat)
            if (result.hasResolution()) {
                izin.launch(IntentSenderRequest.Builder(checkNotNull(result.pendingIntent)).build())
            } else {
                check(d.SCOPE in result.grantedScopes)
                siap(alamat, checkNotNull(result.accessToken))
            }
        }
    }
    if (sandiDialog) {
        var pw by remember { mutableStateOf("") }
        var ulang by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { sandiDialog = false }, title = { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_aktifkan_judul)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_sandi_info, email.orEmpty()))
                    OutlinedTextField(pw, { pw = it }, label = { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_sandi)) },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(ulang, { ulang = it }, label = { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_ulangi)) },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            dismissButton = { TextButton(onClick = { sandiDialog = false }) { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.aksi_batal_vc)) } },
            confirmButton = {
                Button(enabled = PosbakFormat.validasiPassword(pw.toCharArray(), ulang.toCharArray()) == null,
                    onClick = {
                        val password = pw
                        val alamat = checkNotNull(email)
                        sandiDialog = false
                        jalankan {
                            d.mutex.withLock {
                                val id = d.pemilik(c)
                                check(s.ambilString(d.AKUN)?.let { it == alamat } != false)
                                s.hapus(d.PEMILIK)
                                s.simpanString(d.AKUN, alamat)
                                s.simpanString(d.SANDI, password)
                                s.simpanString(d.PEMILIK, id)
                                s.simpanString(d.STATUS, "Menunggu koneksi dan proses backup.")
                                d.jadwalkan(c)
                            }
                        }
                    }) { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_aktifkan)) }
            })
    }
    Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_judul), style = MaterialTheme.typography.titleMedium)
    akun?.let { Text(it) }
    if (pulihkan != null) Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_info))
    if (status.isNotBlank()) Text(status)
    if (gagal.isNotBlank()) Text(gagal, color = MaterialTheme.colorScheme.error)
    if (sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
    OutlinedButton(onClick = { cekPin = true }, enabled = !sibuk) {
        Text(if (pulihkan != null) "Ambil cadangan terbaru" else if (akun == null) "Hubungkan Google" else "Hubungkan ulang")
    }
    if (pulihkan == null && akun != null) {
        OutlinedButton(enabled = !sibuk, onClick = { jalankan {
            s.simpanString(d.STATUS, "Menunggu koneksi dan proses backup.")
            d.jadwalkan(c)
        } }) { Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_sekarang)) }
        TextButton(enabled = !sibuk, onClick = { jalankan { d.mutex.withLock { d.lepas(c); akun = null; status = "" } } }) {
            Text(androidx.compose.ui.res.stringResource(cv.offcash.pos.R.string.drive_lepas))
        }
    }
}
