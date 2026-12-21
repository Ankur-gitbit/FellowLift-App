package com.ankursingh.postdocfunding.util

import com.ankursingh.postdocfunding.data.ApplicationStage
import com.ankursingh.postdocfunding.data.FundingProgram

data class LadderStep(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val suggestedStage: ApplicationStage,
    val tip: String = "",
)

data class RequiredDocument(
    val id: String,
    val name: String,
    val formatNote: String,
    val mandatory: Boolean = true,
)

data class FellowshipPlaybook(
    val schemeLabel: String,
    val steps: List<LadderStep>,
    val documents: List<RequiredDocument>,
    val keyRuleNote: String,
)

/**
 * Generates tailored Multi-Step Application Ladders & Required Document Checklists
 * for every fellowship/funding scheme in FellowLift (Postdoc, PhD & Custom Uploads).
 */
object FellowshipPlaybookProvider {

    fun forProgram(p: FundingProgram): FellowshipPlaybook {
        val n = p.name.lowercase()
        val f = p.funder.lowercase()
        val c = p.countryCode.uppercase()

        return when {
            n.contains("embo") -> emboPlaybook(p)
            n.contains("msca") || f.contains("marie") -> mscaPlaybook(p)
            n.contains("hfsp") -> hfspPlaybook(p)
            n.contains("humboldt") || n.contains("avh") -> humboldtPlaybook(p)
            n.contains("jsps") -> jspsPlaybook(p)
            n.contains("faculty") || n.contains("group leader") || n.contains("erc starting") || n.contains("tenure") -> facultyPlaybook(p)
            n.contains("india alliance") || n.contains("ramalingaswami") || n.contains("n-pdf") || c == "IND" -> indiaReturnPlaybook(p)
            n.contains("jane coffin") || n.contains("jcc") || n.contains("lsrf") || n.contains("damon runyon") || n.contains("janelia") -> usPrivateFellowshipPlaybook(p)
            n.contains("wellcome") || n.contains("newton") || n.contains("royal society") || c == "GBR" -> ukPlaybook(p)
            n.contains("eth") || n.contains("epfl") || n.contains("snsf") || c == "CHE" -> swissPlaybook(p)
            c == "SGP" || n.contains("mbi") || n.contains("a*star") || n.contains("singa") -> singaporePlaybook(p)
            p.degreeLevel.equals("PhD", ignoreCase = true) -> genericPhdPlaybook(p)
            else -> genericPostdocPlaybook(p)
        }
    }

    private fun emboPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "EMBO Postdoctoral Fellowship Protocol",
        keyRuleNote = "Requires moving to a different country (mobility rule) & ≥1 first-author peer-reviewed paper (or preprint + publication progress). Host lab must accept within 2 weeks after the deadline!",
        steps = listOf(
            LadderStep("embo_1", 1, "Verify Eligibility & Mobility", "PhD ≤2 yrs at submission; move to an EMBC Member State; ≥1 first-author pub", ApplicationStage.NOT_STARTED, "Check exact date window relative to thesis defense."),
            LadderStep("embo_2", 2, "Secure Host PI & Lab", "Email target PI with tailored synergy pitch & confirm bench/space", ApplicationStage.CONTACTING_HOST, "Include microscopy / DNA nanotech / mechanobiology match."),
            LadderStep("embo_3", 3, "Register on EMBO Portal & Referees", "Add 3 referee emails early so automated links go out", ApplicationStage.CONTACTING_HOST, "At least 1 referee outside your PhD lab helps strongly."),
            LadderStep("embo_4", 4, "Draft 6-Page Research Proposal", "Clear aims, novelty vs PhD work, methods, contingency & timeline", ApplicationStage.DRAFTING, "Emphasize independence & training gain in host lab."),
            LadderStep("embo_5", 5, "Submit Online Application", "Upload PDFs before 14:00 CET cutoff (${p.deadlineDate ?: "check portal"})", ApplicationStage.SUBMITTED, "Do not wait until the final hour — portal traffic spikes."),
            LadderStep("embo_6", 6, "Confirm Host Acceptance Form", "Host PI must submit acceptance within 2 weeks post-deadline", ApplicationStage.SUBMITTED, "Send polite calendar reminder to your host PI."),
            LadderStep("embo_7", 7, "Interview / Committee Review", "Online panel interview if shortlisted (prepare crisp chalk-talk)", ApplicationStage.INTERVIEW),
            LadderStep("embo_8", 8, "Award Decision & Visa / Start", "Accept offer, start HR onboarding & host-country visa/permit", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_prop", "Research Proposal", "Max ~6 pages incl. figures & references (PDF)"),
            RequiredDocument("d_cv", "Academic CV + Publications List", "Include DOIs, preprints, awards & h-index/citations"),
            RequiredDocument("d_sum", "Lay / Project Summary & Career Plan", "Why this host lab advances your independent track"),
            RequiredDocument("d_refs", "3 Confidential Reference Letters", "Uploaded directly by referees via portal link"),
            RequiredDocument("d_host", "Host Supervisor Acceptance & Support", "Confirms project resources, mentoring & bench space"),
            RequiredDocument("d_phd", "PhD Degree / Thesis Submission Proof", "Certificate or official registrar letter with expected date"),
            RequiredDocument("d_mob", "Mobility & Publication Proof", "First-author paper PDF or journal acceptance/preprint", false),
        ),
    )

