package com.ankursingh.postdocfunding.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * RFC 5545 `.ics` (VCALENDAR) exporter for saved conferences, seminars, and backward-counted deadlines.
 * Always states explicit timezone info (or notes "Time zone: Not found on source" in DESCRIPTION).
 */
object IcsExporter {
    private val stampFmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")

    fun buildIcs(events: List<ConferenceEvent>): String {
        val dtStamp = LocalDateTime.now().format(stampFmt)
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//FellowLift//Conferences & Seminars//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")

        events.forEach { ev ->
            val hasStart = ev.startDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
            val tzNote = if (ev.timeZone != ConferenceEvent.NOT_FOUND) {
                "Time zone: ${ev.timeZone}"
            } else {
                "Time zone: Not found on source (all-day floating date — verify on Official Website)"
            }
            val baseDesc = buildString {
                append(ev.type)
                if (ev.organiser != ConferenceEvent.NOT_FOUND) append(" | Organiser: ${ev.organiser}")
                append("\\n").append(tzNote)
                append("\\nAbstract deadline: ${ev.abstractDeadline}")
                append("\\nRegistration deadline: ${ev.registrationDeadline}")
                append("\\nFees: ${ev.feesByCategory}")
                append("\\nTravel grants: ${ev.travelGrants}")
                if (ev.officialUrl.isNotBlank()) append("\\nOfficial URL: ${ev.officialUrl}")
                append("\\nSource: ${ev.sourceName} (Verified ${ev.lastVerifiedDate})")
            }

            if (hasStart) {
                val startCompact = ev.startDate.replace("-", "")
                val endIso = if (ev.endDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) ev.endDate else ev.startDate
                // DTEND for VALUE=DATE is exclusive per RFC 5545
                val endExclusive = LocalDate.parse(endIso).plusDays(1).toString().replace("-", "")
                sb.appendLine("BEGIN:VEVENT")
                sb.appendLine("UID:${ev.id}@fellowlift.app")
                sb.appendLine("DTSTAMP:$dtStamp")
                sb.appendLine("DTSTART;VALUE=DATE:$startCompact")
                sb.appendLine("DTEND;VALUE=DATE:$endExclusive")
                sb.appendLine("SUMMARY:${escIcs(ev.title)}")
                if (ev.location != ConferenceEvent.NOT_FOUND) sb.appendLine("LOCATION:${escIcs(ev.location)}")
                if (ev.officialUrl.startsWith("http")) sb.appendLine("URL:${ev.officialUrl}")
                sb.appendLine("DESCRIPTION:${escIcs(baseDesc)}")
                sb.appendLine("BEGIN:VALARM")
                sb.appendLine("TRIGGER:-P7D")
                sb.appendLine("ACTION:DISPLAY")
                sb.appendLine("DESCRIPTION:${escIcs("7 days until ${ev.title}")}")
                sb.appendLine("END:VALARM")
                sb.appendLine("END:VEVENT")
            }

            // Emit separate reminder event for Abstract Deadline if present
            if (ev.abstractDeadline.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                val d = ev.abstractDeadline.replace("-", "")
                val dEnd = LocalDate.parse(ev.abstractDeadline).plusDays(1).toString().replace("-", "")
                sb.appendLine("BEGIN:VEVENT")
                sb.appendLine("UID:${ev.id}_abstract@fellowlift.app")
                sb.appendLine("DTSTAMP:$dtStamp")
                sb.appendLine("DTSTART;VALUE=DATE:$d")
                sb.appendLine("DTEND;VALUE=DATE:$dEnd")
                sb.appendLine("SUMMARY:${escIcs("Abstract Deadline: ${ev.title}")}")
                sb.appendLine("DESCRIPTION:${escIcs(tzNote + if (ev.officialUrl.isNotBlank()) "\\nOfficial: ${ev.officialUrl}" else "")}")
                sb.appendLine("BEGIN:VALARM")
                sb.appendLine("TRIGGER:-P3D")
                sb.appendLine("ACTION:DISPLAY")
                sb.appendLine("DESCRIPTION:${escIcs("Abstract due in 3 days: ${ev.title}")}")
                sb.appendLine("END:VALARM")
                sb.appendLine("END:VEVENT")
            }
        }
        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun shareIcs(context: Context, fileName: String, events: List<ConferenceEvent>): Boolean = runCatching {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        file.writeText(buildIcs(events))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Export Conference Calendar (.ics)").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    private fun escIcs(s: String): String =
        s.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
            .replace("\r", "")
}
