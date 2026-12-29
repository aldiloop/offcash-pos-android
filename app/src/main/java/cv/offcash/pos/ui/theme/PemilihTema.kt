package cv.offcash.pos.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cv.offcash.pos.R
import cv.offcash.pos.data.PaletTema
import cv.offcash.pos.data.Bingkai
import cv.offcash.pos.data.paletC2
import cv.offcash.pos.data.PilihanTema

@Composable
fun TombolTema(modifier: Modifier = Modifier, ikonSaja: Boolean = false, tint: Color = LocalContentColor.current) {
    val simpan = LocalSimpanTema.current ?: return
    val aktif = LocalPilihanTema.current
    var buka by rememberSaveable { mutableStateOf(false) }
    if (ikonSaja) {
        IconButton(onClick = { buka = true }, modifier = modifier) {
            Icon(Icons.Filled.Palette, stringResource(R.string.tema_judul), tint = tint)
        }
    } else {
        OutlinedButton(onClick = { buka = true }, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Filled.Palette, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.tema_judul))
            Spacer(Modifier.weight(1f))
            Text(aktif.palet.label)
        }
    }
    if (buka) DialogTema(aktif, onTutup = { buka = false }, onSimpan = { simpan(it); buka = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogTema(aktif: PilihanTema, onTutup: () -> Unit, onSimpan: (PilihanTema) -> Unit) {
    var palet by rememberSaveable { mutableStateOf(aktif.palet.name) }
    var primer by rememberSaveable { mutableStateOf("%06X".format(aktif.customUtama)) }
    var sekunder by rememberSaveable { mutableStateOf("%06X".format(aktif.customPendukung)) }
    var bingkai by rememberSaveable { mutableStateOf(aktif.bingkai) }
    val pilihan = PilihanTema(
        PaletTema.entries.firstOrNull { it.name == palet } ?: PaletTema.ASLI,
        PilihanTema.parseHex(primer) ?: aktif.customUtama,
        PilihanTema.parseHex(sekunder) ?: aktif.customPendukung,
        bingkai,
    )
    val premium = LocalPremium.current
    val valid = pilihan.palet != PaletTema.CUSTOM ||
        (premium && PilihanTema.parseHex(primer) != null && PilihanTema.parseHex(sekunder) != null)
    ModalBottomSheet(onDismissRequest = onTutup) {
        OffCashPosTheme(pilihan = pilihan) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.tema_judul), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.tema_petunjuk), style = MaterialTheme.typography.bodyMedium)
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.tema_preview), color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Rp25.000", "Rp5.000").forEach { harga ->
                                        Surface(Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                                            color = LocalWarnaPos.current.kartu) {
                                            Box {
                                                BingkaiC2(AreaBingkai.FOTO)
                                                Column(Modifier.padding(10.dp)) {
                                                    Text(stringResource(R.string.tema_produk_contoh), color = MaterialTheme.colorScheme.onSurface)
                                                    Text(harga, color = MaterialTheme.colorScheme.primary,
                                                        style = MaterialTheme.typography.titleMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        (if (premium) paletC2 + PaletTema.CUSTOM else paletC2).chunked(2).forEach { baris ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                baris.forEach { p ->
                                    val terpilih = pilihan.palet == p
                                    val warna = if (p == PaletTema.CUSTOM) pilihan else PilihanTema(p)
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                        .background(LocalWarnaPos.current.kartu)
                                        .border(if (terpilih) 2.dp else 1.dp,
                                            if (terpilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(12.dp))
                                        .clickable { palet = p.name }.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(warna.utama, warna.pendukung).distinct().forEach {
                                                Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF000000L or it.toLong())))
                                            }
                                            if (terpilih) Icon(Icons.Filled.Check, stringResource(R.string.tema_terpilih),
                                                modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(p.label, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        Text(stringResource(R.string.c2_bingkai), style = MaterialTheme.typography.titleMedium)
                        Bingkai.entries.chunked(2).forEach { pasangan ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pasangan.forEach { opsi ->
                                    FilterChip(selected = opsi == bingkai, onClick = { bingkai = opsi },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        label = { Text(stringResource(when (opsi) {
                                            Bingkai.TANPA -> R.string.c2_tanpa
                                            Bingkai.NATAL -> R.string.c2_natal
                                            Bingkai.SALJU -> R.string.c2_salju
                                            Bingkai.API -> R.string.c2_api
                                        })) })
                                }
                            }
                        }
                        if (pilihan.palet == PaletTema.CUSTOM) {
                            OutlinedTextField(primer, { primer = it.take(7) }, singleLine = true,
                                label = { Text(stringResource(R.string.tema_warna_utama)) },
                                isError = PilihanTema.parseHex(primer) == null, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(sekunder, { sekunder = it.take(7) }, singleLine = true,
                                label = { Text(stringResource(R.string.tema_warna_pendukung)) },
                                isError = PilihanTema.parseHex(sekunder) == null, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTutup) { Text(stringResource(R.string.batal)) }
                        Button(onClick = { onSimpan(pilihan) }, enabled = valid, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tema_terapkan))
                        }
                    }
                }
            }
        }
    }
}
