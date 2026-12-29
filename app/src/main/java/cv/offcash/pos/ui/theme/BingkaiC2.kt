package cv.offcash.pos.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import cv.offcash.pos.R
import cv.offcash.pos.data.Bingkai

internal enum class AreaBingkai { FOTO, FITUR, KEPALA }

@Composable
internal fun BoxScope.BingkaiC2(area: AreaBingkai) {
    val gambar = when (LocalPilihanTema.current.bingkai) {
        Bingkai.TANPA -> return
        Bingkai.API -> when (area) {
            AreaBingkai.FOTO -> R.drawable.c2_api_foto
            AreaBingkai.FITUR -> R.drawable.c2_api_fitur
            AreaBingkai.KEPALA -> R.drawable.c2_api_kepala
        }
        Bingkai.SALJU -> when (area) {
            AreaBingkai.FOTO -> R.drawable.c2_salju_foto
            AreaBingkai.FITUR -> R.drawable.c2_salju_fitur
            AreaBingkai.KEPALA -> R.drawable.c2_salju_kepala
        }
        Bingkai.NATAL -> when (area) {
            AreaBingkai.FOTO -> R.drawable.c2_natal_foto
            AreaBingkai.FITUR -> R.drawable.c2_natal_fitur
            AreaBingkai.KEPALA -> R.drawable.c2_natal_kepala
        }
    }
    Image(painterResource(gambar), null, Modifier.matchParentSize().testTag("bingkai-${area.name.lowercase()}"), contentScale = ContentScale.FillBounds)
}
