package com.ankursingh.postdocfunding.util

import android.net.Uri
import com.ankursingh.postdocfunding.data.LabGeoCoordinates
import com.ankursingh.postdocfunding.data.ResearchLab

/**
 * Shared contact, institute homepage, maps & academic discovery links for all 40 labs.
 */
object LabLinks {
    private val instituteUrls: Map<String, String> = mapOf(
        "lab-deu-goepfrich" to "https://www.zmbh.uni-heidelberg.de",
        "lab-deu-jungmann" to "https://www.biochem.mpg.de",
        "lab-deu-dizmunoz" to "https://www.embl.org",
        "lab-deu-ladoux" to "https://mpzpm.mpg.de",
        "lab-deu-liedl" to "https://www.lmu.de/en/",
        "lab-deu-heuer" to "https://www.tu-dortmund.de/en/",
        "lab-esp-roca" to "https://ibecbarcelona.eu",
        "lab-esp-trepat" to "https://ibecbarcelona.eu",
        "lab-fra-bellot" to "https://www.cbs.cnrs.fr",
        "lab-fra-piel" to "https://institut-curie.org",
        "lab-che-mueller" to "https://ethz.ch/en.html",
        "lab-che-tibbitt" to "https://ethz.ch/en.html",
        "lab-che-mayer" to "https://www.unifr.ch/home/en/",
        "lab-swe-hogberg" to "https://ki.se/en",
        "lab-swe-helleday" to "https://ki.se/en",
        "lab-gbr-paluch" to "https://www.cam.ac.uk",
        "lab-gbr-mela" to "https://www.cam.ac.uk",
        "lab-gbr-stevens" to "https://www.ox.ac.uk",
        "lab-gbr-hoogenboom" to "https://www.ucl.ac.uk",
        "lab-nld-koenderink" to "https://www.tudelft.nl/en/",
        "lab-bel-gabriele" to "https://web.umons.ac.be/en/",
        "lab-dnk-gothelf" to "https://international.au.dk",
        "lab-dnk-bric" to "https://www.ku.dk/english/",
        "lab-usa-bhatia" to "https://web.mit.edu",
        "lab-usa-varghese" to "https://duke.edu",
        "lab-usa-tanner" to "https://www.cancer.gov",
        "lab-usa-wang" to "https://illinois.edu",
        "lab-usa-yin" to "https://www.harvard.edu",
        "lab-usa-janelia" to "https://www.hhmi.org",
        "lab-sgp-chan" to "https://nus.edu.sg",
        "lab-sgp-astar" to "https://www.a-star.edu.sg",
        "lab-jpn-nanolsi" to "https://www.kanazawa-u.ac.jp/e/",
        "lab-jpn-cira" to "https://www.kyoto-u.ac.jp/en",
        "lab-can-ubc" to "https://www.ubc.ca",
        "lab-aus-uq" to "https://www.uq.edu.au",
        "lab-nor-ntnu" to "https://www.ntnu.edu",
        "lab-ita-ifom" to "https://www.ifom.eu/en/",
        "lab-isr-weizmann" to "https://www.weizmann.ac.il/pages/",
        "lab-hkg-hku" to "https://www.hku.hk",
        "lab-ind-ncbs" to "https://www.ncbs.res.in",
    )

    private fun cleanPiName(lab: ResearchLab): String =
        lab.piName
            .replace(Regex("Prof\\.\\s*Dr\\.\\s*|Prof\\.\\s*|Dr\\.\\s*", RegexOption.IGNORE_CASE), "")
            .substringBefore("/")
            .trim()
            .ifBlank { lab.name }

    fun instituteUrl(lab: ResearchLab): String = instituteUrls[lab.id] ?: lab.websiteUrl

    fun googleMapsUrl(lab: ResearchLab): String {
        val pt = LabGeoCoordinates.forLab(lab)
        return "https://maps.google.com/?q=${pt.lat},${pt.lon}"
    }

    fun googleScholarUrl(lab: ResearchLab): String =
        "https://scholar.google.com/scholar?q=${Uri.encode("${cleanPiName(lab)} ${lab.institution}")}"

    fun pubmedUrl(lab: ResearchLab): String =
        "https://pubmed.ncbi.nlm.nih.gov/?term=${Uri.encode(cleanPiName(lab))}"

    fun orcidUrl(lab: ResearchLab): String =
        "https://orcid.org/orcid-search/search?searchQuery=${Uri.encode(cleanPiName(lab))}"

    fun openAlexUrl(lab: ResearchLab): String =
        "https://openalex.org/authors?page=1&filter=display_name.search:${Uri.encode(cleanPiName(lab))}"

    fun linkedInUrl(lab: ResearchLab): String =
        "https://www.linkedin.com/search/results/people/?keywords=${Uri.encode("${cleanPiName(lab)} ${lab.institution}")}"

    fun xSearchUrl(lab: ResearchLab): String =
        "https://x.com/search?q=${Uri.encode(cleanPiName(lab))}"
}
