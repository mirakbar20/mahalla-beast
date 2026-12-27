package uz.mahalla.beast.domain.model

/** What a complaint is about. */
data class ReportTarget(val kind: Kind, val id: String, val name: String) {
    enum class Kind(val wire: String) {
        PROFILE("profile"),
        DISTRICT("district"),
    }
}

/** The admin panel shows these words in Russian. */
enum class ReportReason(val wire: String) {
    NAME("name"),
    CHEATING("cheating"),
    SPAM("spam"),
    OTHER("other"),
}
