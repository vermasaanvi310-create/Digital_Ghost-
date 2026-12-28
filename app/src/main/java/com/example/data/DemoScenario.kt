package com.example.data

import com.example.model.ActionDifficulty
import com.example.model.ActionPriority
import com.example.model.CategoryScore
import com.example.model.DirectEvidenceItem
import com.example.model.EvidenceOrigin
import com.example.model.FootprintAssessment
import com.example.model.NodeCategory
import com.example.model.ProtectionAction
import com.example.model.RiskCombination
import com.example.model.ShadowEdge
import com.example.model.ShadowNode
import com.example.model.StrangerInference
import com.example.model.UnknownGapItem

object DemoScenario {
    const val PERSONA_NAME = "Maya Lin (Fictional Demo)"

    const val BEFORE_BIO =
        "Senior Product Designer @ Northbridge Health (Seattle HQ) · UW '19 · Dog mom to Pixel · maya.lin.design@northbridge-example.com"

    const val BEFORE_POSTS =
        "Post 1 (Mon 7:15 AM): Back at Cedar & Steam on Pine St for my pre-work oat latte before the 8 AM standup! Love starting every weekday here.\n" +
        "Post 2 (Tue 6:30 PM): Running my usual 5K loop around Green Lake East Dock with Pixel before heading home to Wallingford.\n" +
        "Post 3 (Thu): Speaking at Cascadia UX Summit — badge #4412! DM me if you want the deck, or text my work line (206) 555-0148."

    const val BEFORE_NOTES =
        "Public LinkedIn caption: Starting my 4th year on the Mobile Triage Team. Heading out for a solo trail trip Oct 12–16 while my partner Sam is visiting Portland."

    const val AFTER_BIO =
        "Product Designer · Healthcare UX & Accessibility · Contact via portfolio form"

    const val AFTER_POSTS =
        "Post 1: Great espresso before starting the week.\n" +
        "Post 2: Evening 5K complete — testing out new running shoes.\n" +
        "Post 3: Excited to share design systems slides later this week after the conference wraps up."

    const val AFTER_NOTES =
        "Public profile caption: Sharing occasional thoughts on accessible mobile interfaces."