    private fun mscaPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "MSCA Postdoctoral Fellowship (Horizon Europe)",
        keyRuleNote = "Joint application with your Host Supervisor! Strict ≤8 yrs post-PhD rule and must NOT have lived in the host country >12 months in the past 3 years.",
        steps = listOf(
            LadderStep("msca_1", 1, "Confirm Mobility & ≤8 yr Rule", "Check host country residency (<12 mo in last 3 yrs)", ApplicationStage.NOT_STARTED),
            LadderStep("msca_2", 2, "Agree Project with Host + Admin", "Get Host EU Grant Office, PIC code & supervisor onboard", ApplicationStage.CONTACTING_HOST, "MSCA needs institutional admin sign-off well before deadline."),
            LadderStep("msca_3", 3, "Register on EU Funding & Tenders Portal", "Create proposal draft & link host organization PIC", ApplicationStage.CONTACTING_HOST),
            LadderStep("msca_4", 4, "Write Part B1 (10 Pages) & Part B2", "Excellence, Impact & Implementation + CV/Host capacity", ApplicationStage.DRAFTING, "Use official Horizon Europe MSCA template strictly!"),
            LadderStep("msca_5", 5, "Complete Ethics & Security Self-Check", "Address human cells/ethics/data management & GEP status", ApplicationStage.DRAFTING),
            LadderStep("msca_6", 6, "Submit Part A + B1 + B2 on Portal", "Validate PDF page limit (max 10 pp B1) & click Submit", ApplicationStage.SUBMITTED),
            LadderStep("msca_7", 7, "ESR Evaluation Results (~5 mo)", "Review Evaluation Summary Report (score threshold ~90–94%)", ApplicationStage.INTERVIEW),
            LadderStep("msca_8", 8, "Grant Agreement & Visa / Start", "Sign Grant Agreement Prep (GAP) + host work permit", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_b1", "Part B1: Main Proposal", "STRICT 10-page max (Excellence, Impact, Implementation)"),
            RequiredDocument("d_b2", "Part B2: CV & Capacity Info", "Standard MSCA researcher CV + host/supervisor track record"),
            RequiredDocument("d_parta", "Part A: Structured Online Forms", "Budget auto-calc, ethics table, keywords & abstract"),
            RequiredDocument("d_gep", "Host Gender Equality Plan (GEP)", "Confirmed by host institution grant office"),
            RequiredDocument("d_phd", "PhD Award / Defense Date Proof", "Official certificate or provisional completion letter"),
            RequiredDocument("d_loc", "Letter of Commitment (if Global/Secondment)", "Required for Global Fellowship / non-academic secondment", false),
        ),
    )

