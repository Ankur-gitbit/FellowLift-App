package com.ankursingh.postdocfunding.data

import android.content.Context
import com.ankursingh.postdocfunding.util.CvParser
import org.json.JSONArray
import java.util.Locale

object LabsRepository {
    fun loadLabs(context: Context): List<ResearchLab> {
        val raw = context.assets.open("labs_directory.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ResearchLab(
                id = o.getString("id"),
                name = o.getString("name"),
                piName = o.getString("piName"),
                institution = o.getString("institution"),
                city = o.getString("city"),
                countryCode = o.getString("countryCode"),
                email = o.getString("email"),
                websiteUrl = o.getString("websiteUrl"),
                domains = o.optJSONArray("domains")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
                skills = o.optJSONArray("skills")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(),
                openStatus = o.getString("openStatus"),
                highlights = o.getString("highlights"),
            )
        }
    }

    fun matchLabs(
        labs: List<ResearchLab>,
        profile: UserProfile,
        countryCode: String? = null,
        openOnly: Boolean = false,
        query: String = "",
    ): List<LabMatchResult> {
        val q = query.trim().lowercase(Locale.US)
        val userDomains = profile.interests.map { it.lowercase(Locale.US) }.toSet()
        val userSkills = profile.skills.map { it.lowercase(Locale.US) }.toSet()
        val noteTokens = (profile.keywords + profile.customInterestNote.split(Regex("[^A-Za-z0-9-]+")))
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 4 }
            .distinct()

        return labs
            .filter { lab ->
                val matchCountry = countryCode.isNullOrBlank() || countryCode == "ALL" || lab.countryCode == countryCode
                val matchOpen = !openOnly || lab.openStatus.contains("Open", ignoreCase = true)
                val hay = "${lab.name} ${lab.piName} ${lab.institution} ${lab.city} ${lab.highlights} ${lab.domains.joinToString(" ")} ${lab.skills.joinToString(" ")}".lowercase(Locale.US)
                val matchQ = q.isEmpty() || hay.contains(q)
                matchCountry && matchOpen && matchQ
            }
            .map { lab ->
                val dMatches = lab.domains.filter { it.lowercase(Locale.US) in userDomains }
                val sMatches = lab.skills.filter { it.lowercase(Locale.US) in userSkills }
                val hay = "${lab.name} ${lab.highlights} ${lab.domains.joinToString(" ")} ${lab.skills.joinToString(" ")}".lowercase(Locale.US)
                val kwMatches = noteTokens.count { hay.contains(it) }

                val openBonus = if (lab.openStatus.contains("Open", ignoreCase = true)) 7 else 2
                val pubBonus = if (profile.publicationsCount >= 6) 4 else 1
                val raw = 46 + (dMatches.size * 11) + (sMatches.size * 7) + (kwMatches.coerceAtMost(6) * 2) + openBonus + pubBonus

                val reasons = buildList {
                    if (dMatches.isNotEmpty()) add("Interest: ${dMatches.take(2).joinToString(", ")}")
                    if (sMatches.isNotEmpty()) add("Skill: ${sMatches.take(2).joinToString(", ")}")
                    if (lab.openStatus.contains("Open", ignoreCase = true)) add(lab.openStatus)
                    else add("Cold pitch welcome")
                }
                LabMatchResult(
                    lab = lab,
                    score = raw.coerceIn(38, 99),
                    reasons = reasons,
                )
            }
            .sortedByDescending { it.score }
    }
}
