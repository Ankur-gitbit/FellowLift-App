package com.ankursingh.postdocfunding.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class UserPrefsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("postdoc_fundiq_prefs_v2", Context.MODE_PRIVATE)
    private val legacyPrefs = context.getSharedPreferences("postdoc_fundiq_prefs", Context.MODE_PRIVATE)

    companion object {
        const val DEFAULT_PROFILE_ID = "default_ankur"

        fun defaultAnkurProfile(): UserProfile = UserProfile(
            id = DEFAULT_PROFILE_ID,
            name = "Ankur Singh",
            email = "ankursingh@iitgn.ac.in",
            degreeTarget = DegreeFilter.POSTDOC,
            citizenship = "India",
            cvFileName = "Ankur_Singh_CV_SinglePage_Impact.pdf",
            cvSnippet = "PhD Scholar (June 2026) • PMRF Fellow • IIT Gandhinagar • Programmable DNA hydrogels (4WJ-X, PX1, TT1), MSC mechanobiology, Piezo1/YAP/TAZ, Airyscan 2, Leica SP8, BioAFM.",
            interests = listOf(
                "DNA Nanotech", "Mechanobiology", "Cell Biology", "Cancer Biology",
                "Tissue Regeneration", "Organoids", "Biophysics", "Super-Res/Cryo-EM", "BioAFM", "Hydrogels",
            ),
            keywords = listOf(
                "dna", "hydrogel", "4wj", "mechanobiology", "piezo1", "yap", "msc",
                "stem cell", "organoid", "cancer", "confocal", "airyscan", "afm", "bioafm", "biophysics",
            ),
            skills = listOf(
                "Super-Res / Airyscan", "Confocal Microscopy", "BioAFM / Force Spec",
                "DNA Origami / Hydrogels", "Cell Culture", "Stem Cell Diff.",
                "qPCR / Western Blot", "Rheology", "ImageJ / CellProfiler", "Python / ML",
            ),
            experienceLevel = ExperienceLevel.RECENT_PHD_0_2,
            publicationsCount = 13,
            preferredRegions = listOf("Europe", "North America", "Asia-Pacific"),
            goals = listOf("Top Prestige / PI Track", "High-End Microscopy", "Max Savings"),
            customInterestNote = "Programmable DNA crossover hydrogels for MSC mechanobiology, organoids & cancer microenvironment modeling.",
            handles = ConnectedHandles(
                orcid = "0000-0002-5630-4826",
                googleScholarId = "cMIz-UIAAAAJ",
                personalWebsite = "https://ankursingh58.wixsite.com",
                scholarWorksCount = 13,
                scholarCitations = 127,
                scholarHIndex = 7,
            ),
            isDefault = true,
        )
    }

    fun loadActiveProfileId(): String =
        prefs.getString("active_profile_id", DEFAULT_PROFILE_ID) ?: DEFAULT_PROFILE_ID

    fun saveActiveProfileId(id: String) {
        prefs.edit().putString("active_profile_id", id).apply()
    }

    fun loadProfiles(): List<UserProfile> {
        val raw = prefs.getString("profiles_json", null)
        if (raw.isNullOrBlank()) return listOf(defaultAnkurProfile())
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val deg = DegreeFilter.entries.find { it.name == o.optString("degreeTarget") } ?: DegreeFilter.ALL
                val exp = ExperienceLevel.entries.find { it.name == o.optString("experienceLevel") } ?: ExperienceLevel.RECENT_PHD_0_2
                val isDef = o.optBoolean("isDefault", false)
                val loadedSkills = o.optJSONArray("skills")?.toStrings().orEmpty()
                val loadedPubs = o.optInt("publicationsCount", 0)
                val loadedRegions = o.optJSONArray("preferredRegions")?.toStrings().orEmpty()
                val loadedGoals = o.optJSONArray("goals")?.toStrings().orEmpty()
                val loadedNote = o.optString("customInterestNote", "")
                val hObj = o.optJSONObject("handles")
                val seed = if (isDef && (loadedSkills.isEmpty() || hObj == null)) defaultAnkurProfile() else null
                val handles = if (hObj != null) {
                    ConnectedHandles(
                        orcid = hObj.optString("orcid", ""),
                        googleScholarId = hObj.optString("googleScholarId", ""),
                        linkedinHandle = hObj.optString("linkedinHandle", ""),
                        xHandle = hObj.optString("xHandle", ""),
                        instagramHandle = hObj.optString("instagramHandle", ""),
                        blueskyHandle = hObj.optString("blueskyHandle", ""),
                        githubHandle = hObj.optString("githubHandle", ""),
                        personalWebsite = hObj.optString("personalWebsite", ""),
                        lastSyncedAt = hObj.optString("lastSyncedAt", ""),
                        scholarWorksCount = hObj.optInt("scholarWorksCount", 0),
                        scholarCitations = hObj.optInt("scholarCitations", 0),
                        scholarHIndex = hObj.optInt("scholarHIndex", 0),
                    )
                } else seed?.handles ?: ConnectedHandles()
                UserProfile(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    email = o.optString("email", ""),
                    degreeTarget = deg,
                    citizenship = o.optString("citizenship", "India"),
                    cvFileName = o.optString("cvFileName", ""),
                    cvSnippet = o.optString("cvSnippet", ""),
                    interests = o.optJSONArray("interests")?.toStrings().orEmpty(),
                    keywords = o.optJSONArray("keywords")?.toStrings().orEmpty(),
                    skills = if (seed != null && loadedSkills.isEmpty()) seed.skills else loadedSkills,
                    experienceLevel = exp,
                    publicationsCount = if (seed != null && loadedPubs == 0) seed.publicationsCount else loadedPubs,
                    preferredRegions = if (seed != null && loadedRegions.isEmpty()) seed.preferredRegions else loadedRegions,
                    goals = if (seed != null && loadedGoals.isEmpty()) seed.goals else loadedGoals,
                    customInterestNote = if (seed != null && loadedNote.isBlank()) seed.customInterestNote else loadedNote,
                    handles = handles,
                    isDefault = isDef,
                )
            }
            if (list.isEmpty()) listOf(defaultAnkurProfile()) else list
        } catch (_: Exception) {
            listOf(defaultAnkurProfile())
        }
    }

    fun saveProfiles(profiles: List<UserProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("email", p.email)
                    put("degreeTarget", p.degreeTarget.name)
                    put("citizenship", p.citizenship)
                    put("cvFileName", p.cvFileName)
                    put("cvSnippet", p.cvSnippet)
                    put("interests", JSONArray(p.interests))
                    put("keywords", JSONArray(p.keywords))
                    put("skills", JSONArray(p.skills))
                    put("experienceLevel", p.experienceLevel.name)
                    put("publicationsCount", p.publicationsCount)
                    put("preferredRegions", JSONArray(p.preferredRegions))
                    put("goals", JSONArray(p.goals))
                    put("customInterestNote", p.customInterestNote)
                    put(
                        "handles",
                        JSONObject().apply {
                            put("orcid", p.handles.orcid)
                            put("googleScholarId", p.handles.googleScholarId)
                            put("linkedinHandle", p.handles.linkedinHandle)
                            put("xHandle", p.handles.xHandle)
                            put("instagramHandle", p.handles.instagramHandle)
                            put("blueskyHandle", p.handles.blueskyHandle)
                            put("githubHandle", p.handles.githubHandle)
                            put("personalWebsite", p.handles.personalWebsite)
                            put("lastSyncedAt", p.handles.lastSyncedAt)
                            put("scholarWorksCount", p.handles.scholarWorksCount)
                            put("scholarCitations", p.handles.scholarCitations)
                            put("scholarHIndex", p.handles.scholarHIndex)
                        },
                    )
                    put("isDefault", p.isDefault)
                },
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    private fun pKey(profileId: String, suffix: String) = "u_${profileId}_$suffix"

    fun loadTrackers(profileId: String): Map<String, ProgramTrackerRecord> {
        val raw = prefs.getString(pKey(profileId, "trackers"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("trackers_json", "{}") else "{}"
        val root = JSONObject(raw ?: "{}")
        val map = mutableMapOf<String, ProgramTrackerRecord>()
        root.keys().forEach { id ->
            val obj = root.getJSONObject(id)
            val stageName = obj.optString("stage", ApplicationStage.NOT_STARTED.name)
            val stage = ApplicationStage.entries.find { it.name == stageName } ?: ApplicationStage.NOT_STARTED
            map[id] = ProgramTrackerRecord(
                bookmarked = obj.optBoolean("bookmarked", false),
                stage = stage,
                personalNote = obj.optString("note", ""),
                completedSteps = obj.optJSONArray("completedSteps")?.toStrings()?.toSet().orEmpty(),
                readyDocuments = obj.optJSONArray("readyDocuments")?.toStrings()?.toSet().orEmpty(),
            )
        }
        return map
    }

    fun saveTrackers(profileId: String, trackers: Map<String, ProgramTrackerRecord>) {
        val root = JSONObject()
        trackers.forEach { (id, rec) ->
            root.put(
                id,
                JSONObject().apply {
                    put("bookmarked", rec.bookmarked)
                    put("stage", rec.stage.name)
                    put("note", rec.personalNote)
                    put("completedSteps", JSONArray(rec.completedSteps.toList()))
                    put("readyDocuments", JSONArray(rec.readyDocuments.toList()))
                },
            )
        }
        prefs.edit().putString(pKey(profileId, "trackers"), root.toString()).apply()
    }

    fun loadHouseholdMode(profileId: String): HouseholdMode {
        val raw = prefs.getString(pKey(profileId, "household"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("household_mode", HouseholdMode.SINGLE.name) else HouseholdMode.SINGLE.name
        return HouseholdMode.entries.find { it.name == raw } ?: HouseholdMode.SINGLE
    }

    fun saveHouseholdMode(profileId: String, mode: HouseholdMode) {
        prefs.edit().putString(pKey(profileId, "household"), mode.name).apply()
    }

    fun loadFxOverrides(profileId: String): Map<String, Double> {
        val raw = prefs.getString(pKey(profileId, "fx"), null)
            ?: if (profileId == DEFAULT_PROFILE_ID) legacyPrefs.getString("fx_overrides_json", "{}") else "{}"
        val root = JSONObject(raw ?: "{}")
        val map = mutableMapOf<String, Double>()
        root.keys().forEach { key -> map[key] = root.getDouble(key) }
        return map
    }

    fun saveFxOverrides(profileId: String, overrides: Map<String, Double>) {
        val root = JSONObject()
        overrides.forEach { (k, v) -> root.put(k, v) }
        prefs.edit().putString(pKey(profileId, "fx"), root.toString()).apply()
    }

    fun loadCustomPrograms(profileId: String): List<FundingProgram> {
        val raw = prefs.getString(pKey(profileId, "custom_programs"), "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> parseProgram(arr.getJSONObject(i)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomPrograms(profileId: String, list: List<FundingProgram>) {
        val arr = JSONArray()
        list.forEach { p -> arr.put(serializeProgram(p)) }
        prefs.edit().putString(pKey(profileId, "custom_programs"), arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    // ---------- Open-Ended 18-Column Positions Tracker (Sheet1!A2:R) ----------

    fun loadCanvasEnabledTracks(profileId: String): Set<String> {
        val raw = prefs.getString(pKey(profileId, "canvas_enabled_tracks"), null)
            ?: return OpportunityLevel.defaultEnabledSet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrDefault(OpportunityLevel.defaultEnabledSet())
    }

    fun saveCanvasEnabledTracks(profileId: String, tracks: Set<String>) {
        prefs.edit().putString(pKey(profileId, "canvas_enabled_tracks"), JSONArray(tracks.toList()).toString()).apply()
    }

    fun loadTrackedPositions(profileId: String): List<TrackedPosition> {
        val raw = prefs.getString(pKey(profileId, "tracked_positions_a_r"), null)
        if (raw.isNullOrBlank()) {
            return if (profileId == DEFAULT_PROFILE_ID) {
                prefs.edit()
                    .putBoolean(pKey(profileId, "faculty_seeded_v117"), true)
                    .putBoolean(pKey(profileId, "industry_seeded_v118"), true)
                    .apply()
                defaultSeedPositions() + defaultFacultySeedPositions() + defaultIndustryStartupSeedPositions()
            } else emptyList()
        }
        var parsed = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i -> parseTrackedPosition(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())

        var dirty = false
        val facultySeeded = prefs.getBoolean(pKey(profileId, "faculty_seeded_v117"), false)
        if (profileId == DEFAULT_PROFILE_ID && !facultySeeded && parsed.none { it.level.equals("Faculty", ignoreCase = true) }) {
            parsed = parsed + defaultFacultySeedPositions()
            prefs.edit().putBoolean(pKey(profileId, "faculty_seeded_v117"), true).apply()
            dirty = true
        }
        val indSeeded = prefs.getBoolean(pKey(profileId, "industry_seeded_v118"), false)
        if (profileId == DEFAULT_PROFILE_ID && !indSeeded && parsed.none { it.level.equals("Industry", true) || it.level.equals("Startups", true) }) {
            parsed = parsed + defaultIndustryStartupSeedPositions()
            prefs.edit().putBoolean(pKey(profileId, "industry_seeded_v118"), true).apply()
            dirty = true
        }
        if (dirty) saveTrackedPositions(profileId, parsed)
        return parsed
    }

    fun saveTrackedPositions(profileId: String, list: List<TrackedPosition>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("level", p.level)
                    put("dateDiscovered", p.dateDiscovered)
                    put("positionTitle", p.positionTitle)
                    put("institution", p.institution)
                    put("piOrLab", p.piOrLab)
                    put("location", p.location)
                    put("country", p.country)
                    put("researchDomain", p.researchDomain)
                    put("sourcePlatform", p.sourcePlatform)
                    put("currency", p.currency)
                    put("currencySymbol", p.currencySymbol)
                    put("statedGrossSalary", p.statedGrossSalary)
                    put("grossAnnualLocal", p.grossAnnualLocal)
                    put("taxDeductionPct", p.taxDeductionPct)
                    put("monthlyNetLocal", p.monthlyNetLocal)
                    put("monthlyGrossInr", p.monthlyGrossInr)
                    put("monthlyNetInr", p.monthlyNetInr)
                    put("matchingSkills", p.matchingSkills)
                    put("applicationDeadline", p.applicationDeadline)
                    put("applicationLink", p.applicationLink)
                    put("applicationStatus", p.applicationStatus)
                    put("coverLetterUrlOrPath", p.coverLetterUrlOrPath)
                    put("driveFolderUrlOrPath", p.driveFolderUrlOrPath)
                    put("bookmarked", p.bookmarked)
                    put("readyDocs", JSONArray(p.readyDocs.toList()))
                    put("extraDocsNote", p.extraDocsNote)
                    put("submittedUrl", p.submittedUrl)
                    put("dateIncorporated", p.dateIncorporated.ifBlank { p.dateDiscovered })
                },
            )
        }
        prefs.edit().putString(pKey(profileId, "tracked_positions_a_r"), arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    private fun parseTrackedPosition(o: JSONObject): TrackedPosition = TrackedPosition(
        id = o.getString("id"),
        level = o.optString("level", "Postdoc"),
        dateDiscovered = o.optString("dateDiscovered", "2026-12-21"),
        positionTitle = o.optString("positionTitle", "Research Position"),
        institution = o.optString("institution", "Verify on Portal"),
        piOrLab = o.optString("piOrLab", "Lab Group"),
        location = o.optString("location", "Verify Location"),
        country = o.optString("country", "Germany"),
        researchDomain = o.optString("researchDomain", "Biophysics"),
        sourcePlatform = o.optString("sourcePlatform", "Manual"),
        currency = o.optString("currency", "EUR"),
        currencySymbol = o.optString("currencySymbol", "€"),
        statedGrossSalary = o.optString("statedGrossSalary", "TBD"),
        grossAnnualLocal = o.optDouble("grossAnnualLocal", 0.0),
        taxDeductionPct = o.optDouble("taxDeductionPct", 25.0),
        monthlyNetLocal = o.optDouble("monthlyNetLocal", 0.0),
        monthlyGrossInr = o.optDouble("monthlyGrossInr", 0.0),
        monthlyNetInr = o.optDouble("monthlyNetInr", 0.0),
        matchingSkills = o.optString("matchingSkills", "DNA nanotech, mechanobiology"),
        applicationDeadline = o.optString("applicationDeadline", "Rolling"),
        applicationLink = o.optString("applicationLink", "https://euraxess.ec.europa.eu"),
        applicationStatus = o.optString("applicationStatus", "Discovered"),
        coverLetterUrlOrPath = o.optString("coverLetterUrlOrPath", "Pending Generation"),
        driveFolderUrlOrPath = o.optString("driveFolderUrlOrPath", "Prospective_postdoc/"),
        bookmarked = o.optBoolean("bookmarked", false),
        readyDocs = o.optJSONArray("readyDocs")?.toStrings()?.toSet().orEmpty(),
        extraDocsNote = o.optString("extraDocsNote", ""),
        submittedUrl = o.optString("submittedUrl", ""),
        dateIncorporated = o.optString("dateIncorporated", "").ifBlank { o.optString("dateDiscovered", "2026-12-21") },
    )

    private fun defaultIndustryStartupSeedPositions(): List<TrackedPosition> = listOf(
        TrackedPosition(
            id = "tp_ind_novartis",
            level = "Industry",
            dateDiscovered = "2026-12-21",
            positionTitle = "Senior Scientist — Bio-Nanotech & Drug Delivery",
            institution = "Novartis (NIBR)",
            piOrLab = "Chemical Biology & Delivery R&D",
            location = "Basel, Switzerland",
            country = "Switzerland",
            researchDomain = "Nucleic Acid Delivery, Biomaterials, Biophysics",
            sourcePlatform = "BioSpace",
            currency = "CHF", currencySymbol = "CHF ",
            statedGrossSalary = "CHF 135,000/yr (+ bonus)",
            grossAnnualLocal = 135000.0, taxDeductionPct = 20.0,
            monthlyNetLocal = 9000.0, monthlyGrossInr = 1193625.0, monthlyNetInr = 954900.0,
            matchingSkills = "DNA nanotech, hydrogels, nanoparticle characterization, microscopy",
            applicationDeadline = "Rolling",
            applicationLink = "https://www.novartis.com/careers",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Switzerland/Novartis_NIBR/Delivery_RD",
        ),
        TrackedPosition(
            id = "tp_ind_roche",
            level = "Industry",
            dateDiscovered = "2026-12-21",
            positionTitle = "Scientist — 3D Organoids & High-Content Imaging",
            institution = "Roche (pRED)",
            piOrLab = "Translational Models & Imaging",
            location = "Basel, Switzerland",
            country = "Switzerland",
            researchDomain = "Organoids, Confocal Imaging, Cancer Biology",
            sourcePlatform = "PharmiWeb",
            currency = "CHF", currencySymbol = "CHF ",
            statedGrossSalary = "CHF 128,000/yr (+ bonus)",
            grossAnnualLocal = 128000.0, taxDeductionPct = 20.0,
            monthlyNetLocal = 8533.0, monthlyGrossInr = 1131733.0, monthlyNetInr = 905387.0,
            matchingSkills = "3D cell culture, Airyscan/confocal, ImageJ/CellProfiler, cancer models",
            applicationDeadline = "2027-03-15",
            applicationLink = "https://careers.roche.com",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Switzerland/Roche_pRED/Imaging_RD",
        ),
        TrackedPosition(
            id = "tp_ind_biontech",
            level = "Industry",
            dateDiscovered = "2026-12-21",
            positionTitle = "Scientist — Nucleic Acid Formulations & Biophysics",
            institution = "BioNTech SE",
            piOrLab = "RNA / Nanomedicine R&D",
            location = "Mainz, Germany",
            country = "Germany",
            researchDomain = "Nucleic Acids, Nanocarriers, Biophysics",
            sourcePlatform = "LinkedIn",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€76,000/yr (+ bonus)",
            grossAnnualLocal = 76000.0, taxDeductionPct = 35.0,
            monthlyNetLocal = 4117.0, monthlyGrossInr = 630167.0, monthlyNetInr = 409608.0,
            matchingSkills = "DNA/RNA self-assembly, TEM/Cryo-TEM, rheology, formulation analytics",
            applicationDeadline = "Rolling",
            applicationLink = "https://www.biontech.com/careers",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Germany/BioNTech/RNA_RD",
        ),
        TrackedPosition(
            id = "tp_ind_illumina",
            level = "Industry",
            dateDiscovered = "2026-12-21",
            positionTitle = "Research Scientist — Surface Biophysics & DNA Assays",
            institution = "Illumina",
            piOrLab = "Advanced Science & Surface Tech",
            location = "Cambridge, UK",
            country = "United Kingdom",
            researchDomain = "DNA Nanotechnology, Surface Biophysics, Fluorescence",
            sourcePlatform = "LinkedIn",
            currency = "GBP", currencySymbol = "£",
            statedGrossSalary = "£62,000/yr (+ equity)",
            grossAnnualLocal = 62000.0, taxDeductionPct = 27.0,
            monthlyNetLocal = 3772.0, monthlyGrossInr = 608633.0, monthlyNetInr = 444302.0,
            matchingSkills = "DNA functionalization, AFM, super-res fluorescence, quantitative analysis",
            applicationDeadline = "2027-02-28",
            applicationLink = "https://www.illumina.com/company/careers.html",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/United_Kingdom/Illumina/Surface_Biophysics",
        ),
        TrackedPosition(
            id = "tp_st_spatial",
            level = "Startups",
            dateDiscovered = "2026-12-21",
            positionTitle = "Assay Development Scientist — DNA Spatial Barcoding",
            institution = "Biotech Startup (Series A)",
            piOrLab = "Core Assay Team",
            location = "Boston, USA",
            country = "USA",
            researchDomain = "DNA Nanotech, Super-Resolution, Spatial Biology",
            sourcePlatform = "YC Startups",
            currency = "USD", currencySymbol = "$",
            statedGrossSalary = "$125,000/yr (+ startup equity)",
            grossAnnualLocal = 125000.0, taxDeductionPct = 26.0,
            monthlyNetLocal = 7708.0, monthlyGrossInr = 885417.0, monthlyNetInr = 655208.0,
            matchingSkills = "DNA origami/barcoding, confocal/STED, Python, rapid prototyping",
            applicationDeadline = "Rolling",
            applicationLink = "https://www.workatastartup.com/jobs?query=biotech",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/USA/Biotech_Startup/Assay_Team",
        ),
        TrackedPosition(
            id = "tp_st_stemcell",
            level = "Startups",
            dateDiscovered = "2026-12-21",
            positionTitle = "Founding Scientist — 3D Stem Cell Scaffolds & Imaging",
            institution = "Deep-Tech Bio Spinout (Seed)",
            piOrLab = "R&D Founding Team",
            location = "London, UK",
            country = "United Kingdom",
            researchDomain = "Stem Cells, Hydrogels, Tissue Engineering, Imaging",
            sourcePlatform = "Wellfound",
            currency = "GBP", currencySymbol = "£",
            statedGrossSalary = "£58,000/yr (+ founding equity)",
            grossAnnualLocal = 58000.0, taxDeductionPct = 26.0,
            monthlyNetLocal = 3577.0, monthlyGrossInr = 569367.0, monthlyNetInr = 421332.0,
            matchingSkills = "MSCs, biomaterial scaffolds, confocal imaging, independent ownership",
            applicationDeadline = "Rolling",
            applicationLink = "https://wellfound.com/jobs?q=biotech",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/United_Kingdom/Bio_Spinout/Founding_RD",
        ),
    )

    private fun defaultFacultySeedPositions(): List<TrackedPosition> = listOf(
        TrackedPosition(
            id = "tp_fac_iitgn",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "Assistant Professor — Biological Engineering & Biomaterials",
            institution = "IIT Gandhinagar / IITs & IISERs (Rolling)",
            piOrLab = "Independent Faculty / PI Line",
            location = "Gandhinagar, India",
            country = "India",
            researchDomain = "DNA Nanotechnology, Biomaterials, Mechanobiology, 3D Tissue Culture",
            sourcePlatform = "IIT/IISER/IISc",
            currency = "INR", currencySymbol = "₹",
            statedGrossSalary = "₹16.5L/yr (7th CPC Level 12 + Startup ₹30–50L)",
            grossAnnualLocal = 1650000.0, taxDeductionPct = 16.0,
            monthlyNetLocal = 115500.0, monthlyGrossInr = 137500.0, monthlyNetInr = 115500.0,
            matchingSkills = "Independent research vision, DNA hydrogels, mechanobiology, BioAFM, teaching & mentoring",
            applicationDeadline = "Rolling",
            applicationLink = "https://iitgn.ac.in/careers/faculty",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/India/IIT_Gandhinagar/Faculty_Line",
        ),
        TrackedPosition(
            id = "tp_fac_ncbs",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "Reader / Junior Principal Investigator — Cell & Biophysics",
            institution = "NCBS / inStem / TIFR Bengaluru",
            piOrLab = "Independent Research Group Leader",
            location = "Bengaluru, India",
            country = "India",
            researchDomain = "Cellular Biophysics, Mechanotransduction, Super-Resolution Microscopy",
            sourcePlatform = "Nature Faculty",
            currency = "INR", currencySymbol = "₹",
            statedGrossSalary = "₹19.2L/yr (Core grant + startup + housing)",
            grossAnnualLocal = 1920000.0, taxDeductionPct = 18.0,
            monthlyNetLocal = 131200.0, monthlyGrossInr = 160000.0, monthlyNetInr = 131200.0,
            matchingSkills = "Cell-matrix mechanics, confocal/STED/Cryo-EM, quantitative biophysics, high-impact papers",
            applicationDeadline = "Rolling",
            applicationLink = "https://www.ncbs.res.in/jobportal/faculty",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/India/NCBS_TIFR/Junior_PI",
        ),
        TrackedPosition(
            id = "tp_fac_embl",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "EMBL Group Leader — Mechanobiology & Quantitative Imaging",
            institution = "EMBL Heidelberg / Barcelona",
            piOrLab = "Independent Group Leader (5+4 yr)",
            location = "Heidelberg, Germany",
            country = "Germany",
            researchDomain = "Mechanobiology, Tissue Engineering, Super-Resolution & Cryo-EM",
            sourcePlatform = "Nature Faculty",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€92,000/yr (Tax-exempt eq. + core lab budget)",
            grossAnnualLocal = 92000.0, taxDeductionPct = 15.0,
            monthlyNetLocal = 6517.0, monthlyGrossInr = 762833.0, monthlyNetInr = 648408.0,
            matchingSkills = "Independent program, ERC Starting Grant readiness, microscopy, cell/tissue biophysics",
            applicationDeadline = "2027-04-30",
            applicationLink = "https://www.embl.org/jobs/",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Germany/EMBL/Group_Leader",
        ),
        TrackedPosition(
            id = "tp_fac_mpg",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "Max Planck Research Group Leader (W2 Equivalent)",
            institution = "Max Planck Society (MPG)",
            piOrLab = "Independent MPRG Leader (6 yr)",
            location = "Munich, Germany",
            country = "Germany",
            researchDomain = "DNA Nanotechnology, Soft Matter Biophysics, Biomaterials",
            sourcePlatform = "Science Faculty",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€88,000/yr (W2 + €2M+ 6-yr startup package)",
            grossAnnualLocal = 88000.0, taxDeductionPct = 35.0,
            monthlyNetLocal = 4767.0, monthlyGrossInr = 729667.0, monthlyNetInr = 474283.0,
            matchingSkills = "Independent lab leadership, DNA origami/hydrogels, BioAFM, ERC-level track record",
            applicationDeadline = "2027-05-15",
            applicationLink = "https://www.mpg.de/mprg",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Germany/Max_Planck_Society/MPRG_Leader",
        ),
        TrackedPosition(
            id = "tp_fac_ethz",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "Assistant Professor (Tenure-Track) — Biomaterials & Biophysics",
            institution = "ETH Zurich / EPFL",
            piOrLab = "Tenure-Track Faculty Line",
            location = "Zurich, Switzerland",
            country = "Switzerland",
            researchDomain = "3D Biomaterials, Hydrogels, Organoids, Mechanobiology",
            sourcePlatform = "AcademicJobsOnline",
            currency = "CHF", currencySymbol = "CHF ",
            statedGrossSalary = "CHF 175,000/yr (+ major startup & PhD lines)",
            grossAnnualLocal = 175000.0, taxDeductionPct = 22.0,
            monthlyNetLocal = 11375.0, monthlyGrossInr = 1547292.0, monthlyNetInr = 1206888.0,
            matchingSkills = "Teaching portfolio, world-leading biomaterials/biophysics program, ERC/SNSF grant vision",
            applicationDeadline = "2027-03-31",
            applicationLink = "https://facultyaffairs.ethz.ch/en/",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Switzerland/ETH_Zurich/Tenure_Track_AP",
        ),
        TrackedPosition(
            id = "tp_fac_nus",
            level = "Faculty",
            dateDiscovered = "2026-12-21",
            positionTitle = "Assistant Professor (Tenure-Track) — Mechanobiology & Nano-Bio",
            institution = "NUS / Mechanobiology Institute (MBI)",
            piOrLab = "Tenure-Track Faculty / PI",
            location = "Singapore",
            country = "Singapore",
            researchDomain = "Mechanobiology, Cellular Biophysics, DNA Nanotech, Organoids",
            sourcePlatform = "HigherEdJobs",
            currency = "SGD", currencySymbol = "S$",
            statedGrossSalary = "S$165,000/yr (Low ~10% tax + strong startup)",
            grossAnnualLocal = 165000.0, taxDeductionPct = 10.5,
            monthlyNetLocal = 12306.0, monthlyGrossInr = 974875.0, monthlyNetInr = 872513.0,
            matchingSkills = "Independent research vision, teaching statement, high-impact pubs, NRF Fellowship readiness",
            applicationDeadline = "Rolling",
            applicationLink = "https://careers.nus.edu.sg/job-search/",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Gen Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Singapore/NUS_MBI/Faculty_AP",
        ),
    )

    private fun defaultSeedPositions(): List<TrackedPosition> = listOf(
        TrackedPosition(
            id = "tp_jungmann",
            level = "Postdoc",
            dateDiscovered = "2026-12-21",
            positionTitle = "Postdoctoral Fellow — DNA-PAINT & Super-Resolution",
            institution = "MPI of Biochemistry & LMU Munich",
            piOrLab = "Prof. Dr. Ralf Jungmann",
            location = "Munich, Germany",
            country = "Germany",
            researchDomain = "DNA Nanotechnology, Super-Resolution Microscopy",
            sourcePlatform = "Nature Careers",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€63,000/yr (TV-L E13)",
            grossAnnualLocal = 63000.0, taxDeductionPct = 34.0,
            monthlyNetLocal = 3465.0, monthlyGrossInr = 522375.0, monthlyNetInr = 344768.0,
            matchingSkills = "DNA origami, Airyscan 2, confocal imaging, quantitative image analysis",
            applicationDeadline = "2027-02-15",
            applicationLink = "https://www.jungmannlab.org",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Germany/MPI_of_Biochemistry_LMU_Munich/Prof_Ralf_Jungmann",
        ),
        TrackedPosition(
            id = "tp_chan_mbi",
            level = "Postdoc",
            dateDiscovered = "2026-12-21",
            positionTitle = "Postdoctoral Research Fellow — Mammalian Tissue Mechanics",
            institution = "Mechanobiology Institute (MBI), NUS",
            piOrLab = "Prof. Chii-Jou Chan",
            location = "Singapore",
            country = "Singapore",
            researchDomain = "Mechanobiology, 3D Cell Culture, Cellular Biophysics",
            sourcePlatform = "EURAXESS / Direct",
            currency = "SGD", currencySymbol = "S$",
            statedGrossSalary = "S$84,000/yr",
            grossAnnualLocal = 84000.0, taxDeductionPct = 7.5,
            monthlyNetLocal = 6475.0, monthlyGrossInr = 496300.0, monthlyNetInr = 459078.0,
            matchingSkills = "Mechanotransduction, confocal imaging, BioAFM, 3D organoid/scaffold culture",
            applicationDeadline = "Rolling",
            applicationLink = "https://www.mbi.nus.edu.sg/careers/research-fellows/",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Singapore/MBI_NUS/Prof_Chii_Jou_Chan",
        ),
        TrackedPosition(
            id = "tp_roca_ibec",
            level = "Postdoc",
            dateDiscovered = "2026-12-21",
            positionTitle = "Postdoc — Cellular & Molecular Mechanotransduction",
            institution = "IBEC Barcelona",
            piOrLab = "Prof. Pere Roca-Cusachs",
            location = "Barcelona, Spain",
            country = "Spain",
            researchDomain = "Mechanobiology, Cell-Matrix Interactions",
            sourcePlatform = "JobRxiv / IBEC",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€42,000/yr",
            grossAnnualLocal = 42000.0, taxDeductionPct = 22.0,
            monthlyNetLocal = 2730.0, monthlyGrossInr = 348250.0, monthlyNetInr = 271635.0,
            matchingSkills = "YAP/TAZ, focal adhesions, BioAFM, hydrogel stiffness tuning, confocal",
            applicationDeadline = "2027-01-22",
            applicationLink = "https://ibecbarcelona.eu/cellmolmech",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Spain/IBEC_Barcelona/Prof_Pere_Roca_Cusachs",
        ),
        TrackedPosition(
            id = "tp_mela_cam",
            level = "Postdoc",
            dateDiscovered = "2026-12-21",
            positionTitle = "Research Associate — DNA Nanostructures & BioAFM",
            institution = "University of Cambridge",
            piOrLab = "Dr. Ioanna Mela",
            location = "Cambridge, UK",
            country = "United Kingdom",
            researchDomain = "Structural DNA Nanotechnology, BioAFM, Correlative Imaging",
            sourcePlatform = "Nature Careers",
            currency = "GBP", currencySymbol = "£",
            statedGrossSalary = "£41,000/yr",
            grossAnnualLocal = 41000.0, taxDeductionPct = 23.0,
            monthlyNetLocal = 2631.0, monthlyGrossInr = 402483.0, monthlyNetInr = 309912.0,
            matchingSkills = "DNA origami, Bruker BioAFM, super-res microscopy, biomaterial scaffolds",
            applicationDeadline = "2027-03-10",
            applicationLink = "https://www.phar.cam.ac.uk",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/United_Kingdom/University_of_Cambridge/Dr_Ioanna_Mela",
        ),
        TrackedPosition(
            id = "tp_phd_embl",
            level = "PhD",
            dateDiscovered = "2026-12-21",
            positionTitle = "EMBL International PhD Fellow — Imaging & Biophysics",
            institution = "EMBL Heidelberg",
            piOrLab = "Dr. Alba Diz-Muñoz & Imaging Centre",
            location = "Heidelberg, Germany",
            country = "Germany",
            researchDomain = "Cellular Biophysics, Mechanobiology, Microscopy",
            sourcePlatform = "EURAXESS",
            currency = "EUR", currencySymbol = "€",
            statedGrossSalary = "€34,800/yr (Tax-exempt stipend)",
            grossAnnualLocal = 34800.0, taxDeductionPct = 15.5,
            monthlyNetLocal = 2450.0, monthlyGrossInr = 288550.0, monthlyNetInr = 243775.0,
            matchingSkills = "Confocal, Airyscan, quantitative imaging, cell culture, biophysics",
            applicationDeadline = "2027-04-07",
            applicationLink = "https://www.embl.org/about/info/embl-international-phd-programme/",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Germany/EMBL_Heidelberg/Dr_Alba_Diz_Munoz",
        ),
        TrackedPosition(
            id = "tp_msc_ethz",
            level = "Masters",
            dateDiscovered = "2026-12-21",
            positionTitle = "MSc Thesis / Research Intern — Macromolecular Hydrogels",
            institution = "ETH Zurich (D-MAVT)",
            piOrLab = "Prof. Dr. Mark W. Tibbitt",
            location = "Zurich, Switzerland",
            country = "Switzerland",
            researchDomain = "3D Biomaterial Scaffolds, Hydrogels, Organoids",
            sourcePlatform = "AcademicTransfer / ETH",
            currency = "CHF", currencySymbol = "CHF ",
            statedGrossSalary = "CHF 24,000/yr (stipend est.)",
            grossAnnualLocal = 24000.0, taxDeductionPct = 8.0,
            monthlyNetLocal = 1840.0, monthlyGrossInr = 212200.0, monthlyNetInr = 195224.0,
            matchingSkills = "Hydrogel synthesis, rheology, mammalian 3D cell culture",
            applicationDeadline = "2027-03-31",
            applicationLink = "https://mel.ethz.ch",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Switzerland/ETH_Zurich/Prof_Mark_Tibbitt",
        ),
        TrackedPosition(
            id = "tp_bsc_singa",
            level = "Bachelors",
            dateDiscovered = "2026-12-21",
            positionTitle = "Summer Research Intern (BSc/BTech) — Mechanobiology",
            institution = "NUS / A*STAR Singapore",
            piOrLab = "MBI & A*STAR Intern Groups",
            location = "Singapore",
            country = "Singapore",
            researchDomain = "Cell Biology, Microscopy, Biomaterials",
            sourcePlatform = "Owl Index / A*STAR",
            currency = "SGD", currencySymbol = "S$",
            statedGrossSalary = "S$14,400/yr (S$1,200/mo intern)",
            grossAnnualLocal = 14400.0, taxDeductionPct = 0.0,
            monthlyNetLocal = 1200.0, monthlyGrossInr = 85080.0, monthlyNetInr = 85080.0,
            matchingSkills = "Cell culture, fluorescence microscopy, data analysis, Python",
            applicationDeadline = "2027-02-28",
            applicationLink = "https://www.a-star.edu.sg/Scholarships",
            applicationStatus = "Discovered",
            coverLetterUrlOrPath = "Pending — tap Generate Cover Letter",
            driveFolderUrlOrPath = "Prospective_postdoc/Singapore/NUS_ASTAR/Intern_Groups",
        ),
    )

    // ---------- Display Settings (Theme, Font Scale, Language, Secondary Currency) ----------

    fun loadDisplaySettings(): DisplaySettings {
        val raw = prefs.getString("display_settings_json", null) ?: return DisplaySettings()
        return runCatching {
            val o = JSONObject(raw)
            DisplaySettings(
                themeMode = ThemeMode.entries.find { it.name == o.optString("themeMode") } ?: ThemeMode.DARK,
                fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f),
                language = AppLanguage.entries.find { it.name == o.optString("language") } ?: AppLanguage.EN,
                customLanguageCode = o.optString("customLanguageCode").takeIf { it.isNotBlank() && it != "null" },
                secondaryCurrency = o.optString("secondaryCurrency", "INR"),
            )
        }.getOrDefault(DisplaySettings())
    }

    fun saveDisplaySettings(ds: DisplaySettings) {
        val o = JSONObject().apply {
            put("themeMode", ds.themeMode.name)
            put("fontScale", ds.fontScale.toDouble())
            put("language", ds.language.name)
            put("customLanguageCode", ds.customLanguageCode ?: JSONObject.NULL)
            put("secondaryCurrency", ds.secondaryCurrency)
        }
        prefs.edit().putString("display_settings_json", o.toString()).apply()
    }

    // ---------- Custom User-Specific Language Packs ----------

    fun loadCustomLanguages(): List<CustomLanguagePack> {
        val raw = prefs.getString("custom_languages_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val code = o.optString("code").trim().lowercase()
                val name = o.optString("displayName").trim()
                if (code.isBlank() || name.isBlank()) return@mapNotNull null
                val tObj = o.optJSONObject("translations") ?: JSONObject()
                val tMap = mutableMapOf<String, String>()
                tObj.keys().forEach { k -> tMap[k] = tObj.optString(k) }
                CustomLanguagePack(
                    code = code,
                    displayName = name,
                    isRtl = o.optBoolean("isRtl", false),
                    source = o.optString("source", "Manual"),
                    translations = tMap,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomLanguages(packs: List<CustomLanguagePack>) {
        val arr = JSONArray()
        packs.forEach { p ->
            val tObj = JSONObject()
            p.translations.forEach { (k, v) -> tObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("code", p.code.trim().lowercase())
                    put("displayName", p.displayName.trim())
                    put("isRtl", p.isRtl)
                    put("source", p.source)
                    put("translations", tObj)
                },
            )
        }
        prefs.edit().putString("custom_languages_json", arr.toString()).apply()
        writeAutoBackupSnapshot()
    }

    // ---------- Offline Downloaded Resources Library ----------

    fun loadDownloadedResources(): List<DownloadedResource> {
        val raw = prefs.getString("downloaded_resources_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val path = o.optString("localPath")
                if (path.isBlank() || !File(path).exists()) return@mapNotNull null
                DownloadedResource(
                    id = o.optString("id"),
                    fileName = o.optString("fileName"),
                    localPath = path,
                    sourceUrl = o.optString("sourceUrl"),
                    contentType = o.optString("contentType", "File"),
                    detectedKind = o.optString("detectedKind", "Document"),
                    sizeBytes = o.optLong("sizeBytes", File(path).length()),
                    downloadedAt = o.optString("downloadedAt", ""),
                    previewSnippet = o.optString("previewSnippet", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloadedResources(items: List<DownloadedResource>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("fileName", r.fileName)
                    put("localPath", r.localPath)
                    put("sourceUrl", r.sourceUrl)
                    put("contentType", r.contentType)
                    put("detectedKind", r.detectedKind)
                    put("sizeBytes", r.sizeBytes)
                    put("downloadedAt", r.downloadedAt)
                    put("previewSnippet", r.previewSnippet)
                },
            )
        }
        prefs.edit().putString("downloaded_resources_json", arr.toString()).apply()
    }

    // ---------- Daily & Custom-Cue Auto-Sync Config & History ----------

    fun loadAutoSyncConfig(): AutoSyncConfig {
        val raw = prefs.getString("auto_sync_config_json", null) ?: return AutoSyncConfig()
        return runCatching {
            val o = JSONObject(raw)
            val freq = SyncFrequency.entries.find { it.name == o.optString("frequency") } ?: SyncFrequency.DAILY
            AutoSyncConfig(
                enabled = o.optBoolean("enabled", true),
                frequency = freq,
                preferredHour = o.optInt("preferredHour", 8),
                preferredMinute = o.optInt("preferredMinute", 0),
                wifiOnly = o.optBoolean("wifiOnly", false),
                syncOpenAccessFeeds = o.optBoolean("syncOpenAccessFeeds", true),
                syncLiveFxRates = o.optBoolean("syncLiveFxRates", true),
                syncConnectedHandles = o.optBoolean("syncConnectedHandles", true),
                syncOnAppOpenIfStale = o.optBoolean("syncOnAppOpenIfStale", true),
                notifyOnNewItems = o.optBoolean("notifyOnNewItems", true),
                notifyUrgentDaysThreshold = o.optInt("notifyUrgentDaysThreshold", 30),
                customKeywords = o.optString("customKeywords", ""),
                lastSyncEpochMs = o.optLong("lastSyncEpochMs", 0L),
                lastSyncTimestamp = o.optString("lastSyncTimestamp", "Never"),
                lastSyncSummary = o.optString("lastSyncSummary", "Tap Sync Now or wait for daily cue"),
                lastSyncItemCount = o.optInt("lastSyncItemCount", 0),
            )
        }.getOrDefault(AutoSyncConfig())
    }

    fun saveAutoSyncConfig(cfg: AutoSyncConfig) {
        val o = JSONObject().apply {
            put("enabled", cfg.enabled)
            put("frequency", cfg.frequency.name)
            put("preferredHour", cfg.preferredHour)
            put("preferredMinute", cfg.preferredMinute)
            put("wifiOnly", cfg.wifiOnly)
            put("syncOpenAccessFeeds", cfg.syncOpenAccessFeeds)
            put("syncLiveFxRates", cfg.syncLiveFxRates)
            put("syncConnectedHandles", cfg.syncConnectedHandles)
            put("syncOnAppOpenIfStale", cfg.syncOnAppOpenIfStale)
            put("notifyOnNewItems", cfg.notifyOnNewItems)
            put("notifyUrgentDaysThreshold", cfg.notifyUrgentDaysThreshold)
            put("customKeywords", cfg.customKeywords)
            put("lastSyncEpochMs", cfg.lastSyncEpochMs)
            put("lastSyncTimestamp", cfg.lastSyncTimestamp)
            put("lastSyncSummary", cfg.lastSyncSummary)
            put("lastSyncItemCount", cfg.lastSyncItemCount)
        }
        prefs.edit().putString("auto_sync_config_json", o.toString()).apply()
    }

    fun loadSyncRunLog(): List<SyncRunLogEntry> {
        val raw = prefs.getString("sync_run_log_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SyncRunLogEntry(
                    timestamp = o.optString("timestamp", ""),
                    trigger = o.optString("trigger", ""),
                    status = o.optString("status", "OK"),
                    itemsFound = o.optInt("itemsFound", 0),
                    fxUpdated = o.optInt("fxUpdated", 0),
                    detail = o.optString("detail", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendSyncRunLog(entry: SyncRunLogEntry): List<SyncRunLogEntry> {
        val next = (listOf(entry) + loadSyncRunLog()).take(20)
        val arr = JSONArray()
        next.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("trigger", e.trigger)
                    put("status", e.status)
                    put("itemsFound", e.itemsFound)
                    put("fxUpdated", e.fxUpdated)
                    put("detail", e.detail)
                },
            )
        }
        prefs.edit().putString("sync_run_log_json", arr.toString()).apply()
        return next
    }

    fun loadLatestSyncedItems(): List<DiscoveredOpportunity> {
        val raw = prefs.getString("latest_synced_items_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DiscoveredOpportunity(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    sourceName = o.optString("sourceName"),
                    sourceType = o.optString("sourceType"),
                    summary = o.optString("summary"),
                    url = o.optString("url"),
                    publishedDate = o.optString("publishedDate"),
                    matchedKeywords = o.optJSONArray("matchedKeywords")?.toStrings().orEmpty(),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLatestSyncedItems(items: List<DiscoveredOpportunity>) {
        val arr = JSONArray()
        items.take(40).forEach { itItem ->
            arr.put(
                JSONObject().apply {
                    put("id", itItem.id)
                    put("title", itItem.title)
                    put("sourceName", itItem.sourceName)
                    put("sourceType", itItem.sourceType)
                    put("summary", itItem.summary)
                    put("url", itItem.url)
                    put("publishedDate", itItem.publishedDate)
                    put("matchedKeywords", JSONArray(itItem.matchedKeywords))
                },
            )
        }
        prefs.edit().putString("latest_synced_items_json", arr.toString()).apply()
    }

    // ---------- FX Rate Tracker History ----------

    fun loadFxHistory(): List<FxHistoryEntry> {
        val raw = prefs.getString("fx_history_json", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val rObj = o.getJSONObject("ratesToInr")
                val rMap = mutableMapOf<String, Double>()
                rObj.keys().forEach { k -> rMap[k] = rObj.getDouble(k) }
                FxHistoryEntry(o.getString("timestamp"), o.getString("source"), rMap)
            }
        }.getOrDefault(emptyList())
    }

    fun appendFxHistory(entry: FxHistoryEntry) {
        val cur = (listOf(entry) + loadFxHistory()).take(10)
        val arr = JSONArray()
        cur.forEach { e ->
            val rObj = JSONObject()
            e.ratesToInr.forEach { (k, v) -> rObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("source", e.source)
                    put("ratesToInr", rObj)
                },
            )
        }
        prefs.edit().putString("fx_history_json", arr.toString()).apply()
    }

    // ---------- Device Storage Full Backup & Restore ----------

    fun exportFullBackupJson(): String {
        val root = JSONObject()
        root.put("backupVersion", 2)
        root.put("activeProfileId", loadActiveProfileId())
        val allMap = JSONObject()
        prefs.all.forEach { (k, v) ->
            when (v) {
                is String -> allMap.put(k, v)
                is Boolean -> allMap.put(k, v)
                is Int -> allMap.put(k, v)
                is Long -> allMap.put(k, v)
                is Float -> allMap.put(k, v.toDouble())
            }
        }
        root.put("prefs", allMap)
        return root.toString(2)
    }

    fun importFullBackupJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val map = root.getJSONObject("prefs")
        val ed = prefs.edit().clear()
        map.keys().forEach { k ->
            when (val v = map.get(k)) {
                is String -> ed.putString(k, v)
                is Boolean -> ed.putBoolean(k, v)
                is Int -> ed.putInt(k, v)
                is Long -> ed.putLong(k, v)
                is Double -> ed.putFloat(k, v.toFloat())
            }
        }
        ed.commit()
    }.getOrDefault(false)

    fun writeBackupToUri(uri: Uri): Boolean = runCatching {
        val json = exportFullBackupJson()
        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) } ?: return false
        writeAutoBackupSnapshot()
        true
    }.getOrDefault(false)

    fun restoreBackupFromUri(uri: Uri): Boolean = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return false
        importFullBackupJson(raw)
    }.getOrDefault(false)

    fun writeAutoBackupSnapshot() {
        runCatching {
            File(context.filesDir, "auto_backup_latest.json").writeText(exportFullBackupJson())
        }
    }

    fun restoreAutoBackupSnapshot(): Boolean = runCatching {
        val f = File(context.filesDir, "auto_backup_latest.json")
        if (!f.exists()) return false
        importFullBackupJson(f.readText())
    }.getOrDefault(false)

    fun autoBackupInfo(): String {
        val f = File(context.filesDir, "auto_backup_latest.json")
        return if (f.exists()) "Local snapshot: ${f.length() / 1024} KB (internal storage)" else "No snapshot yet — tap Save Backup"
    }

    private fun serializeProgram(p: FundingProgram): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("countryCode", p.countryCode)
        put("countryName", p.countryName)
        put("name", p.name)
        put("funder", p.funder)
        put("category", p.category)
        put("currency", p.currency)
        put("currencySymbol", p.currencySymbol)
        put("grossBasis", p.grossBasis)
        put("grossAnnualLocal", p.grossAnnualLocal)
        put("grossMonthlyLocal", p.grossMonthlyLocal)
        put("grossAnnualInr", p.grossAnnualInr)
        put("netMonthlyLocal", p.netMonthlyLocal)
        put("netAnnualLocal", p.netAnnualLocal)
        put("netMonthlyInr", p.netMonthlyInr)
        put("netAnnualInr", p.netAnnualInr)
        put("effectiveTaxPct", p.effectiveTaxPct)
        put("taxNote", p.taxNote)
        put("avgLivingCostLocalMo", p.avgLivingCostLocalMo)
        put("avgLivingCostInrMo", p.avgLivingCostInrMo)
        put("estSavingsMonthlyLocal", p.estSavingsMonthlyLocal)
        put("estSavingsMonthlyInr", p.estSavingsMonthlyInr)
        put("pppLcuPerIntl", p.pppLcuPerIntl)
        put("pppPriceRatioVsIndia", p.pppPriceRatioVsIndia)
        put("pppEquivIndiaInrMo", p.pppEquivIndiaInrMo)
        put("researchGrantAnnualLocal", p.researchGrantAnnualLocal)
        put("researchGrantAnnualInr", p.researchGrantAnnualInr)
        put("relocationAllowanceLocal", p.relocationAllowanceLocal)
        put("familyAllowanceMonthlyLocal", p.familyAllowanceMonthlyLocal)
        put("durationMonths", p.durationMonths)
        put("status", p.status)
        put("openDate", p.openDate ?: JSONObject.NULL)
        put("eoiDate", p.eoiDate ?: JSONObject.NULL)
        put("deadlineDate", p.deadlineDate ?: JSONObject.NULL)
        put("interviewDate", p.interviewDate ?: JSONObject.NULL)
        put("resultDate", p.resultDate ?: JSONObject.NULL)
        put("startDate", p.startDate ?: JSONObject.NULL)
        put("daysToDeadline", p.daysToDeadline ?: JSONObject.NULL)
        put("cycleNote", p.cycleNote)
        put("eligibilityIndian", p.eligibilityIndian)
        put("eligibilityNote", p.eligibilityNote)
        put("fitScore", p.fitScore)
        put("fitReasons", p.fitReasons)
        put("portable", p.portable)
        put("degreeLevel", p.degreeLevel)
        put("isCustom", p.isCustom)
        put("sourceOrigin", p.sourceOrigin)
        put("discoveredDate", p.discoveredDate)
        put("incorporatedDate", p.incorporatedDate)
        put("domainTags", JSONArray(p.domainTags))
        put("url", p.url)
        put("matchedLabs", p.matchedLabs)
        put("priority", p.priority)
        put("notes", p.notes)
    }

    private fun parseProgram(o: JSONObject): FundingProgram = FundingProgram(
        id = o.getString("id"),
        countryCode = o.getString("countryCode"),
        countryName = o.getString("countryName"),
        name = o.getString("name"),
        funder = o.getString("funder"),
        category = o.getString("category"),
        currency = o.getString("currency"),
        currencySymbol = o.getString("currencySymbol"),
        grossBasis = o.optString("grossBasis", "Employee Gross Salary / Stipend"),
        grossAnnualLocal = o.getDouble("grossAnnualLocal"),
        grossMonthlyLocal = o.getDouble("grossMonthlyLocal"),
        grossAnnualInr = o.getDouble("grossAnnualInr"),
        netMonthlyLocal = o.getDouble("netMonthlyLocal"),
        netAnnualLocal = o.getDouble("netAnnualLocal"),
        netMonthlyInr = o.getDouble("netMonthlyInr"),
        netAnnualInr = o.getDouble("netAnnualInr"),
        effectiveTaxPct = o.getDouble("effectiveTaxPct"),
        taxNote = o.getString("taxNote"),
        avgLivingCostLocalMo = o.getDouble("avgLivingCostLocalMo"),
        avgLivingCostInrMo = o.getDouble("avgLivingCostInrMo"),
        estSavingsMonthlyLocal = o.getDouble("estSavingsMonthlyLocal"),
        estSavingsMonthlyInr = o.getDouble("estSavingsMonthlyInr"),
        pppLcuPerIntl = o.getDouble("pppLcuPerIntl"),
        pppPriceRatioVsIndia = o.getDouble("pppPriceRatioVsIndia"),
        pppEquivIndiaInrMo = o.getDouble("pppEquivIndiaInrMo"),
        researchGrantAnnualLocal = o.getDouble("researchGrantAnnualLocal"),
        researchGrantAnnualInr = o.getDouble("researchGrantAnnualInr"),
        relocationAllowanceLocal = o.getDouble("relocationAllowanceLocal"),
        familyAllowanceMonthlyLocal = o.getDouble("familyAllowanceMonthlyLocal"),
        durationMonths = o.getInt("durationMonths"),
        status = o.getString("status"),
        openDate = if (o.isNull("openDate")) null else o.optString("openDate"),
        eoiDate = if (o.isNull("eoiDate")) null else o.optString("eoiDate"),
        deadlineDate = if (o.isNull("deadlineDate")) null else o.optString("deadlineDate"),
        interviewDate = if (o.isNull("interviewDate")) null else o.optString("interviewDate"),
        resultDate = if (o.isNull("resultDate")) null else o.optString("resultDate"),
        startDate = if (o.isNull("startDate")) null else o.optString("startDate"),
        daysToDeadline = if (o.isNull("daysToDeadline")) null else o.optInt("daysToDeadline"),
        cycleNote = o.getString("cycleNote"),
        eligibilityIndian = o.getString("eligibilityIndian"),
        eligibilityNote = o.getString("eligibilityNote"),
        fitScore = o.getInt("fitScore"),
        fitReasons = o.getString("fitReasons"),
        portable = o.getBoolean("portable"),
        degreeLevel = o.optString("degreeLevel", "Postdoc"),
        isCustom = true,
        sourceOrigin = o.optString("sourceOrigin", "Uploaded Source"),
        discoveredDate = o.optString("discoveredDate", java.time.LocalDate.now().toString()),
        incorporatedDate = o.optString("incorporatedDate", java.time.LocalDate.now().toString()),
        domainTags = o.optJSONArray("domainTags")?.toStrings().orEmpty(),
        url = o.getString("url"),
        matchedLabs = o.getString("matchedLabs"),
        priority = o.getString("priority"),
        notes = o.getString("notes"),
    )

    fun loadStorageScheduleConfig(): StorageScheduleConfig {
        val raw = prefs.getString("storage_schedule_config_v1", null) ?: return StorageScheduleConfig()
        return runCatching {
            val o = JSONObject(raw)
            StorageScheduleConfig(
                csvWeeklyEnabled = o.optBoolean("csvWeeklyEnabled", true),
                lastCsvUpdateEpochMs = o.optLong("lastCsvUpdateEpochMs", 0L),
                lastCsvTimestamp = o.optString("lastCsvTimestamp", "Never"),
                lastCsvRowCount = o.optInt("lastCsvRowCount", 0),
                lastCsvFilePath = o.optString("lastCsvFilePath", ""),
                lastCsvSizeBytes = o.optLong("lastCsvSizeBytes", 0L),
                excelDailyIstEnabled = o.optBoolean("excelDailyIstEnabled", true),
                lastExcelUpdateEpochMs = o.optLong("lastExcelUpdateEpochMs", 0L),
                lastExcelTimestampIst = o.optString("lastExcelTimestampIst", "Never"),
                lastExcelIstDateKey = o.optString("lastExcelIstDateKey", ""),
                lastExcelRowCount = o.optInt("lastExcelRowCount", 0),
                lastExcelFilePath = o.optString("lastExcelFilePath", ""),
                lastExcelSizeBytes = o.optLong("lastExcelSizeBytes", 0L),
            )
        }.getOrDefault(StorageScheduleConfig())
    }

    fun saveStorageScheduleConfig(cfg: StorageScheduleConfig) {
        val o = JSONObject().apply {
            put("csvWeeklyEnabled", cfg.csvWeeklyEnabled)
            put("lastCsvUpdateEpochMs", cfg.lastCsvUpdateEpochMs)
            put("lastCsvTimestamp", cfg.lastCsvTimestamp)
            put("lastCsvRowCount", cfg.lastCsvRowCount)
            put("lastCsvFilePath", cfg.lastCsvFilePath)
            put("lastCsvSizeBytes", cfg.lastCsvSizeBytes)
            put("excelDailyIstEnabled", cfg.excelDailyIstEnabled)
            put("lastExcelUpdateEpochMs", cfg.lastExcelUpdateEpochMs)
            put("lastExcelTimestampIst", cfg.lastExcelTimestampIst)
            put("lastExcelIstDateKey", cfg.lastExcelIstDateKey)
            put("lastExcelRowCount", cfg.lastExcelRowCount)
            put("lastExcelFilePath", cfg.lastExcelFilePath)
            put("lastExcelSizeBytes", cfg.lastExcelSizeBytes)
        }
        prefs.edit().putString("storage_schedule_config_v1", o.toString()).apply()
    }

    fun loadDatasheetLayout(profileId: String): DatasheetLayoutPrefs {
        val raw = prefs.getString(pKey(profileId, "datasheet_layout_v1"), null) ?: return DatasheetLayoutPrefs()
        return runCatching {
            val o = JSONObject(raw)
            DatasheetLayoutPrefs(
                columnOrder = o.optJSONArray("columnOrder")?.toStrings() ?: DatasheetColumn.defaultOrder(),
                rowOrder = o.optJSONArray("rowOrder")?.toStrings().orEmpty(),
            )
        }.getOrDefault(DatasheetLayoutPrefs())
    }

    fun saveDatasheetLayout(profileId: String, layout: DatasheetLayoutPrefs) {
        val o = JSONObject().apply {
            put("columnOrder", JSONArray(layout.columnOrder))
            put("rowOrder", JSONArray(layout.rowOrder))
        }
        prefs.edit().putString(pKey(profileId, "datasheet_layout_v1"), o.toString()).apply()
    }

    fun loadProgramIncorporatedDates(profileId: String): Map<String, String> {
        val raw = prefs.getString(pKey(profileId, "prog_incorporated_dates_v1"), null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val m = mutableMapOf<String, String>()
            o.keys().forEach { k -> m[k] = o.optString(k, "") }
            m.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    fun saveProgramIncorporatedDates(profileId: String, map: Map<String, String>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(pKey(profileId, "prog_incorporated_dates_v1"), o.toString()).apply()
    }

    fun loadCompareKeys(profileId: String): Set<String> =
        prefs.getStringSet(pKey(profileId, "compare_keys_v1"), emptySet())?.toSet().orEmpty()

    fun saveCompareKeys(profileId: String, keys: Set<String>) {
        prefs.edit().putStringSet(pKey(profileId, "compare_keys_v1"), keys.toSet()).apply()
    }

    private fun JSONArray.toStrings(): List<String> = (0 until length()).map { getString(it) }
}