    private fun hfspPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "HFSP Postdoctoral Fellowship (2-Stage)",
        keyRuleNote = "Two-stage competitive process: Letter of Intent (LOI) in spring → invited Full Proposal in late summer. Must demonstrate a clear scientific shift from your PhD topic!",
        steps = listOf(
            LadderStep("hfsp_1", 1, "Design Discipline-Shift Concept", "Show bold transition into new frontier life-science direction", ApplicationStage.NOT_STARTED),
            LadderStep("hfsp_2", 2, "Confirm Host Lab & New Country", "Host PI must NOT be in your PhD or nationality country", ApplicationStage.CONTACTING_HOST),
            LadderStep("hfsp_3", 3, "Register & Submit Letter of Intent", "Short LOI summary + pub list + host endorsement", ApplicationStage.DRAFTING),
            LadderStep("hfsp_4", 4, "Receive Full Proposal Invitation", "Only top LOIs advance to Stage 2", ApplicationStage.INTERVIEW),
            LadderStep("hfsp_5", 5, "Draft & Submit Full Proposal", "Detailed project, training plan & 2–3 referee letters", ApplicationStage.SUBMITTED),
            LadderStep("hfsp_6", 6, "Decision & Fellowship Start", "Accept award & finalize relocation/visa (${p.countryName})", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_loi", "Letter of Intent (LOI)", "Concise frontier project pitch (Stage 1)"),
            RequiredDocument("d_full", "Full Research Proposal", "Extended aims, novelty & shift justification (Stage 2)"),
            RequiredDocument("d_pubs", "First-Author Publication Proof", "≥1 published/accepted lead-author paper in peer-reviewed journal"),
            RequiredDocument("d_refs", "2–3 Recommendation Letters", "From PhD advisor & independent referees"),
            RequiredDocument("d_host", "Host Supervisor Support Statement", "Confirms independence, lab resources & training plan"),
            RequiredDocument("d_phd", "PhD Date Verification", "Within 3 years of PhD defense at submission"),
        ),
    )

    private fun humboldtPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "Alexander von Humboldt (AvH) Fellowship",
        keyRuleNote = "Rolling submission! Independent researcher-authored proposal; strong publication record & supportive German host PI required.",
        steps = listOf(
            LadderStep("avh_1", 1, "Check PhD Window (≤4 yrs)", "Confirm eligibility & independent research concept", ApplicationStage.NOT_STARTED),
            LadderStep("avh_2", 2, "Secure German Host PI", "Obtain signed Host Statement + mentoring confirmation", ApplicationStage.CONTACTING_HOST),
            LadderStep("avh_3", 3, "Select 2–3 Key Publications", "Prepare PDFs of best peer-reviewed papers for review", ApplicationStage.DRAFTING),
            LadderStep("avh_4", 4, "Draft 5-Page Research Outline", "Independent proposal + milestones & German lab fit", ApplicationStage.DRAFTING),
            LadderStep("avh_5", 5, "Coordinate 2 Expert Reviews", "PhD advisor + independent specialist upload letters", ApplicationStage.SUBMITTED),
            LadderStep("avh_6", 6, "Submit Complete Portal Dossier", "Rolling committee meetings (Mar / Jul / Nov)", ApplicationStage.SUBMITTED),
            LadderStep("avh_7", 7, "Committee Result & Visa / Start", "Award letter + optional German language course + visa", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_out", "Research Outline", "Approx. 5 pages incl. bibliography (PDF)"),
            RequiredDocument("d_cv", "CV & Full Publications List", "Clear formatting, DOIs & highlights of key papers"),
            RequiredDocument("d_pdfs", "Key Publications (PDFs)", "2–3 strongest first-author manuscripts"),
            RequiredDocument("d_host", "Host Statement & Facilities Letter", "Official Humboldt template signed by German PI"),
            RequiredDocument("d_refs", "2 Confidential Expert Reviews", "Doctoral supervisor + independent researcher"),
            RequiredDocument("d_phd", "PhD Degree / Official Transcript", "With certified English/German translation if needed"),
            RequiredDocument("d_lang", "German / English Language Note", "English sufficient for science; optional German course", false),
        ),
    )

