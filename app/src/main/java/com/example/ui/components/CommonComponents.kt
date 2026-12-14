package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ai.ImageCropMath
import com.example.ai.ScientificDiagramRenderer
import com.example.localization.LocalAppStrings
import com.example.model.DeckLanguage
import com.example.model.ImageSourceType
import com.example.model.PdfSectionItem
import com.example.model.PdfSectionLayout
import com.example.model.PresentationStyle
import com.example.ui.state.TaskUiState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ScientificSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TaskStatusBanner(
    taskState: TaskUiState,
    suppressRunningBanner: Boolean = false,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    // Automatically dismiss non-error success popups so they never linger or overlap content
    LaunchedEffect(taskState) {
        if (taskState is TaskUiState.Success) {
            delay(3_600L)
            onDismiss()
        }
    }

    val isVisible = when (taskState) {
        is TaskUiState.Idle -> false
        is TaskUiState.Running -> !suppressRunningBanner
        is TaskUiState.Success, is TaskUiState.Error -> true
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.animateContentSize()
    ) {
        when (taskState) {
            is TaskUiState.Running -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = taskState.message,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = onCancel,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_task_button")
                            ) {
                                Icon(Icons.Rounded.Cancel, contentDescription = strings.cancelOperation, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.cancelOperation)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        if (taskState.progress != null) {
                            LinearProgressIndicator(
                                progress = { taskState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().clip(CircleShape)
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
                        }
                    }
                }
            }
            is TaskUiState.Success -> {
                Surface(
                    color = ScientificSuccess.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ScientificSuccess.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ScientificSuccess)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = taskState.message,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                        }
                    }
                }
            }
            is TaskUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = taskState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = strings.closeLabel,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
            TaskUiState.Idle -> Unit
        }
    }
}

