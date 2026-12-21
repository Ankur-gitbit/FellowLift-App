package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.AppLanguage
import com.ankursingh.postdocfunding.data.CustomLanguagePack
import com.ankursingh.postdocfunding.data.DisplaySettings
import org.json.JSONObject

data class LocalizedStrings(
    val canvasTab: String,
    val urgentRadarTitle: String,
    val recommendedTitle: String,
    val selectCountryTitle: String,
    val ganttTitle: String,
    val financeTitle: String,
    val guideBtn: String,
    val cvBtn: String,
    val scanBtn: String,
    val addBtn: String,
    val labsBtn: String,
    val handlesBtn: String,
    val fxCalcBtn: String,
    val downloadsBtn: String,
    val hubFunding: String,
    val hubTracker: String,
    val quickView: String,
    val openSheet: String,
)

object AppStrings {
    val STRING_KEYS: List<Pair<String, String>> = listOf(
        "canvasTab" to "📊 Canvas",
        "urgentRadarTitle" to "GLOBAL URGENT RADAR • ALL COUNTRIES",
        "recommendedTitle" to "✨ RECOMMENDED FOR",
        "selectCountryTitle" to "SELECT COUNTRY OF INTEREST",
        "ganttTitle" to "GANTT DEADLINE TIMELINE",
        "financeTitle" to "FINANCE COMPARISON",
        "guideBtn" to "✨ Guide",
        "cvBtn" to "📄 CV",
        "scanBtn" to "📡 Scan",
        "addBtn" to "➕ Add",
        "labsBtn" to "🔬 Labs",
        "handlesBtn" to "🔗 Handles",
        "fxCalcBtn" to "💱 FX/Calc",
        "downloadsBtn" to "⬇ Net",
        "hubFunding" to "🎓 Funding & Fellowship Opportunities",
        "hubTracker" to "🧭 Positions Tracker",
        "quickView" to "Quick View",
        "openSheet" to "Sheet →",
    )

    val PRESET_LANGUAGES: List<Triple<String, String, Boolean>> = listOf(
        Triple("bn", "বাংলা (Bengali)", false),
        Triple("ta", "தமிழ் (Tamil)", false),
        Triple("te", "తెలుగు (Telugu)", false),
        Triple("mr", "मराठी (Marathi)", false),
        Triple("ja", "日本語 (Japanese)", false),
        Triple("zh", "中文 (Chinese)", false),
        Triple("ko", "한국어 (Korean)", false),
        Triple("ar", "العربية (Arabic)", true),
        Triple("it", "Italiano (Italian)", false),
        Triple("pt", "Português (Portuguese)", false),
        Triple("nl", "Nederlands (Dutch)", false),
        Triple("ru", "Русский (Russian)", false),
    )