    private fun jspsPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "JSPS Postdoctoral Fellowship (Japan)",
        keyRuleNote = "CRITICAL: Your Japanese host researcher submits the application to JSPS on your behalf — internal university deadlines are 4–8 weeks earlier!",
        steps = listOf(
            LadderStep("jsps_1", 1, "Identify & Pitch Japanese Host PI", "Send CV, research fit & proposed theme to host lab", ApplicationStage.CONTACTING_HOST),
            LadderStep("jsps_2", 2, "Align with Internal Univ. Deadline", "Confirm JSPS window & host institution submission date", ApplicationStage.CONTACTING_HOST),
            LadderStep("jsps_3", 3, "Co-write JSPS Form 1 & Form 2", "Research plan, achievements & mutual Japan–India benefit", ApplicationStage.DRAFTING),
            LadderStep("jsps_4", 4, "Send Acceptance & Ref Letters", "Collect PhD cert + supervisor recommendation letter", ApplicationStage.SUBMITTED),
            LadderStep("jsps_5", 5, "Host Submits via JSPS e-System", "Confirm receipt PDF from Japanese host admin", ApplicationStage.SUBMITTED),
            LadderStep("jsps_6", 6, "Result, CoE & Visa Processing", "Certificate of Eligibility (CoE) → Japan Researcher Visa", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_form1", "JSPS Application Form (Host + Candidate)", "Official current-year JSPS template"),
            RequiredDocument("d_cv", "CV & Publications Summary", "Chronological academic & funding history"),
            RequiredDocument("d_plan", "Collaborative Research Plan", "Clear synergy between candidate & Japanese lab"),
            RequiredDocument("d_acc", "Letter of Acceptance", "Signed by Japanese host researcher"),
            RequiredDocument("d_rec", "Letter of Recommendation", "From PhD supervisor / senior referee"),
            RequiredDocument("d_phd", "PhD Certificate / Defense Proof", "Official university certificate"),
        ),
    )

    private fun facultyPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "Faculty / Independent Group Leader Track",
        keyRuleNote = "Negotiate startup budget, core facility access, PhD/postdoc lines, teaching ramp-up, and dual-career/relocation terms BEFORE signing!",
        steps = listOf(
            LadderStep("fac_1", 1, "Shortlist Dept. & Strategic Fit", "Verify core imaging/bio-nano facilities & collaborators", ApplicationStage.NOT_STARTED),
            LadderStep("fac_2", 2, "Draft Research Vision & Teaching Docs", "5-year independent aims, grant roadmap & proposed courses", ApplicationStage.DRAFTING),
            LadderStep("fac_3", 3, "Line Up 3–5 Senior Referees", "Alert PhD/postdoc mentors & external field leaders early", ApplicationStage.CONTACTING_HOST),
            LadderStep("fac_4", 4, "Submit Complete Faculty Dossier", "Upload CV, research/teaching statements, cover letter & PDFs", ApplicationStage.SUBMITTED),
            LadderStep("fac_5", 5, "Chalk-Talk, Seminar & Campus Visit", "Present 45-min job talk + chalk-talk + 1:1 faculty meetings", ApplicationStage.INTERVIEW),
            LadderStep("fac_6", 6, "Offer, Startup Package & Acceptance", "Negotiate lab space, startup grant, teaching load & start date", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_cl", "Cover Letter (Leadership & Fit)", "1–2 pages highlighting department synergy"),
            RequiredDocument("d_cv", "Full Academic CV", "Pubs, grants, mentoring, teaching & invited talks"),
            RequiredDocument("d_rs", "Research Statement (5-Yr Vision)", "3–5 pages: aims, equipment & funding plan"),
            RequiredDocument("d_ts", "Teaching Philosophy & Courses", "1–2 pages: UG/PG courses proposed"),
            RequiredDocument("d_refs", "3–5 Reference Letters", "Mentors + independent senior leaders"),
            RequiredDocument("d_pubs", "3–5 Key Publication PDFs", "With brief impact annotations"),
            RequiredDocument("d_div", "Mentoring / Leadership Statement", "Inclusive lab & supervision approach", false),
        ),
    )

