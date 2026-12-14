package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.localization.UiLanguage
import com.example.model.PdfSectionItem
import com.example.model.VisualTemplateCategory
import com.example.model.VisualTemplateSpec
import com.example.model.VisualTemplateType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualTemplatePickerPanel(
    section: PdfSectionItem,
    uiLanguage: UiLanguage,
    onUpdateVisualTemplate: (VisualTemplateSpec?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = uiLanguage == UiLanguage.FA
    val currentSpec = section.visualTemplate

    var selectedCategory by remember(section.id, currentSpec?.type?.category) {
        mutableStateOf(currentSpec?.type?.category ?: VisualTemplateCategory.QUANTITATIVE_CHARTS)
    }

    val templatesInCategory = remember(selectedCategory) {
        VisualTemplateType.entries.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = strings.visualTemplatesTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (currentSpec != null) {
                OutlinedButton(
                    onClick = { onUpdateVisualTemplate(null) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("clear_visual_template_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteLabel, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isFa) "حذف قالب" else "Clear")
                }
            }
        }

        // 6 Categories
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VisualTemplateCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(if (isFa) cat.titleFa else cat.titleEn) },
                    modifier = Modifier.testTag("template_cat_${cat.name}")
                )
            }
        }

        // Templates Grid within Selected Category (54 total across 6 categories)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            templatesInCategory.forEach { tpl ->
                val isSelected = currentSpec?.type == tpl
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(162.dp)
                        .heightIn(min = 56.dp)
                        .clickable {
                            val base = currentSpec ?: VisualTemplateSpec.fromSectionFallback(section) ?: defaultSpecForSection(section, tpl, isFa)
                            onUpdateVisualTemplate(base.copy(type = tpl))
                        }
                        .testTag("template_item_${tpl.name}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isFa) tpl.titleFa else tpl.titleEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = tpl.sampleHintEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Inline Data Editor for active template
        if (currentSpec != null) {
            var labelsText by remember(section.id, currentSpec.type, currentSpec.labels) {
                mutableStateOf(currentSpec.labels.joinToString(", "))
            }
            var valuesText by remember(section.id, currentSpec.type, currentSpec.values) {
                mutableStateOf(currentSpec.values.joinToString(", ") { formatNum(it) })
            }
            var secValuesText by remember(section.id, currentSpec.type, currentSpec.secondaryValues) {
                mutableStateOf(currentSpec.secondaryValues.joinToString(", ") { formatNum(it) })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = currentSpec.title,
                    onValueChange = { onUpdateVisualTemplate(currentSpec.copy(title = it)) },
                    label = { Text(if (isFa) "عنوان نمودار" else "Chart Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.68f)
                )
                OutlinedTextField(
                    value = currentSpec.unit,
                    onValueChange = { onUpdateVisualTemplate(currentSpec.copy(unit = it)) },
                    label = { Text(if (isFa) "واحد" else "Unit") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.32f)
                )
            }

            OutlinedTextField(
                value = labelsText,
                onValueChange = { raw ->
                    labelsText = raw
                    val parsed = raw.split(",", "،", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                    onUpdateVisualTemplate(currentSpec.copy(labels = parsed))
                },
                label = { Text(if (isFa) "برچسب‌ها / مراحل (با ویرگول جدا کنید)" else "Labels / Stages (comma separated)") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("template_labels_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = valuesText,
                    onValueChange = { raw ->
                        valuesText = raw
                        val nums = raw.split(",", "،", " ").mapNotNull { it.trim().toFloatOrNull() }
                        onUpdateVisualTemplate(currentSpec.copy(values = nums))
                    },
                    label = { Text(if (isFa) "مقادیر عددی" else "Values") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("template_values_input")
                )
                OutlinedTextField(
                    value = secValuesText,
                    onValueChange = { raw ->
                        secValuesText = raw
                        val nums = raw.split(",", "،", " ").mapNotNull { it.trim().toFloatOrNull() }
                        onUpdateVisualTemplate(currentSpec.copy(secondaryValues = nums))
                    },
                    label = { Text(if (isFa) "سری دوم (اختیاری)" else "Series 2 (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun defaultSpecForSection(
    section: PdfSectionItem,
    type: VisualTemplateType,
    isFa: Boolean
): VisualTemplateSpec {
    val defaultLabels = section.processSteps.takeIf { it.isNotEmpty() }
        ?: section.bullets.take(4).ifEmpty {
            if (isFa) listOf("مرحله ۱", "مرحله ۲", "مرحله ۳", "مرحله ۴")
            else listOf("Phase 1", "Phase 2", "Phase 3", "Phase 4")
        }
    return VisualTemplateSpec(
        type = type,
        title = section.title,
        subtitle = section.subtitle,
        labels = defaultLabels,
        values = listOf(28f, 46f, 68f, 84f).take(defaultLabels.size.coerceAtLeast(3))
    )
}

private fun formatNum(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else value.toString()
