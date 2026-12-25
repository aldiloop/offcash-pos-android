package cv.offcash.pos.ui.screens.inventori

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import cv.offcash.pos.R
import cv.offcash.pos.ui.screens.scan.BarcodeScanner
import cv.offcash.pos.ui.screens.scan.adaKamera

/** Capture a barcode solely into the inventory form, without touching the cart. */
@Composable
internal fun TangkapBarcodeProdukDialog(onKode: (String) -> Unit, onTutup: () -> Unit) {
    val context = LocalContext.current
    var izin by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var galat by remember { mutableStateOf(false) }
    var diterima by remember { mutableStateOf(false) }
    val tersedia = remember(context) { adaKamera(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        izin = it
        galat = !it
    }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(stringResource(R.string.scan_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (izin && tersedia && !galat) {
                    Text(stringResource(R.string.scan_bidik_fokus))
                    BarcodeScanner(
                        onKode = { if (!diterima) { diterima = true; onKode(it) } },
                        modifier = Modifier.fillMaxWidth().height(280.dp),
                        onGalat = { galat = true },
                    )
                } else {
                    Text(stringResource(if (galat || !tersedia) R.string.scan_camera_error else R.string.scan_izin_diperlukan))
                    if (!izin && tersedia) {
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                            Text(stringResource(R.string.scan_izinkan_kamera))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onTutup) { Text(stringResource(R.string.tutup)) } },
    )
}
