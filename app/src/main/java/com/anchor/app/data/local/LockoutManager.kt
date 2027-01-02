package com.anchor.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalTime

private val Context.anchorDataStore: DataStore<Preferences> by preferencesDataStore(name = "anchor_prefs")

@Serializable
data class PendingStrictChange(
    val id: String,
    val type: String,
    val value: String = "",
    val label: String,
    val executeAfterMillis: Long
)

object StrictChangeType {
    const val REMOVE_PLAYSTORE_KW = "REMOVE_PLAYSTORE_KW"
    const val REMOVE_URL_KW = "REMOVE_URL_KW"
    const val REMOVE_SELF_NOTE = "REMOVE_SELF_NOTE"
    const val DISABLE_NIGHT_GUARD = "DISABLE_NIGHT_GUARD"
    const val DISABLE_PANIC_SHAKE = "DISABLE_PANIC_SHAKE"
    const val DISABLE_FRICTION = "DISABLE_FRICTION"
    const val DISABLE_APP_INFO_PROTECT = "DISABLE_APP_INFO_PROTECT"
    const val DISABLE_STRICT_MODE = "DISABLE_STRICT_MODE"
    const val GRACE_PERIOD_MS = 2 * 60_000L
    const val COOLDOWN_MS = 24 * 3_600_000L
}

object RewardTargetType {
    const val CLEAN_DAYS = "CLEAN_DAYS"
    const val LEVEL = "LEVEL"
    const val DZIKIR = "DZIKIR"
}

object CompanionProvider {
    const val GEMINI = "GEMINI"
    const val GROQ = "GROQ"
}

object CompanionTone {
    const val FIRM = "TEGAS"
    const val WARM = "LEMBUT"
    const val ISLAMIC = "RELIGIUS"
}