    private fun indiaReturnPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "India Return / Re-Entry Fellowship",
        keyRuleNote = "Requires Host Institute Head & Mentor forwarding letters. Plan early for institutional ethics (IEC / IAEC / IBSC) & itemized 5-year budget.",
        steps = listOf(
            LadderStep("ind_1", 1, "Check Citizenship & PhD Window", "Verify India citizenship & post-PhD experience cap", ApplicationStage.NOT_STARTED),
            LadderStep("ind_2", 2, "Secure Host Institute & Mentor", "Confirm lab space, core microscopy & admin support", ApplicationStage.CONTACTING_HOST),
            LadderStep("ind_3", 3, "Draft Proposal & Budget Sheet", "Work packages, consumables, equipment & manpower", ApplicationStage.DRAFTING),
            LadderStep("ind_4", 4, "Obtain Forwarding & Endorsement", "Director/Dean forwarding letter + Mentor certificate", ApplicationStage.DRAFTING),
            LadderStep("ind_5", 5, "Submit Online Portal Application", "Verify all signatures & institutional seals", ApplicationStage.SUBMITTED),
            LadderStep("ind_6", 6, "Shortlist / Panel Interview", "Present 5-year independent vision & impact in India", ApplicationStage.INTERVIEW),
            LadderStep("ind_7", 7, "Ethics Clearances & Grant Release", "IEC/IBSC/IAEC approvals → start grant tranche", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_prop", "Detailed Research Proposal", "Objectives, methodology, timeline & deliverables"),
            RequiredDocument("d_bud", "Budget & Justification", "Consumables, equipment, travel & fellowship head"),
            RequiredDocument("d_cv", "Bio-sketch / CV & Publications", "PDF with DOIs, awards & fellowships"),
            RequiredDocument("d_end", "Host Institute Forwarding Letter", "On official letterhead signed by Head/Registrar"),
            RequiredDocument("d_men", "Mentor Consent / Host Support", "Confirms lab space & equipment access"),
            RequiredDocument("d_phd", "PhD Certificate & ID Proof", "Degree/provisional cert + Aadhaar/Passport"),
            RequiredDocument("d_eth", "Ethics Approvals (IEC/IAEC/IBSC)", "Required for human/animal/rDNA work", false),
        ),
    )

    private fun usPrivateFellowshipPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "US Biomedical Postdoctoral Fellowship",
        keyRuleNote = "Most US private foundations (JCC, LSRF, Damon Runyon) cap eligibility by post-PhD/postdoc months and require sponsor forms + 3–4 confidential letters.",
        steps = listOf(
            LadderStep("us_1", 1, "Verify Post-PhD Time Limit", "Check months allowed since PhD / joining US host lab", ApplicationStage.NOT_STARTED),
            LadderStep("us_2", 2, "Confirm US Host Sponsor & Visa", "Confirm J-1/H-1B sponsorship readiness with HR", ApplicationStage.CONTACTING_HOST),
            LadderStep("us_3", 3, "Register Referees Early", "Add 3–4 referee emails (PhD + sponsor + independent)", ApplicationStage.CONTACTING_HOST),
            LadderStep("us_4", 4, "Draft Project Narrative & Training", "2–5 page proposal + lay summary + career goal", ApplicationStage.DRAFTING),
            LadderStep("us_5", 5, "Collect Sponsor Form & Submit", "Ensure host PI signs & uploads mentoring plan", ApplicationStage.SUBMITTED),
            LadderStep("us_6", 6, "Review / Award & DS-2019 Visa", "Accept fellowship → complete J-1/H-1B visa interview", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_proj", "Research Proposal / Narrative", "Typically 3–5 pages + references"),
            RequiredDocument("d_lay", "Lay / Non-Technical Abstract", "250–500 words readable by non-specialists"),
            RequiredDocument("d_cv", "CV / NIH-style Biosketch", "Education, publications, awards & technical skills"),
            RequiredDocument("d_refs", "3–4 Reference Letters", "Incl. PhD mentor & current/prospective sponsor"),
            RequiredDocument("d_spon", "Host Sponsor Support & Facilities", "Mentoring plan, funding environment & space"),
            RequiredDocument("d_phd", "PhD Degree / Registrar Letter", "Exact defense/conferral date"),
            RequiredDocument("d_reprint", "Representative Publication PDFs", "Best 1–2 first-author papers", false),
        ),
    )

    private fun ukPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "UK Fellowship / Postdoctoral Grant",
        keyRuleNote = "Confirm UK host institutional approval, data/ethics plan & Skilled Worker / Global Talent Visa eligibility (+ check ATAS if applicable to subject area).",
        steps = listOf(
            LadderStep("uk_1", 1, "Confirm Scheme & Visa Track", "Check Global Talent / Skilled Worker sponsorship", ApplicationStage.NOT_STARTED),
            LadderStep("uk_2", 2, "Align UK Host Sponsor & Dept.", "Engage dept. research office for internal costing", ApplicationStage.CONTACTING_HOST),
            LadderStep("uk_3", 3, "Draft Case for Support & Summary", "Include novelty, impact, training & lay abstract", ApplicationStage.DRAFTING),
            LadderStep("uk_4", 4, "Submit via Portal (Flexi-Grant/TFS)", "Route through institutional approval before deadline", ApplicationStage.SUBMITTED),
            LadderStep("uk_5", 5, "Interview / Panel Stage", "Prepare crisp 5–10 min presentation & Q&A", ApplicationStage.INTERVIEW),
            LadderStep("uk_6", 6, "Offer, ATAS & UK Visa", "Complete CoS/endorsement → visa → start date", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_case", "Case for Support / Proposal", "Aims, methodology, impact & timeline"),
            RequiredDocument("d_cv", "Narrative CV / Résumé for Researchers", "R4RI format (UKRI/Wellcome) + outputs"),
            RequiredDocument("d_host", "Sponsor & Head of Dept. Statements", "Confirms space, mentoring & career support"),
            RequiredDocument("d_dmp", "Data Management / Ethics Plan", "Open-access data & ethics compliance"),
            RequiredDocument("d_refs", "Referee / Support Letters", "2–3 academic referees via portal"),
            RequiredDocument("d_phd", "PhD Proof & Passport", "Required for eligibility & visa setup"),
        ),
    )