@Composable
fun PdfSectionCanvasPreview(
    section: PdfSectionItem,
    sectionNumber: Int,
    totalSections: Int,
    presentationStyle: PresentationStyle,
    deckLanguage: DeckLanguage,
    includePageNumbers: Boolean,
    modifier: Modifier = Modifier
) {
    val isCover = section.layoutType == PdfSectionLayout.TITLE_COVER
    val bg = parseHexColor(if (isCover) presentationStyle.primaryHex else presentationStyle.bgHex)
    val titleColor = parseHexColor(if (isCover) "#FFFFFF" else (section.customAccentHex ?: presentationStyle.primaryHex))
    val textColor = parseHexColor(if (isCover) "#F6F2E9" else presentationStyle.textHex)
    val accentColor = parseHexColor(presentationStyle.accentHex)
    val docDir = if (deckLanguage == DeckLanguage.ENGLISH) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(LocalLayoutDirection provides docDir) {
        Surface(
            color = bg,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
            shadowElevation = 6.dp,
            modifier = modifier.fillMaxWidth().aspectRatio(595f / 720f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top A4 editorial band
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(accentColor))

                Column(
                    modifier = Modifier.fillMaxSize().padding(15.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isCover) {
                        Spacer(modifier = Modifier.weight(0.25f))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = accentColor.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "HIRADIA • ACADEMIC PDF",
                                    color = accentColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = section.title.ifBlank { "Untitled Section" },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                lineHeight = 25.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (section.subtitle.isNotBlank()) {
                                Text(
                                    text = section.subtitle,
                                    color = accentColor,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (section.bodyParagraph.isNotBlank()) {
                                Text(
                                    text = section.bodyParagraph,
                                    color = textColor.copy(alpha = 0.9f),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(modifier = Modifier.width(68.dp).height(2.dp).background(accentColor))
                        }
                        Spacer(modifier = Modifier.weight(0.45f))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HIRADIA ACADEMIC PDF • ${section.layoutType.titleEn}",
                                    color = accentColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = titleColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "#$sectionNumber",
                                        color = titleColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = section.title.ifBlank { "Untitled Section" },
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = (14.6f * section.textScale).sp,
                                lineHeight = (19f * section.textScale).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (section.subtitle.isNotBlank()) {
                                Text(
                                    text = section.subtitle,
                                    color = accentColor,
                                    fontSize = (10.2f * section.textScale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(1.6.dp).background(accentColor.copy(alpha = 0.7f)))
                        }

                        val activeImg = section.imagePath?.takeIf { it.isNotBlank() && File(it).exists() }
                            ?: section.originalImagePath?.takeIf { it.isNotBlank() && File(it).exists() }
                        val activeTemplate = section.visualTemplate
                        val context = LocalContext.current
                        val diagramRenderer = remember(context) { ScientificDiagramRenderer(context) }

                        Column(
                            modifier = Modifier.weight(1f).padding(vertical = 7.dp).clipToBounds(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (section.bodyParagraph.isNotBlank()) {
                                Text(
                                    text = section.bodyParagraph,
                                    color = textColor,
                                    fontSize = (9.8f * section.textScale).sp,
                                    lineHeight = (13.4f * section.textScale).sp,
                                    maxLines = if (activeImg != null || activeTemplate != null) 3 else 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (activeTemplate != null) {
                                val templateBitmap by produceState<ImageBitmap?>(
                                    initialValue = null,
                                    activeTemplate,
                                    section.title,
                                    section.subtitle,
                                    section.customAccentHex,
                                    section.processSteps,
                                    presentationStyle,
                                    deckLanguage
                                ) {
                                    value = withContext(Dispatchers.Default) {
                                        runCatching {
                                            val w = 720
                                            val h = 336
                                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                            val canvas = AndroidCanvas(bmp)
                                            diagramRenderer.drawTemplateToCanvas(
                                                canvas = canvas,
                                                bounds = RectF(0f, 0f, w.toFloat(), h.toFloat()),
                                                spec = activeTemplate,
                                                section = section,
                                                style = presentationStyle,
                                                language = deckLanguage,
                                                darkMode = presentationStyle.bgHex.equals("#121E18", true)
                                            )
                                            bmp.asImageBitmap()
                                        }.getOrNull()
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(142.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                ) {
                                    val rendered = templateBitmap
                                    if (rendered != null) {
                                        Image(
                                            bitmap = rendered,
                                            contentDescription = activeTemplate.title.ifBlank { section.title },
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        color = titleColor.copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                                    ) {
                                        Text(
                                            text = if (deckLanguage == DeckLanguage.ENGLISH) activeTemplate.type.titleEn else activeTemplate.type.titleFa,
                                            color = Color.White,
                                            fontSize = 7.2.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            } else if (activeImg != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(112.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                ) {
                                    AsyncImage(
                                        model = File(activeImg),
                                        contentDescription = section.imageCaption.ifBlank { section.title },
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(4.dp)
                                    )
                                    val badgeTag = when (section.imageSourceType) {
                                        ImageSourceType.WEB_FETCHED -> "WEB"
                                        ImageSourceType.AI_GENERATED -> "AI"
                                        ImageSourceType.SCIENTIFIC_SCHEMATIC -> "SVG"
                                        ImageSourceType.SOURCE_DOC -> "DOC"
                                        ImageSourceType.NONE -> if (section.isAiGeneratedImage) "AI" else "FIG"
                                    }
                                    Surface(
                                        color = if (section.imageSourceType == ImageSourceType.WEB_FETCHED) {
                                            Color(0xFF0F4C5C)
                                        } else titleColor.copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            if (section.imageSourceType == ImageSourceType.WEB_FETCHED) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Public,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(9.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                            }
                                            Text(
                                                text = badgeTag,
                                                color = Color.White,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (section.imageCaption.isNotBlank() || section.imageAttribution.isNotBlank()) {
                                    val capLine = buildString {
                                        if (section.imageCaption.isNotBlank()) append(section.imageCaption)
                                        if (section.imageAttribution.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(section.imageAttribution)
                                        }
                                    }
                                    Text(
                                        text = capLine,
                                        color = accentColor,
                                        fontSize = 7.8.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            section.bullets.take(if (activeImg != null || activeTemplate != null) 3 else 5).forEach { b ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = b,
                                        color = textColor,
                                        fontSize = (9.3f * section.textScale).sp,
                                        lineHeight = (12.5f * section.textScale).sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            section.processSteps.take(3).forEachIndexed { idx, step ->
                                Surface(
                                    color = titleColor.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${idx + 1}. $step",
                                        color = titleColor,
                                        fontSize = (8.8f * section.textScale).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (section.formulas.isNotEmpty()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        section.formulas.take(2).forEach { formula ->
                                            val cleanFormula = formula.trim()
                                            if (cleanFormula.isNotEmpty()) {
                                                Surface(
                                                    color = accentColor.copy(alpha = 0.14f),
                                                    border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.45f)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = cleanFormula,
                                                        color = titleColor,
                                                        fontSize = (8.7f * section.textScale).sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (section.tableHeaders.isNotEmpty()) {
                                Surface(
                                    color = titleColor.copy(alpha = 0.07f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(titleColor.copy(alpha = 0.88f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            section.tableHeaders.take(3).forEach { hdr ->
                                                Text(
                                                    text = hdr,
                                                    color = Color.White,
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        section.tableRows.take(2).forEach { r ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                r.take(3).forEach { cell ->
                                                    Text(
                                                        text = cell,
                                                        color = textColor,
                                                        fontSize = 7.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (section.studyNotes.isNotBlank()) {
                                Surface(
                                    color = accentColor.copy(alpha = 0.13f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = section.studyNotes,
                                        color = titleColor,
                                        fontSize = 8.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append("HIRADIA PDF")
                                if (section.sourcePageRef.isNotBlank()) append(" • ${section.sourcePageRef}")
                                when (section.imageSourceType) {
                                    ImageSourceType.WEB_FETCHED -> append(" • Web Figure")
                                    ImageSourceType.AI_GENERATED -> append(" • AI Visual")
                                    ImageSourceType.SCIENTIFIC_SCHEMATIC -> append(" • Schematic")
                                    ImageSourceType.SOURCE_DOC -> append(" • Source Doc")
                                    ImageSourceType.NONE -> Unit
                                }
                            },
                            color = accentColor,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (includePageNumbers) {
                            Text(
                                text = "$sectionNumber / $totalSections",
                                color = accentColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BeforeAfterImageDialog(
    originalPath: String?,
    improvedPath: String?,
    caption: String,
    isAiGenerated: Boolean,
    onUseOriginal: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var sliderFraction by remember { mutableFloatStateOf(0.5f) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.compareImagesAction,
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                    }
                }

                if (!originalPath.isNullOrBlank() && !improvedPath.isNullOrBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.originalImageLabel, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            AsyncImage(
                                model = File(originalPath),
                                contentDescription = strings.originalImageLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.improvedImageLabel, style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            AsyncImage(
                                model = File(improvedPath),
                                contentDescription = strings.improvedImageLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clipToBounds()
                            .background(Color.White)
                    ) {
                        AsyncImage(
                            model = File(originalPath),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        AsyncImage(
                            model = File(improvedPath),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = sliderFraction,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Slider(
                        value = sliderFraction,
                        onValueChange = { sliderFraction = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val active = improvedPath ?: originalPath
                    if (!active.isNullOrBlank()) {
                        AsyncImage(
                            model = File(active),
                            contentDescription = caption,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                    }
                }

                if (caption.isNotBlank()) {
                    Text(text = caption, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!originalPath.isNullOrBlank() && originalPath != improvedPath) {
                        TextButton(onClick = {
                            onUseOriginal()
                            onDismiss()
                        }) {
                            Text(strings.originalImageLabel)
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(strings.closeLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun ImageCropDialog(
    initialImagePath: String?,
    sourcePagePaths: List<String>,
    onAutoTrim: (targetPath: String) -> Unit,
    onApplyCrop: (targetPath: String, left: Float, top: Float, right: Float, bottom: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val availableSources = remember(initialImagePath, sourcePagePaths) {
        buildList {
            if (!initialImagePath.isNullOrBlank() && File(initialImagePath).exists()) add(initialImagePath)
            sourcePagePaths.filter { File(it).exists() && it != initialImagePath }.forEach { add(it) }
        }
    }
    var selectedPath by remember(initialImagePath) {
        mutableStateOf(availableSources.firstOrNull().orEmpty())
    }
    var leftNorm by remember(selectedPath) { mutableFloatStateOf(0.06f) }
    var topNorm by remember(selectedPath) { mutableFloatStateOf(0.06f) }
    var rightNorm by remember(selectedPath) { mutableFloatStateOf(0.94f) }
    var bottomNorm by remember(selectedPath) { mutableFloatStateOf(0.94f) }

    val aspectRatio by produceState(initialValue = 1.33f, selectedPath) {
        value = withContext(Dispatchers.IO) {
            if (selectedPath.isBlank()) return@withContext 1.33f
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(selectedPath, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                opts.outWidth.toFloat() / opts.outHeight.toFloat()
            } else 1.33f
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Crop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.cropImageAction, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                    }
                }

                if (availableSources.size > 1) {
                    Text(
                        text = strings.cropFromSourcePageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(availableSources) { idx, path ->
                            val isSelected = path == selectedPath
                            val label = if (path == initialImagePath) strings.originalImageLabel else "${strings.sourcePagePrefix} ${idx + if (initialImagePath != null) 0 else 1}"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable { selectedPath = path }
                                    .padding(2.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (selectedPath.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF101814))
                    ) {
                        AsyncImage(
                            model = File(selectedPath),
                            contentDescription = strings.cropImageAction,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxAspect = if (size.height > 0f) size.width / size.height else 1f
                            val drawW: Float
                            val drawH: Float
                            if (aspectRatio > boxAspect) {
                                drawW = size.width
                                drawH = (size.width / aspectRatio).coerceAtLeast(1f)
                            } else {
                                drawH = size.height
                                drawW = (size.height * aspectRatio).coerceAtLeast(1f)
                            }
                            val offX = (size.width - drawW) / 2f
                            val offY = (size.height - drawH) / 2f
                            val norm = ImageCropMath.normalize(leftNorm, topNorm, rightNorm, bottomNorm)
                            val cL = offX + norm.left * drawW
                            val cT = offY + norm.top * drawH
                            val cR = offX + norm.right * drawW
                            val cB = offY + norm.bottom * drawH
                            val scrim = Color.Black.copy(alpha = 0.52f)
                            if (cT > 0f) drawRect(scrim, Offset.Zero, Size(size.width, cT))
                            if (cB < size.height) drawRect(scrim, Offset(0f, cB), Size(size.width, size.height - cB))
                            if (cL > 0f) drawRect(scrim, Offset(0f, cT), Size(cL, cB - cT))
                            if (cR < size.width) drawRect(scrim, Offset(cR, cT), Size(size.width - cR, cB - cT))

                            drawRect(
                                color = AntiqueGold,
                                topLeft = Offset(cL, cT),
                                size = Size((cR - cL).coerceAtLeast(2f), (cB - cT).coerceAtLeast(2f)),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }

                    CropEdgeSliderRow("L", leftNorm) {
                        leftNorm = it.coerceAtMost(rightNorm - 0.1f)
                    }
                    CropEdgeSliderRow("R", rightNorm) {
                        rightNorm = it.coerceAtLeast(leftNorm + 0.1f)
                    }
                    CropEdgeSliderRow("T", topNorm) {
                        topNorm = it.coerceAtMost(bottomNorm - 0.1f)
                    }
                    CropEdgeSliderRow("B", bottomNorm) {
                        bottomNorm = it.coerceAtLeast(topNorm + 0.1f)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selectedPath.isNotBlank()) {
                                onAutoTrim(selectedPath)
                                onDismiss()
                            }
                        },
                        enabled = selectedPath.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auto_trim_borders_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixNormal, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.autoTrimBordersAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            if (selectedPath.isNotBlank()) {
                                val norm = ImageCropMath.normalize(leftNorm, topNorm, rightNorm, bottomNorm)
                                onApplyCrop(selectedPath, norm.left, norm.top, norm.right, norm.bottom)
                                onDismiss()
                            }
                        },
                        enabled = selectedPath.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("apply_crop_button")
                    ) {
                        Text(strings.applyCropAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun CropEdgeSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$label ${(value * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp)
        )
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
    }
}

fun parseHexColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    AntiqueGold
}
