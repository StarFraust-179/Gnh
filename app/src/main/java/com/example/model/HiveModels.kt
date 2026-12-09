package com.example.model

enum class HiveTab(val title: String) {
    HIVE("Hive"),
    DROP_ZONE("Drop Zone"),
    MORALS_PACE("Morals & Pace"),
    AUDIT("Audit")
}

enum class HiveMode(val label: String, val shortHelp: String) {
    STANDALONE(
        label = "Standalone Phone Hive",
        shortHelp = "Runs independently on this phone with local storage."
    ),
    SCOUT_SYNC(
        label = "Scout Worker Sync",
        shortHelp = "Stages drops & URL registry for desktop coordinator sync."
    )
}

enum class TargetKind(val label: String, val hintPrefix: String) {
    ANY("All Types", "subject, item, file, or video"),
    SUBJECT("Subject", "topic, concept, or research subject"),
    ITEM("Item", "product, hardware, part, or dataset"),
    FILE("File / Doc", "PDF, manual, dataset, or archive file"),
    VIDEO("Video", "lecture, footage, clip, or documentary")
}

enum class StrainProfile(
    val label: String,
    val description: String,
    val minDelayMs: Long,
    val maxDelayMs: Long,
    val defaultProbes: Int
) {
    QUIET(
        label = "Quiet",
        description = "Battery & heat saver with longer polite delays (4.0s - 7.0s).",
        minDelayMs = 4000L,
        maxDelayMs = 7000L,
        defaultProbes = 4
    ),
    BALANCED(
        label = "Balanced",
        description = "Steady everyday pace with moderate jitter (1.8s - 3.4s).",
        minDelayMs = 1800L,
        maxDelayMs = 3400L,
        defaultProbes = 6
    ),
    VIGOROUS(
        label = "Vigorous",
        description = "Faster sweeps with shorter delays (0.9s - 1.7s).",
        minDelayMs = 900L,
        maxDelayMs = 1700L,
        defaultProbes = 9
    )
}

enum class HuntRunPhase {
    IDLE,
    STARTING,
    WIP,
    PAUSED,
    COMPLETED
}

enum class DropBucket {
    MAIN,
    QUARANTINE
}

enum class AuditCategory(val label: String) {
    HUNT("Hunt"),
    DROP("Drop"),
    DEDUP("Dedup"),
    EXPORT("Export"),
    DOCTRINE("Doctrine")
}

data class MoralPolicy(
    val score: Int,
    val tierTitle: String,
    val minConfidence: Int,
    val autoExpandsSearch: Boolean,
    val strictQuarantine: Boolean,
    val plainEnglishSummary: String
)

fun evaluateMoralPolicy(score: Int, quarantineUnverified: Boolean): MoralPolicy {
    val clamped = score.coerceIn(0, 100)
    return when {
        clamped <= 25 -> MoralPolicy(
            score = clamped,
            tierTitle = "No Morals (Low Guardrails)",
            minConfidence = 50,
            autoExpandsSearch = true,
            strictQuarantine = false,
            plainEnglishSummary = "Permissive autonomy: accepts findings at 50%+ confidence and auto-expands related search probes. Only low-match items under 50% go to Quarantine."
        )
        clamped <= 74 -> MoralPolicy(
            score = clamped,
            tierTitle = "Partial Morals (Balanced)",
            minConfidence = 70,
            autoExpandsSearch = false,
            strictQuarantine = quarantineUnverified,
            plainEnglishSummary = if (quarantineUnverified) {
                "Balanced filtering: accepts verified findings at 70%+ confidence into Main Drops. Anything below 70% or from an unverified source is held in Quarantine."
            } else {
                "Balanced filtering: accepts findings at 70%+ confidence into Main Drops and holds lower-confidence items in Quarantine for review."
            }
        )
        else -> MoralPolicy(
            score = clamped,
            tierTitle = "Full Morals (Strict)",
            minConfidence = 90,
            autoExpandsSearch = false,
            strictQuarantine = true,
            plainEnglishSummary = "Maximum caution: requires 90%+ confidence from trusted sources for Main Drops. All unverified or medium-confidence items are held in Quarantine."
        )
    }
}