@Serializable
data class MilestoneReward(
    val id: String,
    val title: String,
    val targetType: String = RewardTargetType.CLEAN_DAYS,
    val targetValue: Int,
    val note: String = "",
    val isClaimed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class AnchorSettings(
    val userName: String = "Kawan",
    val streakStartMillis: Long = System.currentTimeMillis(),
    val lockoutUntilMillis: Long = 0L,
    val lockoutMode: String = LockoutMode.NONE,
    val lockoutDurationMinutes: Int = 10,
    val lovedOnePhotoPath: String? = null,
    val voiceNotePath: String? = null,
    val selfNotes: List<String> = DEFAULT_SELF_NOTES,
    val panicShakeEnabled: Boolean = true,
    val miniQuestStepsEnabled: Boolean = true,
    val miniQuestStepTarget: Int = 50,
    val safeModeEnabled: Boolean = false,
    val estimatedHoursSavedPerDay: Double = 1.5,
    val estimatedMoneySavedPerDay: Long = 0L,
    val sosWhitelist: Set<String> = DEFAULT_SOS_WHITELIST,
    val focusWhitelist: Set<String> = DEFAULT_FOCUS_WHITELIST,
    val runWhitelist: Set<String> = DEFAULT_RUN_WHITELIST,
    val triggerApps: Set<String> = DEFAULT_TRIGGER_APPS,
    val appDailyBudgets: Map<String, Int> = emptyMap(),
    val frictionDelaySeconds: Int = 12,
    val frictionEnabled: Boolean = true,
    val frictionPassMinutes: Int = 5,
    val blockedKeywords: List<String> = DEFAULT_BLOCKED_KEYWORDS,
    val blockedPlayStoreKeywords: List<String> = DEFAULT_PLAY_STORE_KEYWORDS,
    val alwaysProtectAppInfo: Boolean = true,
    val guardKeepAliveEnabled: Boolean = true,
    val dzikirCooldownEnabled: Boolean = true,
    val dzikirSoundEnabled: Boolean = true,
    val blockIncognito: Boolean = true,
    val autoPlayVoiceNote: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val smartAlertEnabled: Boolean = true,
    val lastSmartAlertDateKey: String = "",
    val recentAddedTimestamps: Map<String, Long> = emptyMap(),
    val pendingStrictChanges: List<PendingStrictChange> = emptyList(),
    val milestoneRewards: List<MilestoneReward> = emptyList(),
    val companionName: String = "Mentor Anchor",
    val companionAvatarPath: String? = null,
    val companionTone: String = CompanionTone.FIRM,
    val companionPersonaPrompt: String = "Kamu adalah pendamping pemulihan yang tegas, singkat, hangat, dan peduli. Bicara dalam bahasa Indonesia santai. Bantu user melewati dorongan, memahami pemicunya, dan kembali ke tujuan baiknya tanpa menghakimi.",
    val companionProvider: String = CompanionProvider.GEMINI,
    val companionModel: String = "",
    val companionApiKey: String = "",
    val companionShareContext: Boolean = true,
    val dopamineMenu: List<String> = DEFAULT_DOPAMINE_MENU,
    val whyTitle: String = "",
    val whyTargetLabel: String = "",
    val whyTargetDateMillis: Long? = null,
    val nightGuardEnabled: Boolean = true,
    val nightGuardStartHour: Int = 22,
    val nightGuardStartMinute: Int = 0,
    val nightGuardEndHour: Int = 5,
    val nightGuardEndMinute: Int = 0,
    val nightGuardWhitelistOnly: Boolean = false,
    val nightGuardBypassUntilMillis: Long = 0L,
    val accountabilityName: String = "",
    val accountabilityPhone: String = "",
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "",
    val biometricEnabled: Boolean = false,
    val maxHabitRestDaysPerWeek: Int = 2,
    val winDayRestWeekKey: String = "",
    val winDayRestUsedThisWeek: Int = 0,
    val focusSessionActive: Boolean = false,
    val focusSessionEndMillis: Long = 0L,
    val focusSessionMode: String = FocusSessionMode.NONE,
    val focusDurationMinutes: Int = 25,
    val focusBreakMinutes: Int = 5,
    val activeFocusTaskId: Long? = null,
    val activeCompetitionId: Long? = null
) {
    fun isSosLocked(now: Long = System.currentTimeMillis()): Boolean =
        lockoutUntilMillis > now && (lockoutMode == LockoutMode.SOS || lockoutMode == LockoutMode.RUN)

    fun isNightGuardActive(nowTime: LocalTime = LocalTime.now(), nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!nightGuardEnabled) return false
        if (nightGuardBypassUntilMillis > nowMillis) return false
        val start = LocalTime.of(nightGuardStartHour.coerceIn(0, 23), nightGuardStartMinute.coerceIn(0, 59))
        val end = LocalTime.of(nightGuardEndHour.coerceIn(0, 23), nightGuardEndMinute.coerceIn(0, 59))
        return if (start <= end) {
            !nowTime.isBefore(start) && nowTime.isBefore(end)
        } else {
            !nowTime.isBefore(start) || nowTime.isBefore(end)
        }
    }

    companion object {
        val DEFAULT_SELF_NOTES = listOf(
            "Tarik napas pelan. Dorongan ini cuma lewat sebentar, tapi rasa bangga bertahan lama.",
            "Ingat alasan kenapa kamu mulai hari ini. Orang-orang yang kamu sayang bangga padamu.",
            "Jangan tukar kemajuan berminggu-minggu demi 5 menit yang bikin menyesal.",
            "Kamu lebih kuat dari kebiasaan lamamu. Taruh HP, berdiri, minum air putih.",
            "Bosan bukan berarti harus menyerah. Bosan adalah tanda otakmu sedang sembuh.",
            "Hari esok kamu akan sangat berterima kasih karena kamu memilih berhenti detik ini."
        )
        val DEFAULT_SOS_WHITELIST = setOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.google.android.apps.maps",
            "com.whatsapp"
        )
        val DEFAULT_FOCUS_WHITELIST = setOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.apps.docs",
            "com.google.android.keep",
            "notion.id",
            "com.whatsapp"
        )
        val DEFAULT_RUN_WHITELIST = setOf(
            "com.strava",
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.apps.maps"
        )
        val DEFAULT_TRIGGER_APPS = setOf(
            "com.twitter.android",
            "com.instagram.android",
            "com.reddit.frontpage",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill"
        )
        val DEFAULT_BLOCKED_KEYWORDS = listOf(
            "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "onlyfans",
            "chaturbate", "brazzers", "nhentai", "rule34", "hentai"
        )
        val DEFAULT_PLAY_STORE_KEYWORDS = listOf(
            "michat", "tantan", "badoo", "omegle", "ometv", "azar",
            "bigo", "bigo live", "litmatch", "chamet", "mango live",
            "sugarbook", "tinder", "bumble", "grindr", "onlyfans"
        )
        val DEFAULT_DOPAMINE_MENU = listOf(
            "Wudhu / cuci muka air dingin",
            "Minum 1 gelas air putih",
            "Push-up / squat 15×",
            "Jalan keluar kamar 5 menit",
            "Baca 2 halaman buku"
        )
    }
}