    private fun swissPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "Swiss Research Fellowship (ETH / EPFL / CH)",
        keyRuleNote = "Verify exact institutional vs SNSF eligibility (e.g., some SNSF calls require a Swiss PhD!). High living costs — budget Zurich/Lausanne housing early.",
        steps = listOf(
            LadderStep("ch_1", 1, "Verify Eligibility Rule", "Check PhD origin/country rules on scheme page", ApplicationStage.NOT_STARTED),
            LadderStep("ch_2", 2, "Contact Swiss Host Professor", "Pitch specific project synergy & core facility fit", ApplicationStage.CONTACTING_HOST),
            LadderStep("ch_3", 3, "Draft Proposal & Career Statement", "Concise scientific plan, milestones & outputs", ApplicationStage.DRAFTING),
            LadderStep("ch_4", 4, "Collect Host & Referee Letters", "Upload official letters + PhD cert/transcripts", ApplicationStage.SUBMITTED),
            LadderStep("ch_5", 5, "Shortlist Interview & Seminar", "Present PhD work + proposed Swiss research plan", ApplicationStage.INTERVIEW),
            LadderStep("ch_6", 6, "Contract & Permit B/L Visa", "Sign HR contract → cantonal residence permit", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_prop", "Research Proposal", "2–5 pages with clear aims & references"),
            RequiredDocument("d_cv", "Academic CV + Publications", "Incl. conference talks & technical expertise"),
            RequiredDocument("d_refs", "2–3 Reference Letters", "PhD advisor + independent experts"),
            RequiredDocument("d_trans", "PhD Certificate & Transcripts", "PDF scans of official records"),
            RequiredDocument("d_host", "Host Letter of Support", "Signed by Swiss host PI/department"),
        ),
    )

    private fun singaporePlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "Singapore Fellowship / Research Fellow",
        keyRuleNote = "Singapore offers strong net pay & ~7–10% tax. Check Employment Pass (EP) COMPASS criteria & confirm housing support with HR.",
        steps = listOf(
            LadderStep("sg_1", 1, "Shortlist Host PI & Lab (MBI/A*STAR/NUS)", "Match skills to open or fellowship-backed projects", ApplicationStage.CONTACTING_HOST),
            LadderStep("sg_2", 2, "Send Cover Letter + CV + Pitch", "Tailored 1-page email with key papers", ApplicationStage.CONTACTING_HOST),
            LadderStep("sg_3", 3, "Submit Official Portal Dossier", "Research statement, CV & 3 referee contacts", ApplicationStage.SUBMITTED),
            LadderStep("sg_4", 4, "PI / Panel Zoom Interview", "Chalk-talk on PhD impact & proposed experiments", ApplicationStage.INTERVIEW),
            LadderStep("sg_5", 5, "Offer & Employment Pass (EP)", "Complete HR docs → IPA letter → move & start", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_cl", "Tailored Cover Letter", "1 page matching lab's active projects"),
            RequiredDocument("d_cv", "CV + Publication List", "Highlight first-author papers & imaging/lab skills"),
            RequiredDocument("d_rs", "Research Statement / Proposal", "2–3 pages summarizing past & proposed work"),
            RequiredDocument("d_refs", "3 Referee Contacts / Letters", "PhD advisor + collaborators"),
            RequiredDocument("d_phd", "PhD / Transcript Scans", "Required for EP verification (MOM)"),
        ),
    )

