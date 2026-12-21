package com.macat.app.feature.templates

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.collage.CollageFormat
import com.macat.app.collage.TemplateDef
import com.macat.app.collage.indonesianMonth
import com.macat.app.collage.slotCount
import com.macat.app.collage.titleFor
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.data.db.CollageEntity
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MacatBadge
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Small live render of a template (story format). */
@Composable
fun TemplatePreview(template: TemplateDef, thumbs: List<String?>, modifier: Modifier = Modifier) {
    val renderer = LocalContext.current.container.renderer
    var bmp by remember(template.id, thumbs) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(template.id, thumbs) {
        bmp = withContext(Dispatchers.Default) {
            renderer.render(template, CollageFormat.STORY, template.titleFor(), List(template.slotCount) { thumbs.getOrNull(it) }, 270, drawEmptySlots = true)
        }
    }
    Box(modifier.aspectRatio(9f / 16f).shadow(4.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(MacatPalette.Cream200)) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) }
    }
}