    fun buildBeforeDemoAssessment(timestampMs: Long = System.currentTimeMillis() - 60_000L): FootprintAssessment {
        return FootprintAssessment(
            id = "demo_before_maya_lin",
            timestampMs = timestampMs,
            label = "Demo · Maya Lin (Initial)",
            overallScore = 78,
            executiveSummary = "DEMO DATA: Three seemingly ordinary public snippets belonging to fictional persona Maya Lin cross-reference to expose an identifiable employer, recurring weekday coffee & running schedule, neighborhood, phone number, and an upcoming solo travel window.",
            categories = listOf(
                CategoryScore(
                    key = "pii",
                    label = "PII & Identifiers",
                    score = 84,
                    explanation = "Full name, work email, phone number, and badge ID directly published."
                ),
                CategoryScore(
                    key = "location",
                    label = "Location Exposure",
                    score = 81,
                    explanation = "City, employer HQ, coffee shop street, running dock, and neighborhood disclosed."
                ),
                CategoryScore(
                    key = "behavior",
                    label = "Behavioral & Routine",
                    score = 86,
                    explanation = "Exact weekday morning/evening schedule plus upcoming unattended dates."
                ),
                CategoryScore(
                    key = "crossref",
                    label = "Cross-Reference Risk",
                    score = 76,
                    explanation = "Employer + Alma Mater + badge number allow rapid identity correlation."
                ),
                CategoryScore(
                    key = "sensitive",
                    label = "Sensitive / Relationship",
                    score = 62,
                    explanation = "Partner's name, absence dates, and solo travel status revealed publicly."
                )
            ),
            directEvidence = listOf(
                DirectEvidenceItem(
                    id = "ev1",
                    category = NodeCategory.PII,
                    value = "maya.lin.design@northbridge-example.com",
                    sourceSnippet = "Public bio",
                    riskNote = "Direct corporate email enables targeted phishing or impersonation."
                ),
                DirectEvidenceItem(
                    id = "ev2",
                    category = NodeCategory.PII,
                    value = "(206) 555-0148 & Badge #4412",
                    sourceSnippet = "Post 3 (Thu)",
                    riskNote = "Phone number and visible event identifier link online and offline profiles."
                ),
                DirectEvidenceItem(
                    id = "ev3",
                    category = NodeCategory.WORK_EDU,
                    value = "Northbridge Health · Mobile Triage Team · UW '19",
                    sourceSnippet = "Bio & caption",
                    riskNote = "Narrow role, employer, graduation year, and team name uniquely fingerprint identity."
                ),
                DirectEvidenceItem(
                    id = "ev4",
                    category = NodeCategory.LOCATION,
                    value = "Cedar & Steam on Pine St / Green Lake East Dock / Wallingford",
                    sourceSnippet = "Posts 1 & 2",
                    riskNote = "Multiple hyper-local anchors trace movement between home, café, and park."
                ),
                DirectEvidenceItem(
                    id = "ev5",
                    category = NodeCategory.ROUTINE,
                    value = "Weekdays 7:15 AM café · 8:00 AM standup · Tue 6:30 PM 5K",
                    sourceSnippet = "Posts 1 & 2",
                    riskNote = "Predictable recurring presence windows posted in real time."
                ),
                DirectEvidenceItem(
                    id = "ev6",
                    category = NodeCategory.RELATIONSHIP,
                    value = "Partner Sam · Solo trip Oct 12–16",
                    sourceSnippet = "Profile caption",
                    riskNote = "Reveals household travel overlap and empty-home window."
                )
            ),
            inferences = listOf(
                StrangerInference(
                    id = "inf1",
                    title = "Predictable Weekday Commute Corridor",
                    inference = "Maya likely commutes between Wallingford, Green Lake, and Pine St / Seattle HQ on weekday mornings around 7:15–8:00 AM.",
                    confidence = 82,
                    contributingEvidence = listOf(
                        "Cedar & Steam on Pine St (Mon 7:15 AM)",
                        "8 AM standup & Northbridge Health Seattle HQ",
                        "Heading home to Wallingford"
                    ),
                    whyPossible = "Combining a neighborhood name, a timestamped recurring café stop, and a morning meeting time narrows likely geographic movement.",
                    additionalInfoRequired = "Exact workplace building entrance or commute mode (not disclosed in submission)."
                ),
                StrangerInference(
                    id = "inf2",
                    title = "Approximate Age & Career Stage",
                    inference = "Maya is likely in her late 20s and has roughly 4–7 years of professional product design experience.",
                    confidence = 68,
                    contributingEvidence = listOf(
                        "UW '19 graduation tag",
                        "Senior Product Designer title",
                        "4th year on Mobile Triage Team"
                    ),
                    whyPossible = "Standard university graduation timelines paired with job seniority suggest a typical career range.",
                    additionalInfoRequired = "Confirmation of whether she attended university directly after high school (unknown)."
                ),
                StrangerInference(
                    id = "inf3",
                    title = "Unoccupied Residence Window (Oct 12–16)",
                    inference = "The Wallingford household may be unoccupied or less monitored while both Maya (solo trip) and Sam (Portland) are away.",
                    confidence = 74,
                    contributingEvidence = listOf(
                        "Heading home to Wallingford",
                        "Solo trail trip Oct 12–16",
                        "Partner Sam visiting Portland"
                    ),
                    whyPossible = "Two separate posts combine to disclose a general residential area and a synchronized absence.",
                    additionalInfoRequired = "Whether roommates, house-sitters, or security systems are present (unknown)."
                )
            ),
            unknowns = listOf(
                UnknownGapItem(
                    topic = "Exact home street address or apartment number",
                    reasonUnknown = "Only the broad neighborhood (Wallingford) appears in the submitted text."
                ),
                UnknownGapItem(
                    topic = "Passwords, financial accounts, or breach history",
                    reasonUnknown = "Digital Ghost does not inspect credentials, dark web dumps, or private records."
                ),
                UnknownGapItem(
                    topic = "Real-time GPS coordinates or device identifiers",
                    reasonUnknown = "No raw EXIF metadata or device telemetry was provided in this fictional sample."
                )
            ),
            riskCombinations = listOf(
                RiskCombination(
                    id = "rc1",
                    title = "Neighborhood + Synchronized Travel Dates",
                    severity = ActionPriority.CRITICAL,
                    elementsCombined = listOf("Wallingford home reference", "Solo trip Oct 12–16", "Partner visiting Portland"),
                    explanation = "Publicly announcing overlapping travel dates alongside a home neighborhood increases physical privacy risk.",
                    protectiveAdvice = "Share trip photos and travel recaps only after returning home, and avoid pairing neighborhoods with absence dates."
                ),
                RiskCombination(
                    id = "rc2",
                    title = "Public Workplace + Recurring Café/Run Routine",
                    severity = ActionPriority.HIGH,
                    elementsCombined = listOf("Northbridge Health HQ", "Mon 7:15 AM Pine St café", "Tue 6:30 PM Green Lake 5K"),
                    explanation = "Repeatedly tagging specific venues with exact times turns casual lifestyle updates into a predictable weekly schedule.",
                    protectiveAdvice = "Delay location-tagged posts by at least several hours and omit exact venue names and recurring clock times."
                ),
                RiskCombination(
                    id = "rc3",
                    title = "Direct Corporate Email + Role + Conference Badge",
                    severity = ActionPriority.HIGH,
                    elementsCombined = listOf("Work email", "Mobile Triage Team", "Summit badge #4412"),
                    explanation = "Specific internal team names paired with direct contact info make social-engineering emails appear highly credible.",
                    protectiveAdvice = "Replace public email/phone numbers with a moderated contact form or conference messaging channel."
                )
            ),
            nodes = listOf(
                ShadowNode("n_name", "Maya Lin", NodeCategory.PII, EvidenceOrigin.DIRECT, 100, "Bio", "Central identity anchor in fictional demo."),
                ShadowNode("n_email", "Work Email", NodeCategory.PII, EvidenceOrigin.DIRECT, 100, "maya.lin.design@...", "Directly posted contact vector."),
                ShadowNode("n_phone", "Phone & Badge", NodeCategory.PII, EvidenceOrigin.DIRECT, 95, "(206) 555-0148 · #4412", "Links public post to conference attendance."),
                ShadowNode("n_work", "Northbridge HQ", NodeCategory.WORK_EDU, EvidenceOrigin.DIRECT, 100, "Seattle HQ · Mobile Triage", "Employer + team identity disclosure."),
                ShadowNode("n_uw", "UW '19", NodeCategory.WORK_EDU, EvidenceOrigin.DIRECT, 95, "Bio graduation year", "Academic milestone enabling age estimation."),
                ShadowNode("n_cafe", "Pine St Café", NodeCategory.LOCATION, EvidenceOrigin.DIRECT, 98, "Cedar & Steam · 7:15 AM", "Specific recurring morning venue."),
                ShadowNode("n_park", "Green Lake 5K", NodeCategory.ROUTINE, EvidenceOrigin.DIRECT, 95, "Tue 6:30 PM East Dock", "Weekly exercise schedule & venue."),
                ShadowNode("n_home", "Wallingford", NodeCategory.LOCATION, EvidenceOrigin.DIRECT, 90, "Heading home...", "Broad residential neighborhood anchor."),
                ShadowNode("n_trip", "Oct 12–16 Trip", NodeCategory.SENSITIVE, EvidenceOrigin.DIRECT, 95, "Solo trip + Sam in Portland", "Overlapping absence dates."),
                ShadowNode("i_commute", "Commute Pattern", NodeCategory.INFERENCE, EvidenceOrigin.INFERRED, 82, "Inferred corridor", "Links café, standup, HQ, and neighborhood into a weekday loop."),
                ShadowNode("i_age", "Est. Late 20s", NodeCategory.INFERENCE, EvidenceOrigin.INFERRED, 68, "Inferred age band", "Derived from UW '19 + Senior title + 4th year note."),
                ShadowNode("i_absence", "Home-Empty Window", NodeCategory.INFERENCE, EvidenceOrigin.INFERRED, 74, "Inferred risk window", "Combines Wallingford + solo trip + partner travel.")
            ),
            edges = listOf(
                ShadowEdge("n_name", "n_email", "publishes", 100, false),
                ShadowEdge("n_name", "n_work", "employed at", 100, false),
                ShadowEdge("n_name", "n_uw", "graduated", 95, false),
                ShadowEdge("n_name", "n_phone", "shares", 95, false),
                ShadowEdge("n_name", "n_cafe", "visits Mondays", 90, false),
                ShadowEdge("n_name", "n_park", "runs Tuesdays", 90, false),
                ShadowEdge("n_park", "n_home", "returns to", 85, false),
                ShadowEdge("n_name", "n_trip", "announces", 95, false),
                ShadowEdge("n_cafe", "i_commute", "implies route", 82, true),
                ShadowEdge("n_work", "i_commute", "anchors end", 80, true),
                ShadowEdge("n_home", "i_commute", "anchors start", 78, true),
                ShadowEdge("n_uw", "i_age", "suggests range", 68, true),
                ShadowEdge("n_work", "i_age", "corroborates", 64, true),
                ShadowEdge("n_home", "i_absence", "exposes area", 74, true),
                ShadowEdge("n_trip", "i_absence", "creates window", 78, true)
            ),
            protectionActions = listOf(
                ProtectionAction(
                    id = "a1",
                    title = "Remove travel dates & partner travel from public captions",
                    description = "Post vacation stories only after returning. Keep household movements off public feeds.",
                    priority = ActionPriority.CRITICAL,
                    difficulty = ActionDifficulty.EASY,
                    estimatedReduction = 18,
                    categoryLabel = "Sensitive"
                ),
                ProtectionAction(
                    id = "a2",
                    title = "Strip direct email, phone number & badge ID",
                    description = "Switch to a contact form or gated conference DM channel to reduce spear-phishing surface.",
                    priority = ActionPriority.HIGH,
                    difficulty = ActionDifficulty.EASY,
                    estimatedReduction = 15,
                    categoryLabel = "PII"
                ),
                ProtectionAction(
                    id = "a3",
                    title = "Stop naming recurring cafés, docks & clock times",
                    description = "Avoid posting repeatable weekday locations in real time; share general updates without timestamps.",
                    priority = ActionPriority.HIGH,
                    difficulty = ActionDifficulty.EASY,
                    estimatedReduction = 12,
                    categoryLabel = "Routine"
                ),
                ProtectionAction(
                    id = "a4",
                    title = "Generalize employer team & graduation year in bio",
                    description = "Replace specific team names, HQ city, and grad year with broad domain focus.",
                    priority = ActionPriority.MEDIUM,
                    difficulty = ActionDifficulty.MODERATE,
                    estimatedReduction = 7,
                    categoryLabel = "Cross-Ref"
                ),
                ProtectionAction(
                    id = "a5",
                    title = "Audit social media audience & document metadata",
                    description = "Move neighborhood/pet/lifestyle posts to approved followers and strip EXIF GPS tags before uploading.",
                    priority = ActionPriority.MEDIUM,
                    difficulty = ActionDifficulty.MODERATE,
                    estimatedReduction = 5,
                    categoryLabel = "Location"
                )
            ),
            sourceText = "BIO:\n$BEFORE_BIO\n\nPOSTS:\n$BEFORE_POSTS\n\nNOTES:\n$BEFORE_NOTES",
            bioText = BEFORE_BIO,
            postsText = BEFORE_POSTS,
            isDemoData = true,
            modelUsed = "DEMO-SANDBOX"
        )
    }