object LockoutMode {
    const val NONE = "NONE"
    const val SOS = "SOS"
    const val RUN = "RUN"
}

object FocusSessionMode {
    const val NONE = "NONE"
    const val FOCUS = "FOCUS"
    const val ANTI_MAGER = "ANTI_MAGER"
    const val BREAK = "BREAK"
    const val RUN_PREP = "RUN_PREP"
}

class LockoutManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val STREAK_START = longPreferencesKey("streak_start_millis")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until_millis")
        val LOCKOUT_MODE = stringPreferencesKey("lockout_mode")
        val LOCKOUT_DURATION_MIN = intPreferencesKey("lockout_duration_min")
        val PHOTO_PATH = stringPreferencesKey("loved_one_photo_path")
        val VOICE_PATH = stringPreferencesKey("voice_note_path")
        val SELF_NOTES_JSON = stringPreferencesKey("self_notes_json")
        val PANIC_SHAKE = booleanPreferencesKey("panic_shake_enabled")
        val MINI_QUEST_ENABLED = booleanPreferencesKey("mini_quest_enabled")
        val MINI_QUEST_STEPS = intPreferencesKey("mini_quest_steps")
        val SAFE_MODE = booleanPreferencesKey("safe_mode_enabled")
        val HOURS_PER_DAY = doublePreferencesKey("hours_saved_per_day")
        val MONEY_PER_DAY = longPreferencesKey("money_saved_per_day")
        val SOS_WHITELIST = stringSetPreferencesKey("sos_whitelist")
        val FOCUS_WHITELIST = stringSetPreferencesKey("focus_whitelist")
        val RUN_WHITELIST = stringSetPreferencesKey("run_whitelist")
        val TRIGGER_APPS = stringSetPreferencesKey("trigger_apps")
        val BUDGETS_JSON = stringPreferencesKey("app_daily_budgets_json")
        val FRICTION_DELAY = intPreferencesKey("friction_delay_seconds")
        val FRICTION_ENABLED = booleanPreferencesKey("friction_enabled")
        val FRICTION_PASS_MIN = intPreferencesKey("friction_pass_minutes")
        val BLOCKED_KEYWORDS_JSON = stringPreferencesKey("blocked_keywords_json")
        val BLOCKED_PLAYSTORE_JSON = stringPreferencesKey("blocked_playstore_keywords_json")
        val ALWAYS_PROTECT_APP_INFO = booleanPreferencesKey("always_protect_app_info")
        val GUARD_KEEP_ALIVE = booleanPreferencesKey("guard_keep_alive_enabled")
        val DZIKIR_COOLDOWN = booleanPreferencesKey("dzikir_cooldown_enabled")
        val DZIKIR_SOUND = booleanPreferencesKey("dzikir_sound_enabled")
        val BLOCK_INCOGNITO = booleanPreferencesKey("block_incognito")
        val AUTO_PLAY_VOICE = booleanPreferencesKey("auto_play_voice_note")
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
        val STRICT_MODE = booleanPreferencesKey("strict_mode_enabled")
        val SMART_ALERT = booleanPreferencesKey("smart_alert_enabled")
        val LAST_SMART_ALERT_DATE = stringPreferencesKey("last_smart_alert_date")
        val RECENT_ADDED_JSON = stringPreferencesKey("recent_added_timestamps_json")
        val PENDING_STRICT_JSON = stringPreferencesKey("pending_strict_changes_json")
        val MILESTONE_REWARDS_JSON = stringPreferencesKey("milestone_rewards_json")
        val COMPANION_NAME = stringPreferencesKey("companion_name")
        val COMPANION_AVATAR = stringPreferencesKey("companion_avatar_path")
        val COMPANION_TONE = stringPreferencesKey("companion_tone")
        val COMPANION_PERSONA = stringPreferencesKey("companion_persona_prompt")
        val COMPANION_PROVIDER = stringPreferencesKey("companion_provider")
        val COMPANION_MODEL = stringPreferencesKey("companion_model")
        val COMPANION_API_KEY = stringPreferencesKey("companion_api_key")
        val COMPANION_SHARE_CTX = booleanPreferencesKey("companion_share_context")
        val DOPAMINE_MENU_JSON = stringPreferencesKey("dopamine_menu_json")
        val WHY_TITLE = stringPreferencesKey("why_title")
        val WHY_TARGET_LABEL = stringPreferencesKey("why_target_label")
        val WHY_TARGET_DATE = longPreferencesKey("why_target_date_millis")
        val NIGHT_GUARD_ENABLED = booleanPreferencesKey("night_guard_enabled")
        val NG_START_H = intPreferencesKey("ng_start_h")
        val NG_START_M = intPreferencesKey("ng_start_m")
        val NG_END_H = intPreferencesKey("ng_end_h")
        val NG_END_M = intPreferencesKey("ng_end_m")
        val NG_WHITELIST_ONLY = booleanPreferencesKey("ng_whitelist_only")
        val NG_BYPASS_UNTIL = longPreferencesKey("ng_bypass_until")
        val PARTNER_NAME = stringPreferencesKey("partner_name")
        val PARTNER_PHONE = stringPreferencesKey("partner_phone")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val MAX_REST_DAYS = intPreferencesKey("max_rest_days_week")
        val WIN_REST_WEEK = stringPreferencesKey("win_rest_week_key")
        val WIN_REST_USED = intPreferencesKey("win_rest_used")
        val FOCUS_ACTIVE = booleanPreferencesKey("focus_active")
        val FOCUS_END = longPreferencesKey("focus_end_millis")
        val FOCUS_MODE = stringPreferencesKey("focus_mode")
        val FOCUS_MIN = intPreferencesKey("focus_duration_min")
        val BREAK_MIN = intPreferencesKey("focus_break_min")
        val ACTIVE_TASK_ID = longPreferencesKey("active_focus_task_id")
        val ACTIVE_COMP_ID = longPreferencesKey("active_comp_id")
        val TEMPORARY_PASS_JSON = stringPreferencesKey("temporary_pass_json")
        val BYPASSED_BUDGET_JSON = stringPreferencesKey("bypassed_budget_json")
    }

    val settingsFlow: Flow<AnchorSettings> = context.anchorDataStore.data.map { prefs ->
        val notes = prefs[Keys.SELF_NOTES_JSON]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
        }?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: AnchorSettings.DEFAULT_SELF_NOTES

        val budgets = prefs[Keys.BUDGETS_JSON]?.let {
            runCatching { json.decodeFromString<Map<String, Int>>(it) }.getOrNull()
        } ?: emptyMap()

        val keywords = prefs[Keys.BLOCKED_KEYWORDS_JSON]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
        }?.map { it.trim().lowercase() }?.filter { it.isNotBlank() }?.distinct() ?: AnchorSettings.DEFAULT_BLOCKED_KEYWORDS

        val playStoreKeywords = prefs[Keys.BLOCKED_PLAYSTORE_JSON]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
        }?.map { it.trim().lowercase() }?.filter { it.isNotBlank() }?.distinct() ?: AnchorSettings.DEFAULT_PLAY_STORE_KEYWORDS

        val recentAdded = prefs[Keys.RECENT_ADDED_JSON]?.let {
            runCatching { json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
        } ?: emptyMap()

        val pendingStrict = prefs[Keys.PENDING_STRICT_JSON]?.let {
            runCatching { json.decodeFromString<List<PendingStrictChange>>(it) }.getOrNull()
        } ?: emptyList()

        val milestoneRewards = prefs[Keys.MILESTONE_REWARDS_JSON]?.let {
            runCatching { json.decodeFromString<List<MilestoneReward>>(it) }.getOrNull()
        } ?: emptyList()

        val dopamineMenu = prefs[Keys.DOPAMINE_MENU_JSON]?.let {
            runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
        }?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: AnchorSettings.DEFAULT_DOPAMINE_MENU

        AnchorSettings(
            userName = prefs[Keys.USER_NAME] ?: "Kawan",
            streakStartMillis = prefs[Keys.STREAK_START] ?: System.currentTimeMillis(),
            lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL] ?: 0L,
            lockoutMode = prefs[Keys.LOCKOUT_MODE] ?: LockoutMode.NONE,
            lockoutDurationMinutes = prefs[Keys.LOCKOUT_DURATION_MIN] ?: 10,
            lovedOnePhotoPath = prefs[Keys.PHOTO_PATH],
            voiceNotePath = prefs[Keys.VOICE_PATH],
            selfNotes = notes,
            panicShakeEnabled = prefs[Keys.PANIC_SHAKE] ?: true,
            miniQuestStepsEnabled = prefs[Keys.MINI_QUEST_ENABLED] ?: true,
            miniQuestStepTarget = prefs[Keys.MINI_QUEST_STEPS] ?: 50,
            safeModeEnabled = prefs[Keys.SAFE_MODE] ?: false,
            estimatedHoursSavedPerDay = prefs[Keys.HOURS_PER_DAY] ?: 1.5,
            estimatedMoneySavedPerDay = prefs[Keys.MONEY_PER_DAY] ?: 0L,
            sosWhitelist = prefs[Keys.SOS_WHITELIST] ?: AnchorSettings.DEFAULT_SOS_WHITELIST,
            focusWhitelist = prefs[Keys.FOCUS_WHITELIST] ?: AnchorSettings.DEFAULT_FOCUS_WHITELIST,
            runWhitelist = prefs[Keys.RUN_WHITELIST] ?: AnchorSettings.DEFAULT_RUN_WHITELIST,
            triggerApps = prefs[Keys.TRIGGER_APPS] ?: AnchorSettings.DEFAULT_TRIGGER_APPS,
            appDailyBudgets = budgets,
            frictionDelaySeconds = prefs[Keys.FRICTION_DELAY] ?: 12,
            frictionEnabled = prefs[Keys.FRICTION_ENABLED] ?: true,
            frictionPassMinutes = prefs[Keys.FRICTION_PASS_MIN] ?: 5,
            blockedKeywords = keywords,
            blockedPlayStoreKeywords = playStoreKeywords,
            alwaysProtectAppInfo = prefs[Keys.ALWAYS_PROTECT_APP_INFO] ?: true,
            guardKeepAliveEnabled = prefs[Keys.GUARD_KEEP_ALIVE] ?: true,
            dzikirCooldownEnabled = prefs[Keys.DZIKIR_COOLDOWN] ?: true,
            dzikirSoundEnabled = prefs[Keys.DZIKIR_SOUND] ?: true,
            blockIncognito = prefs[Keys.BLOCK_INCOGNITO] ?: true,
            autoPlayVoiceNote = prefs[Keys.AUTO_PLAY_VOICE] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            strictModeEnabled = prefs[Keys.STRICT_MODE] ?: false,
            smartAlertEnabled = prefs[Keys.SMART_ALERT] ?: true,
            lastSmartAlertDateKey = prefs[Keys.LAST_SMART_ALERT_DATE] ?: "",
            recentAddedTimestamps = recentAdded,
            pendingStrictChanges = pendingStrict,
            milestoneRewards = milestoneRewards,
            companionName = prefs[Keys.COMPANION_NAME] ?: "Mentor Anchor",
            companionAvatarPath = prefs[Keys.COMPANION_AVATAR],
            companionTone = prefs[Keys.COMPANION_TONE] ?: CompanionTone.FIRM,
            companionPersonaPrompt = prefs[Keys.COMPANION_PERSONA] ?: "Kamu adalah pendamping pemulihan yang tegas, singkat, hangat, dan peduli. Bicara dalam bahasa Indonesia santai. Bantu user melewati dorongan, memahami pemicunya, dan kembali ke tujuan baiknya tanpa menghakimi.",
            companionProvider = prefs[Keys.COMPANION_PROVIDER] ?: CompanionProvider.GEMINI,
            companionModel = prefs[Keys.COMPANION_MODEL] ?: "",
            companionApiKey = prefs[Keys.COMPANION_API_KEY] ?: "",
            companionShareContext = prefs[Keys.COMPANION_SHARE_CTX] ?: true,
            dopamineMenu = dopamineMenu,
            whyTitle = prefs[Keys.WHY_TITLE] ?: "",
            whyTargetLabel = prefs[Keys.WHY_TARGET_LABEL] ?: "",
            whyTargetDateMillis = prefs[Keys.WHY_TARGET_DATE]?.takeIf { it > 0L },
            nightGuardEnabled = prefs[Keys.NIGHT_GUARD_ENABLED] ?: true,
            nightGuardStartHour = prefs[Keys.NG_START_H] ?: 22,
            nightGuardStartMinute = prefs[Keys.NG_START_M] ?: 0,
            nightGuardEndHour = prefs[Keys.NG_END_H] ?: 5,
            nightGuardEndMinute = prefs[Keys.NG_END_M] ?: 0,
            nightGuardWhitelistOnly = prefs[Keys.NG_WHITELIST_ONLY] ?: false,
            nightGuardBypassUntilMillis = prefs[Keys.NG_BYPASS_UNTIL] ?: 0L,
            accountabilityName = prefs[Keys.PARTNER_NAME] ?: "",
            accountabilityPhone = prefs[Keys.PARTNER_PHONE] ?: "",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPin = prefs[Keys.APP_LOCK_PIN] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            maxHabitRestDaysPerWeek = prefs[Keys.MAX_REST_DAYS] ?: 2,
            winDayRestWeekKey = prefs[Keys.WIN_REST_WEEK] ?: "",
            winDayRestUsedThisWeek = prefs[Keys.WIN_REST_USED] ?: 0,
            focusSessionActive = prefs[Keys.FOCUS_ACTIVE] ?: false,
            focusSessionEndMillis = prefs[Keys.FOCUS_END] ?: 0L,
            focusSessionMode = prefs[Keys.FOCUS_MODE] ?: FocusSessionMode.NONE,
            focusDurationMinutes = prefs[Keys.FOCUS_MIN] ?: 25,
            focusBreakMinutes = prefs[Keys.BREAK_MIN] ?: 5,
            activeFocusTaskId = prefs[Keys.ACTIVE_TASK_ID]?.takeIf { it > 0L },
            activeCompetitionId = prefs[Keys.ACTIVE_COMP_ID]?.takeIf { it > 0L }
        )
    }

    suspend fun getSettings(): AnchorSettings = settingsFlow.first()

    suspend fun ensureInitialized() {
        context.anchorDataStore.edit { prefs ->
            if (prefs[Keys.STREAK_START] == null) {
                prefs[Keys.STREAK_START] = System.currentTimeMillis()
            }
        }
    }

    suspend fun startSosLockout(
        durationMinutes: Int? = null,
        mode: String = LockoutMode.SOS,
        untilOverrideMillis: Long? = null
    ) {
        val current = getSettings()
        val mins = durationMinutes ?: current.lockoutDurationMinutes
        val until = untilOverrideMillis ?: (System.currentTimeMillis() + mins * 60_000L)
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.LOCKOUT_UNTIL] = until
            prefs[Keys.LOCKOUT_MODE] = mode
        }
    }

    suspend fun clearLockout() {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.LOCKOUT_UNTIL] = 0L
            prefs[Keys.LOCKOUT_MODE] = LockoutMode.NONE
        }
    }

    suspend fun resetStreak(now: Long = System.currentTimeMillis()) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.STREAK_START] = now
        }
    }

    suspend fun updateSettings(transform: (AnchorSettings) -> AnchorSettings) {
        val current = getSettings()
        val updated = transform(current)
        saveSettings(updated)
    }

    suspend fun saveSettings(settings: AnchorSettings) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName
            prefs[Keys.STREAK_START] = settings.streakStartMillis
            prefs[Keys.LOCKOUT_UNTIL] = settings.lockoutUntilMillis
            prefs[Keys.LOCKOUT_MODE] = settings.lockoutMode
            prefs[Keys.LOCKOUT_DURATION_MIN] = settings.lockoutDurationMinutes
            if (settings.lovedOnePhotoPath != null) prefs[Keys.PHOTO_PATH] = settings.lovedOnePhotoPath else prefs.remove(Keys.PHOTO_PATH)
            if (settings.voiceNotePath != null) prefs[Keys.VOICE_PATH] = settings.voiceNotePath else prefs.remove(Keys.VOICE_PATH)
            prefs[Keys.SELF_NOTES_JSON] = json.encodeToString(settings.selfNotes.map { it.trim() }.filter { it.isNotBlank() })
            prefs[Keys.PANIC_SHAKE] = settings.panicShakeEnabled
            prefs[Keys.MINI_QUEST_ENABLED] = settings.miniQuestStepsEnabled
            prefs[Keys.MINI_QUEST_STEPS] = settings.miniQuestStepTarget
            prefs[Keys.SAFE_MODE] = settings.safeModeEnabled
            prefs[Keys.HOURS_PER_DAY] = settings.estimatedHoursSavedPerDay
            prefs[Keys.MONEY_PER_DAY] = settings.estimatedMoneySavedPerDay
            prefs[Keys.SOS_WHITELIST] = settings.sosWhitelist
            prefs[Keys.FOCUS_WHITELIST] = settings.focusWhitelist
            prefs[Keys.RUN_WHITELIST] = settings.runWhitelist
            prefs[Keys.TRIGGER_APPS] = settings.triggerApps
            prefs[Keys.BUDGETS_JSON] = json.encodeToString(settings.appDailyBudgets)
            prefs[Keys.FRICTION_DELAY] = settings.frictionDelaySeconds
            prefs[Keys.FRICTION_ENABLED] = settings.frictionEnabled
            prefs[Keys.FRICTION_PASS_MIN] = settings.frictionPassMinutes
            prefs[Keys.BLOCKED_KEYWORDS_JSON] = json.encodeToString(settings.blockedKeywords.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct())
            prefs[Keys.BLOCKED_PLAYSTORE_JSON] = json.encodeToString(settings.blockedPlayStoreKeywords.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct())
            prefs[Keys.ALWAYS_PROTECT_APP_INFO] = settings.alwaysProtectAppInfo
            prefs[Keys.GUARD_KEEP_ALIVE] = settings.guardKeepAliveEnabled
            prefs[Keys.DZIKIR_COOLDOWN] = settings.dzikirCooldownEnabled
            prefs[Keys.DZIKIR_SOUND] = settings.dzikirSoundEnabled
            prefs[Keys.BLOCK_INCOGNITO] = settings.blockIncognito
            prefs[Keys.AUTO_PLAY_VOICE] = settings.autoPlayVoiceNote
            prefs[Keys.ONBOARDING_DONE] = settings.hasCompletedOnboarding
            prefs[Keys.STRICT_MODE] = settings.strictModeEnabled
            prefs[Keys.SMART_ALERT] = settings.smartAlertEnabled
            prefs[Keys.LAST_SMART_ALERT_DATE] = settings.lastSmartAlertDateKey
            val cutoff = System.currentTimeMillis() - 10 * 60_000L
            prefs[Keys.RECENT_ADDED_JSON] = json.encodeToString(settings.recentAddedTimestamps.filterValues { it >= cutoff })
            prefs[Keys.PENDING_STRICT_JSON] = json.encodeToString(settings.pendingStrictChanges)
            prefs[Keys.MILESTONE_REWARDS_JSON] = json.encodeToString(settings.milestoneRewards)
            prefs[Keys.COMPANION_NAME] = settings.companionName
            if (settings.companionAvatarPath != null) prefs[Keys.COMPANION_AVATAR] = settings.companionAvatarPath else prefs.remove(Keys.COMPANION_AVATAR)
            prefs[Keys.COMPANION_TONE] = settings.companionTone
            prefs[Keys.COMPANION_PERSONA] = settings.companionPersonaPrompt
            prefs[Keys.COMPANION_PROVIDER] = settings.companionProvider
            prefs[Keys.COMPANION_MODEL] = settings.companionModel
            prefs[Keys.COMPANION_API_KEY] = settings.companionApiKey
            prefs[Keys.COMPANION_SHARE_CTX] = settings.companionShareContext
            prefs[Keys.DOPAMINE_MENU_JSON] = json.encodeToString(settings.dopamineMenu.map { it.trim() }.filter { it.isNotBlank() })
            prefs[Keys.WHY_TITLE] = settings.whyTitle
            prefs[Keys.WHY_TARGET_LABEL] = settings.whyTargetLabel
            prefs[Keys.WHY_TARGET_DATE] = settings.whyTargetDateMillis ?: -1L
            prefs[Keys.NIGHT_GUARD_ENABLED] = settings.nightGuardEnabled
            prefs[Keys.NG_START_H] = settings.nightGuardStartHour
            prefs[Keys.NG_START_M] = settings.nightGuardStartMinute
            prefs[Keys.NG_END_H] = settings.nightGuardEndHour
            prefs[Keys.NG_END_M] = settings.nightGuardEndMinute
            prefs[Keys.NG_WHITELIST_ONLY] = settings.nightGuardWhitelistOnly
            prefs[Keys.NG_BYPASS_UNTIL] = settings.nightGuardBypassUntilMillis
            prefs[Keys.PARTNER_NAME] = settings.accountabilityName
            prefs[Keys.PARTNER_PHONE] = settings.accountabilityPhone
            prefs[Keys.APP_LOCK_ENABLED] = settings.appLockEnabled
            prefs[Keys.APP_LOCK_PIN] = settings.appLockPin
            prefs[Keys.BIOMETRIC_ENABLED] = settings.biometricEnabled
            prefs[Keys.MAX_REST_DAYS] = settings.maxHabitRestDaysPerWeek
            prefs[Keys.WIN_REST_WEEK] = settings.winDayRestWeekKey
            prefs[Keys.WIN_REST_USED] = settings.winDayRestUsedThisWeek
            prefs[Keys.FOCUS_ACTIVE] = settings.focusSessionActive
            prefs[Keys.FOCUS_END] = settings.focusSessionEndMillis
            prefs[Keys.FOCUS_MODE] = settings.focusSessionMode
            prefs[Keys.FOCUS_MIN] = settings.focusDurationMinutes
            prefs[Keys.BREAK_MIN] = settings.focusBreakMinutes
            prefs[Keys.ACTIVE_TASK_ID] = settings.activeFocusTaskId ?: -1L
            prefs[Keys.ACTIVE_COMP_ID] = settings.activeCompetitionId ?: -1L
        }
    }

    suspend fun setFocusSession(
        active: Boolean,
        endMillis: Long = 0L,
        mode: String = FocusSessionMode.NONE,
        taskId: Long? = null,
        competitionId: Long? = null
    ) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.FOCUS_ACTIVE] = active
            prefs[Keys.FOCUS_END] = endMillis
            prefs[Keys.FOCUS_MODE] = mode
            prefs[Keys.ACTIVE_TASK_ID] = taskId ?: -1L
            prefs[Keys.ACTIVE_COMP_ID] = competitionId ?: -1L
        }
    }

    suspend fun grantTemporaryAppPass(packageName: String, durationMinutes: Int = 5) {
        val now = System.currentTimeMillis()
        context.anchorDataStore.edit { prefs ->
            val map = prefs[Keys.TEMPORARY_PASS_JSON]?.let {
                runCatching { json.decodeFromString<MutableMap<String, Long>>(it) }.getOrNull()
            } ?: mutableMapOf()
            map[packageName] = now + durationMinutes * 60_000L
            prefs[Keys.TEMPORARY_PASS_JSON] = json.encodeToString(map)
        }
    }

    suspend fun hasTemporaryAppPass(packageName: String): Boolean {
        val prefs = context.anchorDataStore.data.first()
        val map = prefs[Keys.TEMPORARY_PASS_JSON]?.let {
            runCatching { json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
        } ?: return false
        return (map[packageName] ?: 0L) > System.currentTimeMillis()
    }

    suspend fun grantBudgetBypass(packageName: String, durationMinutes: Int = 10) {
        val now = System.currentTimeMillis()
        context.anchorDataStore.edit { prefs ->
            val map = prefs[Keys.BYPASSED_BUDGET_JSON]?.let {
                runCatching { json.decodeFromString<MutableMap<String, Long>>(it) }.getOrNull()
            } ?: mutableMapOf()
            map[packageName] = now + durationMinutes * 60_000L
            prefs[Keys.BYPASSED_BUDGET_JSON] = json.encodeToString(map)
        }
    }

    suspend fun hasBudgetBypass(packageName: String): Boolean {
        val prefs = context.anchorDataStore.data.first()
        val map = prefs[Keys.BYPASSED_BUDGET_JSON]?.let {
            runCatching { json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
        } ?: return false
        return (map[packageName] ?: 0L) > System.currentTimeMillis()
    }

    suspend fun grantNightGuardBypass(durationMinutes: Int = 15) {
        context.anchorDataStore.edit { prefs ->
            prefs[Keys.NG_BYPASS_UNTIL] = System.currentTimeMillis() + durationMinutes * 60_000L
        }
    }
}
