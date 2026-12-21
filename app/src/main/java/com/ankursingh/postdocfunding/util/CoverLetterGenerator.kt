package com.ankursingh.postdocfunding.util

import android.content.Context
import com.ankursingh.postdocfunding.data.TrackedPosition
import com.ankursingh.postdocfunding.data.UserProfile
import java.io.File
import java.time.LocalDate

/**
 * Generates tailored Cover Letters & archives them in the exact nested folder hierarchy:
 *   Prospective_postdoc / [Country] / [University] / [PI_Name] / [PI_Name]_Cover_Letter.txt
 * Works dynamically for Ankur Singh AND any other user profile!
 */
object CoverLetterGenerator {
    private fun sanitize(s: String): String =
        s.replace(Regex("[^A-Za-z0-9_.-]+"), "_").trim('_').take(52).ifBlank { "Lab" }

    fun ensureLabFolder(context: Context, country: String, university: String, piName: String): File {
        val dir = File(
            context.filesDir,
            "${TrackedPosition.ROOT_FOLDER_NAME}/${sanitize(country)}/${sanitize(university)}/${sanitize(piName)}",
        )
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateCoverLetter(
        context: Context,
        profile: UserProfile,
        pos: TrackedPosition,
    ): Pair<File, File> {
        val folder = ensureLabFolder(context, pos.country, pos.institution, pos.piOrLab)
        val letterFile = File(folder, "${sanitize(pos.piOrLab)}_Cover_Letter.txt")

        val skillsLine = profile.skills.ifEmpty { listOf("experimental research", "quantitative analysis") }.joinToString(", ")
        val interestsLine = profile.interests.ifEmpty { listOf(pos.researchDomain) }.joinToString(", ")
        val pubLine = if (profile.publicationsCount > 0) {
            "I bring a strong publication record (${profile.publicationsCount}+ publications/preprints)"
        } else {
            "I bring strong hands-on research training and motivation"
        }

        val body = buildString {
            appendLine(profile.name)
            if (profile.email.isNotBlank()) appendLine(profile.email)
            if (profile.handles.orcid.isNotBlank()) appendLine("ORCID: https://orcid.org/${profile.handles.orcid}")
            if (profile.handles.googleScholarId.isNotBlank()) appendLine("Google Scholar: https://scholar.google.com/citations?user=${profile.handles.googleScholarId}")
            if (profile.handles.personalWebsite.isNotBlank()) appendLine(profile.handles.personalWebsite)
            appendLine()
            appendLine("Date: ${LocalDate.now()}")
            appendLine("To: ${pos.piOrLab}")
            appendLine("${pos.institution} (${pos.location})")
            appendLine()
            appendLine("Subject: Application for ${pos.positionTitle} (${pos.level})")
            appendLine()
            appendLine("Dear ${pos.piOrLab},")
            appendLine()
            appendLine(
                "I am writing to express my strong interest in joining your research group at ${pos.institution} " +
                    "for the ${pos.positionTitle} opportunity (${pos.sourcePlatform}). " +
                    "Your focus on ${pos.researchDomain} aligns closely with my background in $interestsLine.",
            )
            appendLine()
            if (profile.cvSnippet.isNotBlank()) {
                appendLine("Research Background:")
                appendLine(profile.cvSnippet)
                appendLine()
            }
            appendLine(
                "$pubLine and hands-on technical proficiency in $skillsLine. " +
                    "Specifically, I can contribute immediately to your group's goals through expertise matching: ${pos.matchingSkills}.",
            )
            appendLine()
            if (profile.customInterestNote.isNotBlank()) {
                appendLine("Proposed Synergy: ${profile.customInterestNote}")
                appendLine()
            }
            appendLine(
                "I would welcome the opportunity to discuss how my skills and independent drive can support ongoing " +
                    "and fellowship-backed projects in your laboratory (target listing: ${pos.applicationLink}). " +
                    "Thank you for your time and consideration.",
            )
            appendLine()
            appendLine("Sincerely,")
            appendLine(profile.name)
            appendLine("Citizenship: ${profile.citizenship}")
        }

        letterFile.writeText(body)
        return letterFile to folder
    }

    /** Generates exact Sheet1!A2:R CSV for Google Sheets ("Postdoctoral Positions Tracker") */
    fun buildSheet1AtoRCsv(positions: List<TrackedPosition>, includeHeader: Boolean = true): String {
        fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
        val sb = StringBuilder()
        if (includeHeader) {
            sb.appendLine(
                "Date Discovered,Position Title,Institution / University,PI / Laboratory Group,Location," +
                    "Research Domain,Source Platform,Stated Gross Salary,Tax/Deductions %,Monthly Net Local," +
                    "Monthly Gross INR,Monthly Net INR,Required/Matching Skills,Application Deadline," +
                    "Application Link,Application Status,Generated Cover Letter URL,Drive Folder URL",
            )
        }
        positions.forEach { p ->
            sb.appendLine(
                listOf(
                    esc(p.dateDiscovered),
                    esc(p.positionTitle),
                    esc(p.institution),
                    esc(p.piOrLab),
                    esc(p.location),
                    esc(p.researchDomain),
                    esc(p.sourcePlatform),
                    esc(p.statedGrossSalary),
                    "${p.taxDeductionPct}%",
                    Formatters.formatLocal(p.currencySymbol, p.monthlyNetLocal),
                    Formatters.formatInrExact(p.monthlyGrossInr),
                    Formatters.formatInrExact(p.monthlyNetInr),
                    esc(p.matchingSkills),
                    esc(p.applicationDeadline),
                    esc(p.applicationLink),
                    esc(p.applicationStatus),
                    esc(p.coverLetterUrlOrPath),
                    esc(p.driveFolderUrlOrPath),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }

    /** Generates exact tab-separated rows for instant copy→paste directly into Google Sheets Sheet1!A2:R */
    fun buildSheet1AtoRTsv(positions: List<TrackedPosition>): String =
        positions.joinToString("\n") { p ->
            listOf(
                p.dateDiscovered, p.positionTitle, p.institution, p.piOrLab, p.location,
                p.researchDomain, p.sourcePlatform, p.statedGrossSalary, "${p.taxDeductionPct}%",
                Formatters.formatLocal(p.currencySymbol, p.monthlyNetLocal),
                Formatters.formatInrExact(p.monthlyGrossInr),
                Formatters.formatInrExact(p.monthlyNetInr),
                p.matchingSkills, p.applicationDeadline, p.applicationLink, p.applicationStatus,
                p.coverLetterUrlOrPath, p.driveFolderUrlOrPath,
            ).joinToString("\t") { it.replace("\t", " ").replace("\n", " ") }
        }

    fun buildDailyChatSummary(positions: List<TrackedPosition>, profile: UserProfile): String {
        val sb = StringBuilder()
        sb.appendLine("📋 Daily Opportunities Summary — ${profile.name} (${LocalDate.now()})")
        sb.appendLine("Total tracked: ${positions.size} | Complete A–R: ${positions.count { it.isComplete18of18() }}/${positions.size}")
        sb.appendLine("Master Sheet: ${TrackedPosition.MASTER_SHEET_URL}")
        sb.appendLine()
        positions.forEachIndexed { i, p ->
            sb.appendLine("${i + 1}. [${p.level}] ${p.positionTitle} — ${p.institution} (${p.piOrLab})")
            sb.appendLine("   • Gross: ${Formatters.formatInrExact(p.monthlyGrossInr)}/mo | Est. Net: ${Formatters.formatInrExact(p.monthlyNetInr)}/mo (Tax ${p.taxDeductionPct}%)")
            sb.appendLine("   • Deadline: ${p.applicationDeadline} | Status: ${p.applicationStatus}")
            sb.appendLine("   • Link: ${p.applicationLink}")
            sb.appendLine("   • Cover Letter: ${p.coverLetterUrlOrPath}")
            sb.appendLine("   • Folder: ${p.driveFolderUrlOrPath}")
        }
        return sb.toString()
    }
}
