package cv.offcash.pos.ui.navigation

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import cv.offcash.pos.data.Peran

internal fun tabUtamaUntuk(peran: Peran?): List<Rute> =
    listOf(Rute.KASIR, Rute.PRODUK, Rute.HITUNG_HPP, Rute.KELOLA, Rute.AKUN).filter { it.boleh(peran) }

internal fun tujuanGeserTab(aktif: Rute?, tab: List<Rute>, selisih: Float, batas: Float): Rute? {
    val indeks = tab.indexOf(aktif)
    if (indeks < 0 || kotlin.math.abs(selisih) < batas) return null
    return tab.getOrNull(indeks + if (selisih < 0) 1 else -1)
}

/** Hanya tab utama, bukan checkout/dialog. Anak yang menangani scroll horizontal tetap didahulukan. */
internal fun Modifier.geserTab(aktif: Rute?, tab: List<Rute>, onTab: (Rute) -> Unit): Modifier {
    if (aktif == null || aktif !in tab || tab.size < 2) return this
    return pointerInput(aktif, tab) {
        val batas = 56.dp.toPx()
        var jarak = 0f
        detectHorizontalDragGestures(
            onDragStart = { jarak = 0f },
            onDragCancel = { jarak = 0f },
            onDragEnd = { tujuanGeserTab(aktif, tab, jarak, batas)?.let(onTab) },
            onHorizontalDrag = { _, delta -> jarak += delta },
        )
    }
}