    private fun genericPhdPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "${p.countryName} PhD Fellowship Track",
        keyRuleNote = "Check English proficiency waivers (IELTS/TOEFL), degree equivalency, and supervisor pre-contact rules before the ${p.deadlineDate ?: "stated"} deadline.",
        steps = listOf(
            LadderStep("phd_1", 1, "Verify Degree & Language Rules", "Check BSc/MSc credits, GPA & IELTS/TOEFL waiver", ApplicationStage.NOT_STARTED),
            LadderStep("phd_2", 2, "Email Prospective Supervisor(s)", "Send concise interest note + CV + transcript", ApplicationStage.CONTACTING_HOST),
            LadderStep("phd_3", 3, "Draft SOP & Research Interest", "Tailor motivation to target lab & program", ApplicationStage.DRAFTING),
            LadderStep("phd_4", 4, "Request 2–3 Academic References", "Share deadline & CV with referees early", ApplicationStage.DRAFTING),
            LadderStep("phd_5", 5, "Submit Online Application", "Double-check PDFs & application fee waiver", ApplicationStage.SUBMITTED),
            LadderStep("phd_6", 6, "Admission Interview", "Discuss past thesis project & fundamentals", ApplicationStage.INTERVIEW),
            LadderStep("phd_7", 7, "Offer Acceptance & Student Visa", "Confirm funding letter → visa → enroll", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_sop", "Statement of Purpose / Motivation", "1–2 pages tailored to program & labs"),
            RequiredDocument("d_cv", "Academic CV", "Education, projects, pubs/posters & skills"),
            RequiredDocument("d_tr", "Official Transcripts & Degree Certs", "BSc & MSc marksheets (PDF)"),
            RequiredDocument("d_refs", "2–3 Academic Reference Letters", "From thesis advisor / professors"),
            RequiredDocument("d_eng", "English Test (IELTS/TOEFL/Waiver)", "Verify medium-of-instruction waiver", false),
            RequiredDocument("d_pass", "Passport Copy", "Valid ≥6–12 months past start date"),
        ),
    )

    private fun genericPostdocPlaybook(p: FundingProgram): FellowshipPlaybook = FellowshipPlaybook(
        schemeLabel = "${p.countryName} Postdoctoral Fellowship Track",
        keyRuleNote = "Confirm citizenship eligibility (${p.eligibilityIndian}) & exact call template on the official portal. Reach out to host PIs 6–10 weeks ahead of ${p.deadlineDate ?: "the deadline"}.",
        steps = listOf(
            LadderStep("gen_1", 1, "Confirm Eligibility & Deadline", "Check PhD window, citizenship & mobility rules", ApplicationStage.NOT_STARTED),
            LadderStep("gen_2", 2, "Contact & Confirm Host Lab", "Send tailored pitch + CV to target PI", ApplicationStage.CONTACTING_HOST),
            LadderStep("gen_3", 3, "Prepare Research Proposal", "Clear aims, novelty, methods & milestone timeline", ApplicationStage.DRAFTING),
            LadderStep("gen_4", 4, "Gather Host & Referee Letters", "Collect signed host endorsement + 2–3 ref letters", ApplicationStage.DRAFTING),
            LadderStep("gen_5", 5, "Submit Portal Application", "Verify all PDFs & submit before cutoff", ApplicationStage.SUBMITTED),
            LadderStep("gen_6", 6, "Review / Interview Stage", "Prepare 10-min research talk & Q&A", ApplicationStage.INTERVIEW),
            LadderStep("gen_7", 7, "Award Acceptance & Visa / Relocation", "Sign contract, apply for visa & start date", ApplicationStage.AWARDED),
        ),
        documents = listOf(
            RequiredDocument("d_prop", "Research Proposal", "3–6 pages following funder template"),
            RequiredDocument("d_cv", "Academic CV + Publications List", "Include DOIs, grants, awards & skills"),
            RequiredDocument("d_cl", "Cover Letter / Career Plan", "1 page explaining lab fit & independence goals"),
            RequiredDocument("d_host", "Host Supervisor Support Letter", "Confirms mentorship, space & core access"),
            RequiredDocument("d_refs", "2–3 Confidential Reference Letters", "PhD supervisor + independent referees"),
            RequiredDocument("d_phd", "PhD Degree / Thesis Proof", "Official certificate or registrar letter"),
            RequiredDocument("d_pass", "Passport / Visa Eligibility Docs", "Valid passport for host-country permit", false),
        ),
    )
}
