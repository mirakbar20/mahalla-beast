package uz.mahalla.beast.core.analytics

interface AnalyticsTracker {
    fun track(event: String, params: Map<String, String> = emptyMap())
    fun screen(name: String)
    fun setUserId(userId: String?)
    fun reset()
    fun recordError(error: Throwable, contextInfo: Map<String, String> = emptyMap())
}

object AnalyticsEvents {
    const val SIGN_UP_STARTED = "sign_up_started"
    const val SIGN_UP_COMPLETED = "sign_up_completed"
    const val SIGN_IN_COMPLETED = "sign_in_completed"
    const val GOOGLE_SIGN_IN_COMPLETED = "google_sign_in_completed"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val DISTRICT_JOINED = "district_joined"
    const val DASHBOARD_VIEWED = "dashboard_viewed"
    const val BEAST_INTERACTED = "beast_interacted"
    const val VOTE_CAST = "vote_cast"
    const val TASK_SUBMITTED = "task_submitted"
    const val TASK_QUEUED_OFFLINE = "task_queued_offline"
    const val RANKING_VIEWED = "ranking_viewed"
    const val SIGNED_OUT = "signed_out"
    const val GUEST_DISTRICT_VIEWED = "guest_district_viewed"
    const val EVENT_JOINED = "event_joined"
    const val EVENT_REWARD_CLAIMED = "event_reward_claimed"
    const val ITEM_BOUGHT = "item_bought"
    const val ITEM_EQUIPPED = "item_equipped"
    const val PURCHASE_STARTED = "purchase_started"
    const val CRYSTALS_CREDITED = "crystals_credited"
}
