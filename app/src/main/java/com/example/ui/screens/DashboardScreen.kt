package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.localization.UiLanguage
import com.example.model.HiradiaProject
import com.example.model.ProjectSummary
import com.example.security.GeminiModelCatalog
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BotanicalGreen700
import com.example.ui.theme.BotanicalGreen900
import com.example.ui.theme.ScientificSuccess
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiLanguage: UiLanguage,
    currentProject: HiradiaProject = HiradiaProject(),
    recentProjects: List<ProjectSummary>,
    projectDiskSizes: Map<String, Long> = emptyMap(),
    readyApiKeysCount: Int = 0,
    totalApiKeysCount: Int = 0,
    activeModelName: String = GeminiModelCatalog.DEFAULT_TEXT_MODEL,
    onToggleLanguage: () -> Unit,
    onNewProject: () -> Unit,
    onPickDocuments: () -> Unit,
    onOpenProject: (ProjectSummary) -> Unit,
    onRenameProject: (String, String) -> Unit = { _, _ -> },
    onDeleteProject: (String) -> Unit,
    onNavigateHelp: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = uiLanguage == UiLanguage.FA

    var projectPendingRename by remember { mutableStateOf<ProjectSummary?>(null) }
    var projectPendingDelete by remember { mutableStateOf<ProjectSummary?>(null) }
    val dateFormatter = remember(uiLanguage) { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    val displayedProjects = remember(
        currentProject.id,
        currentProject.title,
        currentProject.updatedAt,
        currentProject.sections.size,
        currentProject.documents.size,
        currentProject.outline,
        currentProject.hasCustomTitle,
        recentProjects
    ) {
        val activeNonEmpty = currentProject.takeIf {
            it.documents.isNotEmpty() || it.outline != null || it.sections.isNotEmpty() || it.hasCustomTitle
        }?.let { cur ->
            ProjectSummary(
                id = cur.id,
                title = cur.title,
                discipline = cur.outline?.detectedDiscipline.orEmpty(),
                sectionCount = cur.sections.size,
                documentCount = cur.documents.size,
                hasOutline = cur.outline != null,
                updatedAt = cur.updatedAt,
                payloadBytes = 0L
            )
        }
        (listOfNotNull(activeNonEmpty) + recentProjects).distinctBy { it.id }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 780.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Observatory Hero Masthead (no version badge or compression fluff)
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = BotanicalGreen900),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_botanical_1796927090508),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            alpha = 0.22f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            BotanicalGreen900.copy(alpha = 0.80f),
                                            BotanicalGreen700.copy(alpha = 0.88f),
                                            BotanicalGreen900.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val ringColor = AntiqueGold.copy(alpha = 0.14f)
                            val cx = size.width * 0.86f
                            val cy = size.height * 0.22f
                            drawCircle(color = ringColor, radius = 92f, center = Offset(cx, cy), style = Stroke(width = 1.6f))
                            drawCircle(color = ringColor, radius = 148f, center = Offset(cx, cy), style = Stroke(width = 1.1f))
                        }

                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = AntiqueGold.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_hiradia_logo_transparent),
                                            contentDescription = strings.appName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isFa) "هیرادیا" else "HIRADIA",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AntiqueGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = onToggleLanguage,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_language_button")
                                ) {
                                    Icon(Icons.Rounded.Language, contentDescription = strings.languageSwitchLabel, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isFa) "EN" else "فارسی")
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isFa) "استودیو تدوین جزوه و PDF علمی" else "Academic Scientific PDF Studio",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.subtitleEngine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE9E2D2)
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HeroStatChip(
                                    icon = Icons.Rounded.Key,
                                    text = if (isFa) "کلید آماده: $readyApiKeysCount/$totalApiKeysCount" else "Keys: $readyApiKeysCount/$totalApiKeysCount",
                                    accent = if (readyApiKeysCount > 0) Color(0xFF8BE2AE) else Color(0xFFFAD38C)
                                )
                                HeroStatChip(
                                    icon = Icons.Rounded.Bolt,
                                    text = activeModelName,
                                    mono = true
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                            ) {
                                Button(
                                    onClick = onNewProject,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AntiqueGold,
                                        contentColor = BotanicalGreen900
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("new_project_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.newProject, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onNavigateHelp,
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.7f)),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("help_guide_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = strings.helpAndGuide, tint = AntiqueGold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.helpAndGuide, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Upload Dropzone Portal
            item {
                val dashColor = MaterialTheme.colorScheme.secondary
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPickDocuments)
                        .testTag("upload_dropzone_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize().padding(6.dp)) {
                            drawRoundRect(
                                color = dashColor.copy(alpha = 0.5f),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(
                                    width = 1.6.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = strings.uploadDocumentsTitle,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(12.dp).size(28.dp)
                                )
                            }
                            Text(
                                text = strings.uploadDocumentsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.uploadDocumentsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onPickDocuments,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("dashboard_pick_files_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.pickFilesButton)
                            }
                        }
                    }
                }
            }

            // 3. Projects Workspace (Switch, Disk Footprint, Rename, Delete)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.recentProjectsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (displayedProjects.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${displayedProjects.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = onNewProject,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("projects_header_new_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.newProject)
                    }
                }
            }

            if (displayedProjects.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_studio_1796927090765),
                                contentDescription = strings.noProjectsTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(strings.noProjectsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.noProjectsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayedProjects,
                    key = { it.id },
                    contentType = { "project_card" }
                ) { proj ->
                    val isActive = proj.id == currentProject.id
                    val diskBytes = projectDiskSizes[proj.id] ?: proj.payloadBytes
                    val statusLabel = when {
                        proj.sectionCount > 0 -> if (isFa) "${proj.sectionCount} بخش PDF" else "${proj.sectionCount} PDF sections"
                        proj.hasOutline -> if (isFa) "دارای سرفصل‌ها" else "Outline ready"
                        else -> if (isFa) "پیش‌نویس" else "Draft"
                    }
                    val statusColor = when {
                        proj.sectionCount > 0 -> ScientificSuccess
                        proj.hasOutline -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenProject(proj) }
                            .testTag("project_card_${proj.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (proj.sectionCount > 0) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(11.dp).size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = proj.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isActive) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isFa) "فعال" else "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = statusColor.copy(alpha = 0.13f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Storage,
                                                contentDescription = strings.diskUsageLabel,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = formatDiskSize(diskBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("project_disk_size_${proj.id}")
                                            )
                                        }
                                    }
                                }
                                val dateStr = remember(proj.updatedAt, uiLanguage) {
                                    dateFormatter.format(Date(proj.updatedAt))
                                }
                                Text(
                                    text = "${proj.documentCount} ${if (isFa) "سند" else "doc(s)"} • $dateStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { projectPendingRename = proj },
                                modifier = Modifier.size(48.dp).testTag("rename_project_${proj.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.renameProject,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { projectPendingDelete = proj },
                                modifier = Modifier.size(48.dp).testTag("delete_project_${proj.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.deleteLabel,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    projectPendingRename?.let { target ->
        var draftTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { projectPendingRename = null },
            title = { Text(strings.renameProject) },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text(strings.projectTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_project_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProject(target.id, draftTitle)
                        projectPendingRename = null
                    },
                    enabled = draftTitle.isNotBlank()
                ) {
                    Text(strings.saveLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingRename = null }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }

    projectPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { projectPendingDelete = null },
            title = { Text(if (isFa) "حذف پروژه" else "Delete Project") },
            text = {
                Text(
                    if (isFa) "پروژه «${target.title}» و تمام فایل‌ها و تصاویر آن از حافظه حذف شوند؟"
                    else "Delete \"${target.title}\" and all its local files from disk?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target.id)
                        projectPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) {
                    Text(strings.closeLabel)
                }
            }
        )
    }
}

private fun formatDiskSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}

@Composable
private fun HeroStatChip(
    icon: ImageVector,
    text: String,
    accent: Color = Color(0xFFF6EFE0),
    mono: Boolean = false
) {
    Surface(
        color = Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (mono) FontFamily.Monospace else null,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