    fun buildAfterDemoAssessment(timestampMs: Long = System.currentTimeMillis()): FootprintAssessment {
        return FootprintAssessment(
            id = "demo_after_maya_lin",
            timestampMs = timestampMs,
            label = "Demo · Maya Lin (Protected)",
            overallScore = 26,
            executiveSummary = "DEMO DATA (AFTER CLEANUP): Removing direct contact details, specific venues, recurring schedules, graduation year, neighborhood, and travel dates drastically reduces cross-referenceability. Only general professional role and hobby remain visible.",
            categories = listOf(
                CategoryScore(
                    key = "pii",
                    label = "PII & Identifiers",
                    score = 22,
                    explanation = "Direct email, phone number, and conference badge ID removed."
                ),
                CategoryScore(
                    key = "location",
                    label = "Location Exposure",
                    score = 18,
                    explanation = "No city, neighborhood, café, park, or HQ location disclosed."
                ),
                CategoryScore(
                    key = "behavior",
                    label = "Behavioral & Routine",
                    score = 28,
                    explanation = "General mentions of coffee and running remain without predictable times or venues."
                ),
                CategoryScore(
                    key = "crossref",
                    label = "Cross-Reference Risk",
                    score = 34,
                    explanation = "Design specialization plus conference attendance could still loosely link professional profiles."
                ),
                CategoryScore(
                    key = "sensitive",
                    label = "Sensitive / Relationship",
                    score = 14,
                    explanation = "Partner reference and travel absence dates completely removed."
                )
            ),
            directEvidence = listOf(
                DirectEvidenceItem(
                    id = "ev_after_1",
                    category = NodeCategory.WORK_EDU,
                    value = "Product Designer · Healthcare UX & Accessibility",
                    sourceSnippet = "Public bio",
                    riskNote = "Low risk professional specialization without employer or team name."
                ),
                DirectEvidenceItem(
                    id = "ev_after_2",
                    category = NodeCategory.ROUTINE,
                    value = "Occasional running & coffee mentions",
                    sourceSnippet = "Posts 1 & 2",
                    riskNote = "Broad lifestyle hobbies without venue names or clock times."
                )
            ),
            inferences = listOf(
                StrangerInference(
                    id = "inf_after_1",
                    title = "General Professional Field",
                    inference = "The author works in digital product design focusing on accessibility and healthcare software.",
                    confidence = 75,
                    contributingEvidence = listOf("Bio states Healthcare UX & Accessibility", "Mention of design systems slides"),
                    whyPossible = "Directly aligned with publicly stated professional focus.",
                    additionalInfoRequired = "Employer, city, and team remain undisclosed."
                )
            ),
            unknowns = listOf(
                UnknownGapItem(
                    topic = "City, neighborhood, or workplace address",
                    reasonUnknown = "All geographic anchors were removed during cleanup."
                ),
                UnknownGapItem(
                    topic = "Weekly schedule or travel dates",
                    reasonUnknown = "Timestamps, venues, and absence windows are no longer disclosed."
                ),
                UnknownGapItem(
                    topic = "Direct email, phone, or household members",
                    reasonUnknown = "Contact redirected to a portfolio form; personal relationships omitted."
                )
            ),
            riskCombinations = listOf(
                RiskCombination(
                    id = "rc_after_1",
                    title = "Conference Slides Mention",
                    severity = ActionPriority.LOW,
                    elementsCombined = listOf("Accessibility UX niche", "Design systems slides"),
                    explanation = "Sharing conference slides publicly may still correlate this account with a professional speaker profile if desired.",
                    protectiveAdvice = "Acceptable if intentional for career visibility; keep personal accounts separate if you prefer anonymity."
                )
            ),
            nodes = listOf(
                ShadowNode("n_role", "Product Designer", NodeCategory.WORK_EDU, EvidenceOrigin.DIRECT, 100, "Bio", "Broad career domain only."),
                ShadowNode("n_hobby", "Running Hobby", NodeCategory.ROUTINE, EvidenceOrigin.DIRECT, 80, "Evening 5K", "No venue, city, or day specified."),
                ShadowNode("n_conf", "Design Slides", NodeCategory.WORK_EDU, EvidenceOrigin.DIRECT, 70, "Conference wrap-up", "Delayed mention after event."),
                ShadowNode("i_niche", "UX Specialist", NodeCategory.INFERENCE, EvidenceOrigin.INFERRED, 75, "Public career signal", "Expected professional visibility only.")
            ),
            edges = listOf(
                ShadowEdge("n_role", "n_conf", "shares slides", 70, false),
                ShadowEdge("n_role", "i_niche", "indicates focus", 75, true),
                ShadowEdge("n_conf", "i_niche", "supports", 68, true)
            ),
            protectionActions = listOf(
                ProtectionAction(
                    id = "a_post_1",
                    title = "Keep personal & professional accounts separated",
                    description = "Maintain the current clean boundary so lifestyle updates cannot map back to work identity.",
                    priority = ActionPriority.LOW,
                    difficulty = ActionDifficulty.EASY,
                    estimatedReduction = 4,
                    categoryLabel = "Cross-Ref",
                    isCompleted = true
                )
            ),
            sourceText = "BIO:\n$AFTER_BIO\n\nPOSTS:\n$AFTER_POSTS\n\nNOTES:\n$AFTER_NOTES",
            bioText = AFTER_BIO,
            postsText = AFTER_POSTS,
            isDemoData = true,
            modelUsed = "DEMO-SANDBOX"
        )
    }
}