    fun forLanguage(lang: AppLanguage): LocalizedStrings = when (lang) {
        AppLanguage.EN -> LocalizedStrings(
            canvasTab = "📊 Canvas",
            urgentRadarTitle = "GLOBAL URGENT RADAR • ALL COUNTRIES",
            recommendedTitle = "✨ RECOMMENDED FOR",
            selectCountryTitle = "SELECT COUNTRY OF INTEREST",
            ganttTitle = "GANTT DEADLINE TIMELINE",
            financeTitle = "FINANCE COMPARISON",
            guideBtn = "✨ Guide",
            cvBtn = "📄 CV",
            scanBtn = "📡 Scan",
            addBtn = "➕ Add",
            labsBtn = "🔬 Labs",
            handlesBtn = "🔗 Handles",
            fxCalcBtn = "💱 FX/Calc",
            downloadsBtn = "⬇ Net",
            hubFunding = "🎓 Funding & Fellowship Opportunities",
            hubTracker = "🧭 Positions Tracker",
            quickView = "Quick View",
            openSheet = "Sheet →",
        )
        AppLanguage.HI -> LocalizedStrings(
            canvasTab = "📊 कैनवास",
            urgentRadarTitle = "वैश्विक तत्काल समयसीमा • सभी देश",
            recommendedTitle = "✨ आपके लिए सुझाए गए",
            selectCountryTitle = "पसंदीदा देश चुनें",
            ganttTitle = "गैंट समयरेखा पूर्वावलोकन",
            financeTitle = "वित्तीय तुलना",
            guideBtn = "✨ गाइड",
            cvBtn = "📄 CV",
            scanBtn = "📡 स्कैन",
            addBtn = "➕ जोड़ें",
            labsBtn = "🔬 लैब्स",
            handlesBtn = "🔗 हैंडल",
            fxCalcBtn = "💱 मुद्रा/कैलक",
            downloadsBtn = "⬇ डाउनलोड",
            hubFunding = "🎓 फंडिंग और फेलोशिप अवसर",
            hubTracker = "🧭 पद ट्रैकर",
            quickView = "त्वरित दृश्य",
            openSheet = "शीट →",
        )
        AppLanguage.DE -> LocalizedStrings(
            canvasTab = "📊 Übersicht",
            urgentRadarTitle = "GLOBALE DRINGENDE FRISTEN • ALLE LÄNDER",
            recommendedTitle = "✨ EMPFOHLEN FÜR",
            selectCountryTitle = "ZIEL-LAND AUSWÄHLEN",
            ganttTitle = "GANTT-FRISTENPLAN",
            financeTitle = "FINANZVERGLEICH",
            guideBtn = "✨ Guide",
            cvBtn = "📄 CV",
            scanBtn = "📡 Scan",
            addBtn = "➕ Neu",
            labsBtn = "🔬 Labore",
            handlesBtn = "🔗 Profile",
            fxCalcBtn = "💱 FX/Rechner",
            downloadsBtn = "⬇ Netz",
            hubFunding = "🎓 Förderung & Stipendien",
            hubTracker = "🧭 Stellen-Tracker",
            quickView = "Kurzansicht",
            openSheet = "Tabelle →",
        )
        AppLanguage.FR -> LocalizedStrings(
            canvasTab = "📊 Canevas",
            urgentRadarTitle = "RADAR URGENT MONDIAL • TOUS PAYS",
            recommendedTitle = "✨ RECOMMANDÉ POUR",
            selectCountryTitle = "CHOISIR UN PAYS",
            ganttTitle = "CHRONOLOGIE GANTT",
            financeTitle = "COMPARAISON FINANCIÈRE",
            guideBtn = "✨ Guide",
            cvBtn = "📄 CV",
            scanBtn = "📡 Scan",
            addBtn = "➕ Ajout",
            labsBtn = "🔬 Labos",
            handlesBtn = "🔗 Profils",
            fxCalcBtn = "💱 FX/Calc",
            downloadsBtn = "⬇ Téléch.",
            hubFunding = "🎓 Bourses & Financements",
            hubTracker = "🧭 Suivi des postes",
            quickView = "Aperçu",
            openSheet = "Feuille →",
        )
        AppLanguage.ES -> LocalizedStrings(
            canvasTab = "📊 Lienzo",
            urgentRadarTitle = "RADAR URGENTE GLOBAL • TODOS LOS PAÍSES",
            recommendedTitle = "✨ RECOMENDADO PARA",
            selectCountryTitle = "SELECCIONAR PAÍS",
            ganttTitle = "LÍNEA GANTT DE PLAZOS",
            financeTitle = "COMPARATIVA FINANCIERA",
            guideBtn = "✨ Guía",
            cvBtn = "📄 CV",
            scanBtn = "📡 Escanear",
            addBtn = "➕ Añadir",
            labsBtn = "🔬 Labs",
            handlesBtn = "🔗 Perfiles",
            fxCalcBtn = "💱 FX/Calc",
            downloadsBtn = "⬇ Red",
            hubFunding = "🎓 Becas y Financiamiento",
            hubTracker = "🧭 Rastreador de puestos",
            quickView = "Vista rápida",
            openSheet = "Hoja →",
        )
    }

