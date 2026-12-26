package cv.offcash.pos.ui.screens.laporan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import cv.offcash.pos.R
import cv.offcash.pos.data.dao.OmzetHarian
import cv.offcash.pos.data.dao.OmzetPerJam
import cv.offcash.pos.util.RupiahFormatter

/**
 * Grafik batang omzet per hari (T16.4, R24-AC2) — Compose Canvas murni, tanpa library.
 * Menampilkan maksimal 14 hari terakhir; bila data kosong, tampil pesan kosong.
 */
@Composable
fun GrafikBatangOmzet(
    data: List<OmzetHarian>,
    modifier: Modifier = Modifier,
) {
    val pengukur = rememberTextMeasurer()
    val warnaBatang = MaterialTheme.colorScheme.primary
    val warnaSekunder = MaterialTheme.colorScheme.surfaceVariant
    val warnaNegatif = MaterialTheme.colorScheme.error
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    // Gaya label dihitung di scope composable: MaterialTheme tidak bisa dipakai di dalam Canvas (DrawScope).
    val gayaLabel = MaterialTheme.typography.labelSmall.copy(color = warnaTeks)
    val tampil = data.takeLast(14)
    if (tampil.isEmpty()) {
        Text(
            text = stringResource(R.string.laporan_grafik_kosong),
            style = MaterialTheme.typography.bodyMedium,
            color = warnaTeks,
            modifier = modifier.padding(8.dp),
        )
        return
    }
    val maks = tampil.maxOf { kotlin.math.abs(it.omzet.toDouble()) }.coerceAtLeast(1.0)
    val total = tampil.sumOf { it.omzet }
    // Deskripsi aksesibilitas (T16.6, R24-AC3): ringkasan angka untuk pembaca layar.
    val deskripsi = "Grafik omzet ${tampil.size} hari, total ${RupiahFormatter.format(total)}, " +
        "tertinggi ${RupiahFormatter.ringkas(maks.toLong())}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi },
    ) {
        Text(
            text = stringResource(R.string.laporan_grafik_tertinggi, RupiahFormatter.ringkas(maks.toLong())),
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp),
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 8.dp),
        ) {
            val lebarBatang = (size.width / tampil.size * 0.65f).coerceAtMost(32.dp.toPx())
            val jarak = size.width / tampil.size
            val tinggiGrafik = size.height - 28.dp.toPx()
            tampil.forEachIndexed { i, h ->
                val adaNegatif = tampil.any { it.omzet < 0 }
                val dasar = if (adaNegatif) tinggiGrafik / 2 else tinggiGrafik
                val tinggi = (kotlin.math.abs(h.omzet.toDouble()) / maks * dasar).toFloat()
                val x = i * jarak + (jarak - lebarBatang) / 2f
                drawRoundRect(
                    color = if (h.omzet == 0L) warnaTeks.copy(alpha = .25f) else if (h.omzet < 0L) warnaNegatif else if (i == tampil.lastIndex) warnaBatang else warnaSekunder,
                    topLeft = Offset(x, if (h.omzet < 0) dasar else dasar - tinggi),
                    size = Size(lebarBatang, tinggi.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                val label = if (tampil.size <= 7) runCatching { java.time.LocalDate.parse(h.tanggal).format(java.time.format.DateTimeFormatter.ofPattern("EEE", java.util.Locale("id", "ID"))) }.getOrDefault(h.tanggal.takeLast(5)) else h.tanggal.takeLast(5)
                val hasil = pengukur.measure(
                    text = label,
                    style = gayaLabel,
                )
                drawText(
                    textMeasurer = pengukur,
                    text = label,
                    topLeft = Offset(i * jarak + (jarak - hasil.size.width) / 2f, size.height - 20.dp.toPx()),
                    style = gayaLabel,
                )
            }
        }
        Text(
            text = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total)),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}

/**
 * Grafik batang omzet per jam hari ini (T16.6, R24-AC2): dipakai saat periode HARI_INI.
 * Label jam "07" dst.; kosong bila belum ada transaksi hari ini.
 */
@Composable
fun GrafikBatangPerJam(
    data: List<OmzetPerJam>,
    modifier: Modifier = Modifier,
) {
    val warnaBatang = MaterialTheme.colorScheme.primary
    val warnaSekunder = MaterialTheme.colorScheme.surfaceVariant
    val warnaNegatif = MaterialTheme.colorScheme.error
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    val tampil = data.filter { it.omzet != 0L }.sortedBy { it.jam }
    if (tampil.isEmpty()) {
        Text(
            text = stringResource(R.string.laporan_grafik_kosong),
            style = MaterialTheme.typography.bodyMedium,
            color = warnaTeks,
            modifier = modifier.padding(8.dp),
        )
        return
    }
    val maks = tampil.maxOf { kotlin.math.abs(it.omzet.toDouble()) }.coerceAtLeast(1.0)
    val total = tampil.sumOf { it.omzet }
    val deskripsi = "Grafik omzet per jam hari ini, total ${RupiahFormatter.format(total)}, " +
        "tertinggi ${RupiahFormatter.ringkas(maks.toLong())}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi },
    ) {
        Text(
            text = stringResource(R.string.laporan_grafik_tertinggi, RupiahFormatter.ringkas(maks.toLong())),
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp),
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 8.dp),
        ) {
            val lebarBatang = (size.width / tampil.size * 0.65f).coerceAtMost(32.dp.toPx())
            val jarak = size.width / tampil.size
            val tinggiGrafik = size.height - 28.dp.toPx()
            tampil.forEachIndexed { i, h ->
                val adaNegatif = tampil.any { it.omzet < 0 }
                val dasar = if (adaNegatif) tinggiGrafik / 2 else tinggiGrafik
                val tinggi = (kotlin.math.abs(h.omzet.toDouble()) / maks * dasar).toFloat()
                val x = i * jarak + (jarak - lebarBatang) / 2f
                drawRoundRect(
                    color = if (h.omzet == 0L) warnaTeks.copy(alpha = .25f) else if (h.omzet < 0L) warnaNegatif else if (i == tampil.lastIndex) warnaBatang else warnaSekunder,
                    topLeft = Offset(x, if (h.omzet < 0) dasar else dasar - tinggi),
                    size = Size(lebarBatang, tinggi.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Text(
            text = tampil.filterIndexed { index, _ -> index % (if (tampil.size > 12) 3 else if (tampil.size > 6) 2 else 1) == 0 }.joinToString("  ") { "%02d".format(it.jam) },
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
        Text(
            text = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total)),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}
