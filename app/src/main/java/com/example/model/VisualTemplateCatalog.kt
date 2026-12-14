package com.example.model

import org.json.JSONArray
import org.json.JSONObject

enum class VisualTemplateCategory(
    val titleFa: String,
    val titleEn: String
) {
    QUANTITATIVE_CHARTS("نمودارهای آماری و داده‌محور", "Quantitative Charts"),
    PROCESS_WORKFLOWS("فرایندها و چرخه‌ها", "Processes & Workflows"),
    HIERARCHY_STRUCTURES("ساختارها و سلسله‌مراتب", "Hierarchies & Structures"),
    COMPARISONS_MATRICES("مقایسه و ماتریس‌ها", "Comparisons & Matrices"),
    TIMELINES_ROADMAPS("خط زمان و توالی", "Timelines & Roadmaps"),
    SCIENTIFIC_INFOGRAPHICS("اینفوگرافیک و مدل‌های علمی", "Scientific Infographics")
}

enum class VisualTemplateType(
    val category: VisualTemplateCategory,
    val titleFa: String,
    val titleEn: String,
    val sampleHintEn: String
) {
    // 1..16 Quantitative Charts
    BAR_VERTICAL(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار ستونی عمودی", "Vertical Bar Chart", "labels + values"),
    BAR_HORIZONTAL(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار میله‌ای افقی", "Horizontal Bar Chart", "labels + values"),
    BAR_GROUPED(VisualTemplateCategory.QUANTITATIVE_CHARTS, "ستونی مقایسه‌ای (گروهی)", "Grouped Bar Chart", "labels + values + secondaryValues"),
    BAR_STACKED(VisualTemplateCategory.QUANTITATIVE_CHARTS, "ستونی پشته‌ای (انباشته)", "Stacked Bar Chart", "labels + values + secondaryValues"),
    LINE_TREND(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار خطی روند", "Line Trend Chart", "labels + values"),
    MULTI_LINE_COMPARE(VisualTemplateCategory.QUANTITATIVE_CHARTS, "چندخطی مقایسه‌ای", "Multi-Line Comparison", "labels + values + secondaryValues"),
    AREA_CHART(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار مساحتی (سطحی)", "Area Chart", "labels + values"),
    SCATTER_PLOT(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار پراکندگی نقطه‌ای", "Scatter Plot", "values (X) + secondaryValues (Y)"),
    BUBBLE_CHART(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار حبابی سه‌بعدی", "Bubble Chart", "labels + values + secondaryValues"),
    PIE_CHART(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار دایره‌ای سهم", "Pie Chart", "labels + values"),
    DONUT_CHART(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار حلقه‌ای (دونات)", "Donut Chart", "labels + values"),
    RADAR_SPIDER(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار عنکبوتی (رادار)", "Radar / Spider Chart", "labels + values (+ secondaryValues)"),
    HISTOGRAM(VisualTemplateCategory.QUANTITATIVE_CHARTS, "هیستوگرام توزیع فراوانی", "Frequency Histogram", "labels (bins) + values"),
    BOX_WHISKER_PLOT(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار جعبه‌ای و میانه", "Box & Whisker Plot", "labels + values (median) + secondaryValues (spread)"),
    WATERFALL_CHART(VisualTemplateCategory.QUANTITATIVE_CHARTS, "نمودار آبشاری تغییرات", "Waterfall Delta Chart", "labels + values (+/-)"),
    GAUGE_METER(VisualTemplateCategory.QUANTITATIVE_CHARTS, "شاخص عقربه‌ای (گیج)", "Gauge / Dial Meter", "values[0] percentage or score"),

    // 17..26 Process & Workflows
    LINEAR_FLOW(VisualTemplateCategory.PROCESS_WORKFLOWS, "فلوچارت خطی گام‌به‌گام", "Linear Step Flow", "3-6 sequential labels"),
    CHEVRON_PIPELINE(VisualTemplateCategory.PROCESS_WORKFLOWS, "مسیر پیکانی (شورون)", "Chevron Pipeline", "3-5 pipeline stages"),
    FUNNEL_STAGES(VisualTemplateCategory.PROCESS_WORKFLOWS, "قیف پالایش و مراحل", "Funnel Stages", "3-5 narrowing stages"),
    STAIRCASE_GROWTH(VisualTemplateCategory.PROCESS_WORKFLOWS, "پلکان پیشرفت و تکامل", "Staircase Progression", "3-5 ascending labels"),
    SPIRAL_ITERATION(VisualTemplateCategory.PROCESS_WORKFLOWS, "مارپیچ تکرار و بهبود", "Spiral Iteration", "4-6 iterative phases"),
    BRIDGE_TRANSITION(VisualTemplateCategory.PROCESS_WORKFLOWS, "پل گذار وضعیت", "Bridge Transition", "Current -> Bridge -> Target"),
    CIRCULAR_CYCLE(VisualTemplateCategory.PROCESS_WORKFLOWS, "چرخه بسته پیوسته", "Circular Cycle", "3-6 cycle nodes"),
    FEEDBACK_LOOP(VisualTemplateCategory.PROCESS_WORKFLOWS, "حلقه بازخورد دوطرفه", "Dual Feedback Loop", "Input / Process / Output / Feedback"),
    DECISION_TREE_FLOW(VisualTemplateCategory.PROCESS_WORKFLOWS, "درخت تصمیم شرطی", "Decision Flow Branch", "Question + Yes/No branches"),
    SWIMLANE_WORKFLOW(VisualTemplateCategory.PROCESS_WORKFLOWS, "جریان کار دو مسیره", "Dual Swimlane Workflow", "2 parallel lanes of steps"),

    // 27..34 Hierarchy & Structures
    PYRAMID_HIERARCHY(VisualTemplateCategory.HIERARCHY_STRUCTURES, "هرم سلسله‌مراتب", "Pyramid Hierarchy", "3-5 layers from base to apex"),
    INVERTED_PYRAMID(VisualTemplateCategory.HIERARCHY_STRUCTURES, "هرم وارونه اولویت", "Inverted Pyramid", "3-5 narrowing layers"),
    ORG_TREE_TOP_DOWN(VisualTemplateCategory.HIERARCHY_STRUCTURES, "درخت طبقه‌بندی بالا‌به‌پایین", "Top-Down Taxonomy Tree", "Root + child branches"),
    CLADOGRAM_PHYLOGENY(VisualTemplateCategory.HIERARCHY_STRUCTURES, "شاخه‌بندی تکاملی (کلادوگرام)", "Phylogenetic Cladogram", "3-6 diverging branches"),
    CONCENTRIC_ONION(VisualTemplateCategory.HIERARCHY_STRUCTURES, "لایه‌های هم‌مرکز (پیازی)", "Concentric Onion Layers", "3-5 core-to-outer layers"),
    LAYERED_STACK_ANATOMY(VisualTemplateCategory.HIERARCHY_STRUCTURES, "آناتومی لایه‌ای سیستم", "Layered Stack Anatomy", "3-6 cross-section bands"),
    RADIAL_MIND_MAP(VisualTemplateCategory.HIERARCHY_STRUCTURES, "نقشه ذهنی شعاعی", "Radial Mind Map", "Central node + 4-6 spokes"),
    HUB_AND_SPOKE(VisualTemplateCategory.HIERARCHY_STRUCTURES, "شبکه هاب مرکزی و شاخه‌ها", "Hub & Spoke Architecture", "Core node + 4-6 components"),

    // 35..43 Comparisons & Matrices
    QUADRANT_MATRIX_2X2(VisualTemplateCategory.COMPARISONS_MATRICES, "ماتریس چهارخانه‌ای ۲×۲", "2x2 Quadrant Matrix", "4 quadrant labels"),
    VENN_TWO_SETS(VisualTemplateCategory.COMPARISONS_MATRICES, "نمودار ون دو مجموعه‌ای", "Two-Set Venn Diagram", "Set A, Set B, Overlap"),
    VENN_THREE_SETS(VisualTemplateCategory.COMPARISONS_MATRICES, "نمودار ون سه مجموعه‌ای", "Three-Set Venn Diagram", "3 overlapping sets"),
    PROS_CONS_BALANCE(VisualTemplateCategory.COMPARISONS_MATRICES, "ترازوی مزایا و معایب", "Pros vs Cons Scale", "Pros + Cons columns"),
    BEFORE_AFTER_SPLIT(VisualTemplateCategory.COMPARISONS_MATRICES, "مقایسه قبل و بعد", "Before / After Split", "Before points vs After points"),
    SWOT_BOARD(VisualTemplateCategory.COMPARISONS_MATRICES, "تحلیل چهاروجهی SWOT", "SWOT 4-Quad Board", "S, W, O, T items"),
    SPECTRUM_CONTINUUM(VisualTemplateCategory.COMPARISONS_MATRICES, "طیف پیوسته و مقیاس", "Spectrum Continuum", "Low-to-high poles + markers"),
    HEATMAP_GRID(VisualTemplateCategory.COMPARISONS_MATRICES, "نقشه حرارتی داده‌ها", "Heatmap Matrix Grid", "Row/col labels + values"),
    SCORECARD_MATRIX(VisualTemplateCategory.COMPARISONS_MATRICES, "کارت امتیاز معیارها", "Criteria Scorecard", "Metrics + scores"),

    // 44..48 Timelines & Roadmaps
    TIMELINE_HORIZONTAL(VisualTemplateCategory.TIMELINES_ROADMAPS, "خط زمان افقی رخدادها", "Horizontal Timeline", "3-6 milestones + dates"),
    TIMELINE_VERTICAL(VisualTemplateCategory.TIMELINES_ROADMAPS, "خط زمان عمودی تاریخی", "Vertical Timeline", "3-6 dated milestones"),
    GANTT_SCHEDULE(VisualTemplateCategory.TIMELINES_ROADMAPS, "نمودار گانت زمان‌بندی", "Gantt Phase Schedule", "Tasks + start/duration"),
    LIFECYCLE_ARC(VisualTemplateCategory.TIMELINES_ROADMAPS, "قوس چرخه حیات", "Lifecycle Arc Curve", "3-5 developmental stages"),
    MILESTONE_ERAS(VisualTemplateCategory.TIMELINES_ROADMAPS, "دوره‌بندی تاریخی / تکاملی", "Epoch / Era Blocks", "3-5 eras with summaries"),

    // 49..54 Scientific Infographics & KPIs
    ISHIKAWA_FISHBONE(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "استخوان ماهی علت و معلول", "Ishikawa Fishbone", "Problem head + 4-6 causes"),
    REACTION_ENERGY_PROFILE(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "پروفیل انرژی واکنش", "Reaction Energy Curve", "Reactants -> Ea -> Products"),
    CHEMICAL_PATHWAY_NODES(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "مسیر بیوشیمیایی / واکنشی", "Biochemical Pathway", "Substrates -> Enzymes -> Product"),
    FORCE_VECTOR_FREE_BODY(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "دیاگرام برداری نیروها", "Force Vector Diagram", "Labels + vector magnitudes"),
    KPI_STAT_CARDS(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "کارت‌های شاخص کلیدی (KPI)", "KPI Stat Grid", "3-4 metrics + values + units"),
    ANATOMICAL_CALLOUT_DOSSIER(VisualTemplateCategory.SCIENTIFIC_INFOGRAPHICS, "پانل تشریحی و برچسب اجزا", "Anatomical Callout Board", "Components + annotations")
}

data class VisualTemplateSpec(
    val type: VisualTemplateType,
    val title: String = "",
    val subtitle: String = "",
    val unit: String = "",
    val labels: List<String> = emptyList(),
    val values: List<Float> = emptyList(),
    val secondaryValues: List<Float> = emptyList(),
    val tertiaryValues: List<Float> = emptyList(),
    val seriesNames: List<String> = emptyList(),
    val annotations: List<String> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("templateType", type.name)
        put("title", title)
        put("subtitle", subtitle)
        put("unit", unit)
        put("labels", JSONArray(labels))
        put("values", JSONArray(values.map { it.toDouble() }))
        put("secondaryValues", JSONArray(secondaryValues.map { it.toDouble() }))
        put("tertiaryValues", JSONArray(tertiaryValues.map { it.toDouble() }))
        put("seriesNames", JSONArray(seriesNames))
        put("annotations", JSONArray(annotations))
    }

    companion object {
        fun fromJson(obj: JSONObject?): VisualTemplateSpec? {
            if (obj == null) return null
            val rawType = obj.optString("templateType").trim().uppercase()
            if (rawType.isBlank()) return null
            val parsedType = runCatching { VisualTemplateType.valueOf(rawType) }.getOrNull()
                ?: matchByFuzzyName(rawType)
                ?: return null
            return VisualTemplateSpec(
                type = parsedType,
                title = obj.optString("title").trim(),
                subtitle = obj.optString("subtitle").trim(),
                unit = obj.optString("unit").trim(),
                labels = obj.optJSONArray("labels").toCleanStrings(),
                values = obj.optJSONArray("values").toFloatList(),
                secondaryValues = obj.optJSONArray("secondaryValues").toFloatList(),
                tertiaryValues = obj.optJSONArray("tertiaryValues").toFloatList(),
                seriesNames = obj.optJSONArray("seriesNames").toCleanStrings(),
                annotations = obj.optJSONArray("annotations").toCleanStrings()
            )
        }

        fun fromSectionFallback(section: PdfSectionItem): VisualTemplateSpec? {
            section.visualTemplate?.let { return it }
            if (section.processSteps.size >= 2) {
                return VisualTemplateSpec(
                    type = VisualTemplateType.CHEVRON_PIPELINE,
                    title = section.title,
                    labels = section.processSteps.take(6)
                )
            }
            if (section.tableHeaders.isNotEmpty() && section.tableRows.isNotEmpty()) {
                val numericVals = section.tableRows.mapNotNull { row ->
                    row.drop(1).firstOrNull()?.replace(Regex("[^0-9.\\-]"), "")?.toFloatOrNull()
                }
                if (numericVals.size >= 2) {
                    return VisualTemplateSpec(
                        type = VisualTemplateType.BAR_VERTICAL,
                        title = section.title,
                        labels = section.tableRows.take(numericVals.size).map { it.firstOrNull().orEmpty() },
                        values = numericVals
                    )
                }
                return VisualTemplateSpec(
                    type = VisualTemplateType.SCORECARD_MATRIX,
                    title = section.title,
                    labels = section.tableRows.take(6).map { it.joinToString(" • ") },
                    annotations = section.tableHeaders.take(4)
                )
            }
            if (section.bullets.size >= 2 || section.bilingualTerms.size >= 2) {
                val items = if (section.bullets.isNotEmpty()) {
                    section.bullets.take(6)
                } else {
                    section.bilingualTerms.take(6).map { "${it.persian.ifBlank { it.english }}: ${it.definition}".trim(':', ' ') }
                }
                return VisualTemplateSpec(
                    type = VisualTemplateType.RADIAL_MIND_MAP,
                    title = section.title,
                    subtitle = section.subtitle,
                    labels = items
                )
            }
            return null
        }

        private fun matchByFuzzyName(raw: String): VisualTemplateType? {
            return VisualTemplateType.entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    raw.contains(it.name, ignoreCase = true)
            }
        }

        private fun JSONArray?.toCleanStrings(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { optString(it).trim().takeIf { s -> s.isNotBlank() } }
        }

        private fun JSONArray?.toFloatList(): List<Float> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { idx ->
                val v = opt(idx)
                when (v) {
                    is Number -> v.toFloat()
                    is String -> v.trim().replace(",", "").toFloatOrNull()
                    else -> null
                }
            }
        }
    }
}