    fun resolve(settings: DisplaySettings, customPacks: List<CustomLanguagePack>): LocalizedStrings {
        val code = settings.customLanguageCode
        val custom = if (!code.isNullOrBlank()) customPacks.find { it.code.equals(code, ignoreCase = true) } else null
        return if (custom != null) fromCustomPack(custom) else forLanguage(settings.language)
    }

    fun isRtlActive(settings: DisplaySettings, customPacks: List<CustomLanguagePack>): Boolean {
        val code = settings.customLanguageCode ?: return false
        return customPacks.find { it.code.equals(code, ignoreCase = true) }?.isRtl == true
    }

    fun fromCustomPack(pack: CustomLanguagePack): LocalizedStrings {
        val en = forLanguage(AppLanguage.EN)
        fun pick(key: String, fallback: String): String =
            pack.translations[key]?.trim()?.takeIf { it.isNotBlank() } ?: fallback
        return LocalizedStrings(
            canvasTab = pick("canvasTab", en.canvasTab),
            urgentRadarTitle = pick("urgentRadarTitle", en.urgentRadarTitle),
            recommendedTitle = pick("recommendedTitle", en.recommendedTitle),
            selectCountryTitle = pick("selectCountryTitle", en.selectCountryTitle),
            ganttTitle = pick("ganttTitle", en.ganttTitle),
            financeTitle = pick("financeTitle", en.financeTitle),
            guideBtn = pick("guideBtn", en.guideBtn),
            cvBtn = pick("cvBtn", en.cvBtn),
            scanBtn = pick("scanBtn", en.scanBtn),
            addBtn = pick("addBtn", en.addBtn),
            labsBtn = pick("labsBtn", en.labsBtn),
            handlesBtn = pick("handlesBtn", en.handlesBtn),
            fxCalcBtn = pick("fxCalcBtn", en.fxCalcBtn),
            downloadsBtn = pick("downloadsBtn", en.downloadsBtn),
            hubFunding = pick("hubFunding", en.hubFunding),
            hubTracker = pick("hubTracker", en.hubTracker),
            quickView = pick("quickView", en.quickView),
            openSheet = pick("openSheet", en.openSheet),
        )
    }

    fun packToJson(pack: CustomLanguagePack): String {
        val t = JSONObject()
        STRING_KEYS.forEach { (k, def) ->
            t.put(k, pack.translations[k]?.takeIf { it.isNotBlank() } ?: def)
        }
        return JSONObject().apply {
            put("code", pack.code.trim().lowercase())
            put("displayName", pack.displayName.trim())
            put("isRtl", pack.isRtl)
            put("source", pack.source)
            put("translations", t)
        }.toString(2)
    }

    fun parsePackJson(raw: String, sourceFallback: String = "File Import"): CustomLanguagePack? = runCatching {
        val o = JSONObject(raw)
        val code = o.optString("code").trim().lowercase()
        val name = o.optString("displayName").ifBlank { o.optString("name") }.trim()
        val tObj = o.optJSONObject("translations") ?: return null
        if (code.isBlank() || name.isBlank()) return null
        val map = mutableMapOf<String, String>()
        tObj.keys().forEach { k ->
            val v = tObj.optString(k)
            if (v.isNotBlank()) map[k] = v
        }
        CustomLanguagePack(
            code = code,
            displayName = name,
            isRtl = o.optBoolean("isRtl", false),
            source = o.optString("source").ifBlank { sourceFallback },
            translations = map,
        )
    }.getOrNull()

    fun templateJson(code: String = "bn", displayName: String = "বাংলা (Bengali)", isRtl: Boolean = false): String =
        packToJson(
            CustomLanguagePack(
                code = code,
                displayName = displayName,
                isRtl = isRtl,
                source = "Template",
                translations = STRING_KEYS.toMap(),
            ),
        )
}
