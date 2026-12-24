package com.mosman.wird.data

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.domain.AwayPeriod
import com.mosman.wird.domain.Commitment
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingPlan
import com.mosman.wird.domain.LifeSpace
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackType
import com.mosman.wird.domain.TrackScheduleMode
import com.mosman.wird.domain.effectiveSchedule
import com.mosman.wird.domain.routineSchedule
import com.mosman.wird.domain.plan
import com.mosman.wird.domain.withProgress
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Paper, ink, or the phone's own setting. */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

/**
 * Whether you read from the mushaf or recite from memory.
 *
 * **PROFILE.md § 5l and § 5r.** Mutalib's own words: *"some people memorize and some look
 * in the mushaf to read"*, and asked what it changes, *"it has to do with the audio"* — it
 * selects what a recitation is checked against.
 *
 * ⚠ **That check is PLAN task 14 and does not exist yet.** What this changes today is what
 * the app calls things, which is small but is not nothing: a memoriser pressing a button
 * labelled "Recite it out loud" while looking at a page they are deliberately not reading is
 * being described wrongly by their own app.
 *
 * The design agrees on the shape, and its wording is worth keeping: *"the same loop, pointed
 * at revision. Reciting aloud is still how a day gets marked."* This is a lens on one
 * mechanic, not a second app.
 */
enum class ReadingMode { READING, MEMORISING }

/**
 * Where you are and what you've asked of yourself, kept on this phone.
 *
 * SharedPreferences rather than a database: this is a handful of integers, and a database
 * would be machinery without a job. Sacred Rule 1 — nothing here syncs anywhere, and the
 * manifest's three backup exclusions make sure Android does not quietly copy it to Drive
 * either.
 */
class WirdStore(
    private val prefs: android.content.SharedPreferences,
    private val days: DayLogStore,
) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE),
        DayLogStore(context),
    )

    init {
        migrateRecordsOnce()
    }

    /**
     * False on a brand-new install, which is what sends the app to setup.
     *
     * An install from before 2026-10-03 is set up if it ever saved a position; from then on
     * finishing setup sets its own flag, because the position now lives on the track.
     */
    val isSetUp: Boolean get() = prefs.getBoolean(KEY_SET_UP, false) || prefs.contains(KEY_UNIT)

    fun markSetUp() = prefs.edit { putBoolean(KEY_SET_UP, true) }

    // ---- the active track's own settings ---------------------------------------------
    //
    // **One copy, on the track.** Until 2026-10-03 the position, plan, direction and start
    // verse each existed twice: once here, from before tracks, and once on every track. Some
    // screens read one and some the other, so the companion's "half on Fridays" and Settings'
    // daily target both saved to a plan the portion never read, and the widget showed a
    // different portion from Home. These are now windows onto the active track, nothing more.

    /**
     * The half-page unit the active track is due to start on.
     *
     * This moves only when a day is marked done (task 6), never on app launch — opening
     * the app twice in a day must show the same portion twice.
     */
    var positionUnit: Int
        get() = activeTrack().positionUnit
        set(value) = updateActive { it.copy(positionUnit = Math.floorMod(value, Mushaf.TOTAL_UNITS)) }

    /** 1-based page you are due to start on. Setter keeps the half-page you were on. */
    var positionPage: Int
        get() = Mushaf.pageOf(positionUnit)
        set(page) {
            val clamped = page.coerceIn(1, Mushaf.PAGES)
            positionUnit = (clamped - 1) * Mushaf.UNITS_PER_PAGE
        }

    /**
     * The exact ayah the reader said they were on, when they were mid-surah.
     *
     * Portions are counted in pages, but a page is not where anyone starts. Choosing
     * Ya-Sin means starting at Ya-Sin 1, which sits partway down page 440 underneath the
     * last verse of Fatir. This remembers that, so the first day begins where the reader
     * actually is. Cleared once the position moves past it.
     */
    var startVerse: Pair<Int, Int>?
        get() = activeTrack().let { t ->
            val s = t.startVerseSurah
            val a = t.startVerseAyah
            if (s != null && a != null && s > 0 && a > 0) s to a else null
        }
        set(value) = updateActive { it.copy(startVerseSurah = value?.first, startVerseAyah = value?.second) }

    /**
     * Light, dark, or whatever the phone is set to.
     *
     * **Default changed to [ThemeMode.SYSTEM] on 2026-08-18**, at Mutalib's word: *"for the
     * home page it matches with the phone."*
     *
     * **The reason it could not before is gone.** The default was forced to DARK on
     * 2026-08-17 because that palette's gold was **2.06:1 on cream** — unreadable — so a
     * light-by-default app would have been one that never showed its own accent. § 6d
     * replaced gold with teal and measured it: **5.09:1 on the light ground, AA.** The
     * constraint was a property of the old colours, not a preference, and it left with them.
     *
     * Anyone who has already chosen keeps their choice; this only changes what a fresh
     * install does.
     */
    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit { putString(KEY_THEME, value.name) }

    /**
     * What to call the reader, or null if they never said.
     *
     * **PROFILE.md § 5c approved this on 2026-08-17 and § 5j specified it on 2026-08-18.**
     * It exists for exactly one thing: the greeting on Home says "Good evening, Mutalib"
     * instead of "Good evening". That is the whole feature.
     *
     * **Null is a first-class answer, not a missing value.** Setup offers a Skip, and the
     * greeting falls back to the bare hour — which is what it did before this existed and
     * which already read fine. A name is a courtesy, and an app that will not start until
     * you identify yourself is doing something else.
     *
     * Sacred Rule 1: this is a string in SharedPreferences on this phone. It is not an
     * account, it never leaves the device, and the manifest's backup exclusions cover the
     * file it lives in.
     */
    var readerName: String?
        get() = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit {
            val trimmed = value?.trim()
            if (trimmed.isNullOrEmpty()) remove(KEY_NAME) else putString(KEY_NAME, trimmed)
        }

    /**
     * The promise currently being held, if any.
     *
     * **Stored, because a promise that evaporates when you close the app is not a promise.**
     * PROFILE.md § 5b — naming a time to something that checks back is the experiment, and
     * the check-back has to survive being backgrounded, force-stopped and rebooted, exactly
     * like the alarm it sits beside.
     *
     * One readable string, `"<iso timestamp> | <schedule> | <what you said>"`, so a
     * half-written change can never pair the wrong time with the wrong words. Anything
     * unparseable reads as no commitment rather than throwing — a corrupt preference must
     * not stop the app opening.
     */
    private fun parseCommitment(raw: String?): Commitment? {
        if (raw == null) return null
        return runCatching {
            if (!raw.contains(FIELD)) {
                val spoken = raw.substringAfter(' ')
                if (spoken.isBlank()) return@runCatching null
                return@runCatching Commitment(spoken, LocalDateTime.parse(raw.substringBefore(' ')))
            }
            val parts = raw.split(FIELD, limit = 3)
            val spoken = parts.getOrNull(2).orEmpty()
            if (spoken.isBlank()) null
            else Commitment(
                spoken = spoken,
                madeAt = LocalDateTime.parse(parts[0]),
                schedule = parts[1].takeIf { it.isNotBlank() }?.let(::decodeSchedule),
            )
        }.getOrNull()
    }

    private fun serializeCommitment(value: Commitment): String =
        listOf(
            value.madeAt.toString(),
            value.schedule?.let(::encodeSchedule).orEmpty(),
            value.spoken,
        ).joinToString(FIELD)

    private fun migrateLegacyCommitmentIfNeeded() {
        if (prefs.contains(KEY_COMMITMENT)) {
            val legacy = parseCommitment(prefs.getString(KEY_COMMITMENT, null))
            val targetTrackId = runCatching { activeTrack().id }.getOrNull()
            prefs.edit {
                remove(KEY_COMMITMENT)
                if (legacy != null && targetTrackId != null) {
                    putString(commitmentKey(targetTrackId), serializeCommitment(legacy))
                }
            }
        }
    }

    /**
     * The promise currently held for [trackId], if any. B8: per-track commitments.
     */
    fun commitmentFor(trackId: String): Commitment? {
        migrateLegacyCommitmentIfNeeded()
        val raw = prefs.getString(commitmentKey(trackId), null)
        return parseCommitment(raw)
    }

    fun setCommitmentFor(trackId: String, value: Commitment?) {
        migrateLegacyCommitmentIfNeeded()
        prefs.edit {
            if (value == null) {
                remove(commitmentKey(trackId))
            } else {
                putString(commitmentKey(trackId), serializeCommitment(value))
            }
        }
    }

    /**
     * The day [trackId] was told "Not today", so the reminder can stay quiet until tomorrow.
     *
     * Only the reminder reads this. The day log still holds nothing about a day not read
     * (Sacred Rule 3).
     */
    fun declinedOn(trackId: String): LocalDate? =
        prefs.getString(declinedKey(trackId), null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun setDeclined(trackId: String, on: LocalDate?) = prefs.edit {
        if (on == null) remove(declinedKey(trackId)) else putString(declinedKey(trackId), on.toString())
    }

    /**
     * Active track's commitment for backwards compatibility.
     */
    var commitment: Commitment?
        get() = runCatching { activeTrack().id }.getOrNull()?.let { commitmentFor(it) }
        set(value) {
            runCatching { activeTrack().id }.getOrNull()?.let { setCommitmentFor(it, value) }
        }

    /**
     * Which recitation model to actually use, when more than one is downloaded.
     *
     * ⚠ **Added because "try the smaller one instead" did nothing.** The first version picked
     * the larger model whenever both were present, on the reasoning that someone who downloaded
     * BASE second wanted accuracy. That is a fine default and a terrible rule: it made the two
     * models impossible to compare, which is the entire reason PLAN task 14 offers both.
     *
     * Null means "whatever is on the phone", which is right for the ordinary case of one model.
     */
    var chosenModel: String?
        get() = prefs.getString(KEY_MODEL, null)
        set(value) = prefs.edit {
            if (value == null) remove(KEY_MODEL) else putString(KEY_MODEL, value)
        }

    /**
     * Which way through the mushaf this reader travels. **His instruction, 2026-08-19.**
     *
     * Defaults to [ReadingDirection.TOWARDS_NAS] — front to back — because that is what every
     * existing install has been doing, and a default that silently reverses somebody's position
     * would be the worst possible way to introduce this.
     */
    var readingDirection: ReadingDirection
        get() = activeTrack().direction
        set(value) = updateActive { it.copy(direction = value) }

    /**
     * Whether the **mushaf page** paints dark, kept apart from the app's theme.
     *
     * **His instruction, 2026-08-19**, describing the app he actually reads in: *"home and
     * menu are in dark mode but page is light mode."* Quran for Android treats the reading
     * surface as its own thing, and he is right that it should be — the chrome is software
     * and follows the phone, while the page is a printed object you are looking at. Someone
     * reading at night with a dark launcher does not necessarily want the Qur'an inverted.
     *
     * ⚠ **Before this, the page's own night toggle changed the WHOLE APP's theme.** Flipping
     * it on the reading screen turned Home and the menus dark too, which is why the two could
     * never disagree. Defaulting to light means a dark phone now shows dark chrome around a
     * light page, which is exactly the arrangement he pointed at.
     */
    var pageNight: Boolean
        get() = prefs.getBoolean(KEY_PAGE_NIGHT, false)
        set(value) = prefs.edit { putBoolean(KEY_PAGE_NIGHT, value) }

    /**
     * The stretch of days with no reminders, or null. **PLAN task 22.**
     *
     * Two dates in one string, same reasoning as [nudgeSchedule]: a half-written change
     * cannot leave a start without its end. Anything unparseable reads as "not away", which
     * is the failure that costs least — an unwanted reminder, rather than silence nobody
     * asked for and nobody can explain.
     */
    var away: AwayPeriod?
        get() = prefs.getString(KEY_AWAY, null)?.let { raw ->
            runCatching {
                val (from, until) = raw.split(AWAY_SEP)
                AwayPeriod(LocalDate.parse(from), LocalDate.parse(until))
            }.getOrNull()
        }
        set(value) = prefs.edit {
            if (value == null) remove(KEY_AWAY)
            else putString(KEY_AWAY, "${value.from}$AWAY_SEP${value.until}")
        }

    /**
     * What tonight's alarm should follow.
     *
     * A promise made today wins over the routine, and only for today. That single rule is
     * what makes *"in an hour"* a promise about tonight instead of a permanent move of the
     * reminder, which is what it used to be. See [Commitment.schedule].
     */
    fun scheduleFor(track: ReadingTrack, today: LocalDate): NudgeSchedule =
        effectiveSchedule(track, commitmentFor(track.id), nudgeSchedule, today)

    /** The reminder this track follows every day: its own, or the default. Promises not counted. */
    fun routineFor(track: ReadingTrack): NudgeSchedule = routineSchedule(track, nudgeSchedule)

    /**
     * When the nudge last actually fired, and what it was last armed for.
     *
     * **PLAN task 15's self-check, and this pair is the whole diagnostic.** Comparing them
     * answers the only question that matters on a Transsion phone: *did the reminder I was
     * promised actually arrive?* If [lastArmedFor] is in the past and [lastNudgeFiredAt] is
     * older than it, the alarm was killed — that is not a guess, it is two timestamps
     * disagreeing.
     *
     * Written by [com.mosman.wird.nudge.NudgeReceiver] when it runs, and by the scheduler
     * when it arms. Anything unparseable reads as null rather than throwing.
     */
    var lastNudgeFiredAt: LocalDateTime?
        get() = prefs.getString(KEY_FIRED, null)?.let {
            runCatching { LocalDateTime.parse(it) }.getOrNull()
        }
        set(value) = prefs.edit {
            if (value == null) remove(KEY_FIRED) else putString(KEY_FIRED, value.toString())
        }

    /** The moment the current alarm is set for. See [lastNudgeFiredAt]. */
    var lastArmedFor: LocalDateTime?
        get() = prefs.getString(KEY_ARMED_FOR, null)?.let {
            runCatching { LocalDateTime.parse(it) }.getOrNull()
        }
        set(value) = prefs.edit {
            if (value == null) remove(KEY_ARMED_FOR) else putString(KEY_ARMED_FOR, value.toString())
        }

    /**
     * Whether the reader has been shown, once, that tapping the page reveals the chrome.
     *
     * The gesture is otherwise invisible — nothing on a clean mushaf page announces that
     * it is tappable, which Mutalib spotted when he asked whether it should be a hamburger
     * icon. A permanent icon would announce it, but at the cost of a mark parked on the
     * Qur'an forever. Showing the bar once teaches the same thing and then gets out of the
     * way.
     */
    var hasSeenChrome: Boolean
        get() = prefs.getBoolean(KEY_SEEN_CHROME, false)
        set(value) = prefs.edit { putBoolean(KEY_SEEN_CHROME, value) }

    /**
     * Whether the reader has seen the Main App Toolkit Spotlight Tour.
     * Starts false so first-time users explore the 6 tools on Home,
     * and can be re-triggered anytime from the Home overflow menu.
     */
    var hasSeenToolkitTour: Boolean
        get() = prefs.getBoolean(KEY_SEEN_TOOLKIT_TOUR, false)
        set(value) = prefs.edit { putBoolean(KEY_SEEN_TOOLKIT_TOUR, value) }

    /**
     * This phone's random id for open questions, and the switch for them: null means off.
     * Turning it on again makes a new one, so nothing links the two.
     */
    var askGeminiId: String?
        get() = prefs.getString(KEY_ASK_GEMINI_ID, null)
        set(value) = prefs.edit { if (value == null) remove(KEY_ASK_GEMINI_ID) else putString(KEY_ASK_GEMINI_ID, value) }

    /**
     * True from the end of setup until the app has asked for notifications and a rough location.
     *
     * Setup doesn't ask. It says Android will ask after the first finished day, once the reader has
     * seen what a reminder would be for. Installs from before this never have it set.
     */
    var reminderPermissionsDue: Boolean
        get() = prefs.getBoolean(KEY_REMINDER_PERMISSIONS_DUE, false)
        set(value) = prefs.edit { putBoolean(KEY_REMINDER_PERMISSIONS_DUE, value) }

    /**
     * When the reminder arrives. Defaults to thirty minutes after Maghrib.
     *
     * Stored as one short string rather than three separate keys, so a half-written
     * change can never leave "at Fajr" paired with a clock time. Anything unparseable
     * falls back to the default instead of throwing — a corrupt preference must not stop
     * the app opening.
     */
    var nudgeSchedule: NudgeSchedule
        get() = decodeSchedule(prefs.getString(KEY_NUDGE, null))
        set(value) = prefs.edit { putString(KEY_NUDGE, encodeSchedule(value)) }

    /**
     * Which Shatri recording to fetch.
     *
     * Defaults to the lighter one. A page is ~1.1 MB at 64 kbps against ~2.3 MB at 128,
     * every day, and the people this is being built for are students on Ghanaian mobile
     * data — so the default protects the bill and the setting is there for anyone who
     * would rather spend it.
     */
    var audioQuality: AudioQuality
        get() = runCatching {
            AudioQuality.valueOf(prefs.getString(KEY_AUDIO, AudioQuality.LIGHT.name)!!)
        }.getOrDefault(AudioQuality.LIGHT)
        set(value) = prefs.edit { putString(KEY_AUDIO, value.name) }

    /** The active track's daily amount and weekday exceptions. */
    var plan: ReadingPlan
        get() = activeTrack().plan()
        set(value) = updateActive { it.copy(dailyUnits = value.defaultUnits, weekdayUnits = value.weekdayUnits) }

    // ---- what installs from before tracks saved, read only to build the first track ----

    private val legacyPositionUnit: Int get() = prefs.getInt(KEY_UNIT, 0)

    private val legacyDirection: ReadingDirection
        get() = runCatching {
            ReadingDirection.valueOf(prefs.getString(KEY_DIRECTION, ReadingDirection.TOWARDS_NAS.name)!!)
        }.getOrDefault(ReadingDirection.TOWARDS_NAS)

    private val legacyPlan: ReadingPlan
        get() = ReadingPlan(
            defaultUnits = prefs.getInt(KEY_DEFAULT_UNITS, Mushaf.UNITS_PER_PAGE).coerceAtLeast(1),
            weekdayUnits = DayOfWeek.entries
                .mapNotNull { day ->
                    val v = prefs.getInt(weekdayKey(day), 0)
                    if (v > 0) day to v else null
                }
                .toMap(),
        )

    private val legacyStartVerse: Pair<Int, Int>?
        get() {
            val s = prefs.getInt(KEY_START_SURAH, 0)
            val a = prefs.getInt(KEY_START_AYAH, 0)
            return if (s > 0 && a > 0) s to a else null
        }

    var lockOrientation: Boolean
        get() = prefs.getBoolean(KEY_LOCK_ORIENTATION, false)
        set(value) = prefs.edit { putBoolean(KEY_LOCK_ORIENTATION, value) }

    var landscapeOrientation: Boolean
        get() = prefs.getBoolean(KEY_LANDSCAPE_ORIENTATION, false)
        set(value) = prefs.edit { putBoolean(KEY_LANDSCAPE_ORIENTATION, value) }

    var keepScreenAwake: Boolean
        get() = prefs.getBoolean(KEY_KEEP_AWAKE, true)
        set(value) = prefs.edit { putBoolean(KEY_KEEP_AWAKE, value) }

    var surahTranslatedName: Boolean
        get() = prefs.getBoolean(KEY_SURAH_TRANSLATED, true)
        set(value) = prefs.edit { putBoolean(KEY_SURAH_TRANSLATED, value) }

    var ayahBeforeTranslation: Boolean
        get() = prefs.getBoolean(KEY_AYAH_BEFORE_TRANS, true)
        set(value) = prefs.edit { putBoolean(KEY_AYAH_BEFORE_TRANS, value) }

    var customAyahTextSizeEnabled: Boolean
        get() = prefs.getBoolean(KEY_CUSTOM_AYAH_TEXT_SIZE, false)
        set(value) = prefs.edit { putBoolean(KEY_CUSTOM_AYAH_TEXT_SIZE, value) }

    var ayahTextSize: Int
        get() = prefs.getInt(KEY_AYAH_TEXT_SIZE, 24)
        set(value) = prefs.edit { putInt(KEY_AYAH_TEXT_SIZE, value) }

    var translationTextSize: Int
        get() = prefs.getInt(KEY_TRANS_TEXT_SIZE, 15)
        set(value) = prefs.edit { putInt(KEY_TRANS_TEXT_SIZE, value) }

    var streamingAudio: Boolean
        get() = prefs.getBoolean(KEY_STREAMING_AUDIO, false)
        set(value) = prefs.edit { putBoolean(KEY_STREAMING_AUDIO, value) }

    var downloadAmount: String
        get() = prefs.getString(KEY_DOWNLOAD_AMOUNT, "Page") ?: "Page"
        set(value) = prefs.edit { putString(KEY_DOWNLOAD_AMOUNT, value) }

    var selectedTranslation: String
        get() = prefs.getString(KEY_SELECTED_TRANS, "all") ?: "all"
        set(value) = prefs.edit { putString(KEY_SELECTED_TRANS, value) }

    /**
     * The Settings choice as a key: "all", or one [TranslationSource] name.
     *
     * Anything else was saved by the old Settings dialog ("Saheeh International", "The Clear
     * Quran", "Yusuf Ali"). Nothing read it and two of those were never in the app, so it means
     * what the reader actually saw: all of the bundled translations.
     */
    val translationChoice: String
        get() = selectedTranslation.takeIf { v -> TranslationSource.entries.any { it.name == v } } ?: "all"

    /** The translations the reading page opens with. */
    val defaultTranslationSources: List<TranslationSource>
        get() = TranslationSource.entries.firstOrNull { it.name == translationChoice }?.let { listOf(it) }
            ?: TranslationSource.entries.toList()

    var selectedReciter: String
        get() = prefs.getString(KEY_SELECTED_RECITER, "Abu Bakr al-Shatri") ?: "Abu Bakr al-Shatri"
        set(value) = prefs.edit { putString(KEY_SELECTED_RECITER, value) }

    var nightTextBrightness: Int
        get() = prefs.getInt(KEY_NIGHT_TEXT_BRIGHTNESS, 210)
        set(value) = prefs.edit { putInt(KEY_NIGHT_TEXT_BRIGHTNESS, value) }

    var nightBgBrightness: Int
        get() = prefs.getInt(KEY_NIGHT_BG_BRIGHTNESS, 0)
        set(value) = prefs.edit { putInt(KEY_NIGHT_BG_BRIGHTNESS, value) }

    /** Recent pages opened or read, newest first. Keeps up to 20 pages. */
    var recentPages: List<Int>
        get() {
            val raw = prefs.getString(KEY_RECENT_PAGES, null) ?: return emptyList()
            return raw.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..Mushaf.PAGES }
                .distinct()
        }
        private set(value) {
            prefs.edit { putString(KEY_RECENT_PAGES, value.distinct().take(20).joinToString(",")) }
        }

    fun recordRecentPage(page: Int) {
        if (page !in 1..Mushaf.PAGES) return
        val current = recentPages.filter { it != page }
        recentPages = listOf(page) + current
    }

    var trackScheduleMode: TrackScheduleMode
        get() = runCatching {
            TrackScheduleMode.valueOf(prefs.getString(KEY_TRACK_SCHEDULE_MODE, TrackScheduleMode.AUTOMATIC.name)!!)
        }.getOrDefault(TrackScheduleMode.AUTOMATIC)
        set(value) = prefs.edit {
            putString(KEY_TRACK_SCHEDULE_MODE, value.name)
            if (value == TrackScheduleMode.AUTOMATIC) {
                remove(KEY_ACTIVE_TRACK_ID)
            }
        }


    var manualActiveTrackId: String?
        get() = prefs.getString(KEY_ACTIVE_TRACK_ID, null)
        set(value) = prefs.edit { putString(KEY_ACTIVE_TRACK_ID, value) }

    /**
     * Every track, with its streak, total and last day filled in **from the day log**.
     * Nothing about progress is stored on the track itself. See TrackRecord.kt.
     */
    fun getReadingTracks(today: LocalDate = LocalDate.now()): List<ReadingTrack> {
        val logs = days.all()
        return readTracks().map { it.withProgress(logs, today) }
    }

    /** The tracks as saved: settings only, no progress. */
    private fun readTracks(): List<ReadingTrack> {
        val raw = prefs.getString(KEY_READING_TRACKS, null)
        if (!raw.isNullOrBlank()) {
            return runCatching {
                val arr = org.json.JSONArray(raw)
                val list = mutableListOf<ReadingTrack>()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { list.add(ReadingTrack.fromJson(it)) }
                }
                if (list.isNotEmpty()) deduplicateTrackNames(list) else createDefaultReadingTracks()
            }.getOrElse { problem ->
                // Kept aside, like an unreadable day log: the next edit saves over the original.
                Log.w("WirdStore", "saved tracks unreadable, keeping a copy", problem)
                prefs.edit { putString(KEY_READING_TRACKS_UNREADABLE, raw) }
                createDefaultReadingTracks()
            }
        }

        // Migrate from old KEY_LIFE_SPACES if present
        val oldSpacesRaw = prefs.getString(KEY_LIFE_SPACES, null)
        if (!oldSpacesRaw.isNullOrBlank()) {
            val migrated = runCatching {
                val arr = org.json.JSONArray(oldSpacesRaw)
                val list = mutableListOf<ReadingTrack>()
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { spaceJson ->
                        val space = LifeSpace.fromJson(spaceJson)
                        space.tracks.forEach { track ->
                            val updatedTrack = track.copy(
                                isFrozen = track.isFrozen || space.isFrozen,
                                reminderScheduleRaw = track.reminderScheduleRaw ?: space.reminderScheduleRaw,
                            )
                            list.add(updatedTrack)
                        }
                    }
                }
                list
            }.getOrDefault(emptyList())

            if (migrated.isNotEmpty()) {
                val deduplicated = deduplicateTrackNames(migrated)
                saveReadingTracks(deduplicated)
                return deduplicated
            }
        }

        val initial = createDefaultReadingTracks()
        saveReadingTracks(initial)
        return initial
    }

    fun generateUniqueTrackName(baseName: String = "Reading Track"): String {
        val tracks = readTracks()
        val existingNames = tracks.map { it.name.trim().lowercase() }.toSet()
        val cleanBase = baseName.trim().ifEmpty { "Reading Track" }
        if (cleanBase.lowercase() !in existingNames) {
            return cleanBase
        }
        var counter = 2
        while ("$cleanBase $counter".lowercase() in existingNames) {
            counter++
        }
        return "$cleanBase $counter"
    }

    private fun deduplicateTrackNames(tracks: List<ReadingTrack>): List<ReadingTrack> {
        val seen = mutableSetOf<String>()
        var modified = false
        val result = tracks.map { track ->
            val trimmed = track.name.trim().ifEmpty { "Reading Track" }
            var uniqueName = trimmed
            var counter = 2
            while (uniqueName.lowercase() in seen) {
                uniqueName = "$trimmed $counter"
                counter++
            }
            if (uniqueName != track.name) {
                modified = true
            }
            seen.add(uniqueName.lowercase())
            track.copy(name = uniqueName)
        }
        if (modified) {
            saveReadingTracks(result)
        }
        return result
    }

    fun saveReadingTracks(tracks: List<ReadingTrack>) {
        val arr = org.json.JSONArray()
        tracks.forEach { arr.put(it.toJson()) }
        prefs.edit { putString(KEY_READING_TRACKS, arr.toString()) }
    }

    private fun createDefaultReadingTracks(): List<ReadingTrack> {
        // The legacy values, read directly: the public ones now read *from* the track.
        val currentPos = legacyPositionUnit
        val currentDir = legacyDirection
        val currentUnits = legacyPlan.defaultUnits
        val sVerse = legacyStartVerse

        val mainTrack = ReadingTrack(
            id = "track_main",
            name = "Daily Reading",
            type = TrackType.TILAWAH,
            activeDays = DayOfWeek.entries.toSet(),
            positionUnit = currentPos,
            direction = currentDir,
            dailyUnits = currentUnits,
            weekdayUnits = legacyPlan.weekdayUnits,
            startVerseSurah = sVerse?.first,
            startVerseAyah = sVerse?.second,
        )
        return listOf(mainTrack)
    }

    fun activeTrack(date: LocalDate = LocalDate.now()): ReadingTrack {
        val tracks = getReadingTracks(date)
        if (tracks.isEmpty()) {
            return ReadingTrack(
                id = "track_default",
                name = "Daily Quran",
                type = TrackType.TILAWAH,
                activeDays = DayOfWeek.entries.toSet(),
                positionUnit = legacyPositionUnit,
                direction = legacyDirection,
                dailyUnits = legacyPlan.defaultUnits,
            )
        }

        if (trackScheduleMode == TrackScheduleMode.MANUAL && manualActiveTrackId != null) {
            val manual = tracks.firstOrNull { it.id == manualActiveTrackId }
            if (manual != null) return manual
        }

        // Automatic scheduling based on DayOfWeek
        val todayTracks = tracks.filter { it.isDueToday(date) }

        // 1. First priority: Due today, not frozen, and not completed yet today
        val uncompletedDue = todayTracks.firstOrNull { !it.isFrozen && !it.isCompletedToday(date) }
        if (uncompletedDue != null) return uncompletedDue

        // 2. Second priority: Any unfrozen track due today
        val dueUnfrozen = todayTracks.firstOrNull { !it.isFrozen }
        if (dueUnfrozen != null) return dueUnfrozen

        // 3. Third priority: Any unfrozen track
        val anyUnfrozen = tracks.firstOrNull { !it.isFrozen }
        if (anyUnfrozen != null) return anyUnfrozen

        return tracks.first()
    }

    /**
     * Make [trackId] the active track, by hand.
     *
     * ⚠ This used to copy the track's position and direction over the global ones and write the
     * track's reminder over the **default** reminder, so tapping a track silently changed the
     * reminder for every other track. A track's settings now stay on the track.
     */
    fun setActiveTrack(trackId: String) {
        manualActiveTrackId = trackId
        trackScheduleMode = TrackScheduleMode.MANUAL
    }

    fun addTrack(track: ReadingTrack) {
        val current = readTracks()
        val existingNames = current.map { it.name.trim().lowercase() }.toSet()
        val cleanName = track.name.trim().ifEmpty { "Reading Track" }
        var uniqueName = cleanName
        var counter = 2
        while (uniqueName.lowercase() in existingNames) {
            uniqueName = "$cleanName $counter"
            counter++
        }
        saveReadingTracks(current + track.copy(name = uniqueName))
    }

    /**
     * R2: Safely update a track by reading its latest persisted state and applying changes.
     */
    fun editTrack(id: String, change: (ReadingTrack) -> ReadingTrack) {
        val tracks = readTracks()
        val target = tracks.firstOrNull { it.id == id } ?: return
        val updated = change(target)
        val newTracks = tracks.map { if (it.id == id) updated else it }
        saveReadingTracks(deduplicateTrackNames(newTracks))
    }

    private fun updateTrack(updated: ReadingTrack) {
        val tracks = readTracks().map { if (it.id == updated.id) updated else it }
        saveReadingTracks(deduplicateTrackNames(tracks))
    }

    /** Change the active track's own settings. */
    private fun updateActive(change: (ReadingTrack) -> ReadingTrack) {
        val active = activeTrack()
        val saved = readTracks().firstOrNull { it.id == active.id }
        if (saved == null) {
            // Only reachable with no tracks at all: save one rather than lose the change.
            saveReadingTracks(listOf(change(active)))
        } else {
            editTrack(active.id, change)
        }
    }

    fun deleteTrack(trackId: String): Boolean {
        val current = readTracks()
        val filtered = current.filter { it.id != trackId }
        saveReadingTracks(filtered)
        if (manualActiveTrackId == trackId) {
            manualActiveTrackId = null
        }
        return true
    }


    /**
     * Move [trackId] on to [nextStartUnit] after its day was marked done.
     *
     * **Only the position moves here.** The streak and total are not counted up by hand any
     * more: they are read from the day log every time (TrackRecord.kt), so marking, undoing
     * and re-marking a day can never leave them wrong. The start ayah is cleared because it
     * only ever applied to the first page — and on *this* track, not whichever is active now.
     */
    fun advanceTrack(trackId: String, nextStartUnit: Int, nextVerse: Pair<Int, Int>? = null) {
        editTrack(trackId) {
            it.copy(
                positionUnit = nextStartUnit,
                startVerseSurah = nextVerse?.first,
                startVerseAyah = nextVerse?.second,
            )
        }
    }

    /** Put a verse track back to [verse] after its day was undone. */
    fun rewindTrackToVerse(trackId: String, verse: Pair<Int, Int>) {
        editTrack(trackId) {
            it.copy(
                positionUnit = com.mosman.wird.domain.VerseIndex.unitOf(verse),
                startVerseSurah = verse.first,
                startVerseAyah = verse.second,
            )
        }
    }

    /** Put [trackId] back to [startUnit] and optional [startVerse] after its day was undone. The log row is removed separately. */
    fun rewindTrack(trackId: String, startUnit: Int, startVerse: Pair<Int, Int>? = null) {
        editTrack(trackId) {
            it.copy(
                positionUnit = startUnit,
                startVerseSurah = startVerse?.first,
                startVerseAyah = startVerse?.second,
            )
        }
    }

    /**
     * Once per install, 2026-10-03: bring old records into the one-copy shape.
     *
     * 1. Day rows written before tracks existed have no track id. They belong to the track the
     *    app built from that old single plan (`track_main`), so they are handed to it, once,
     *    instead of every track matching them forever.
     * 2. **Freeze is retired.** Its only switch lived in the Life Spaces manager, which nothing
     *    opens since 2026-10-01, so a frozen track could never be unfrozen: no reminders, never
     *    chosen automatically. Every track is unfrozen.
     * 3. Weekday exceptions ("half on Fridays") that the companion saved to the old global plan
     *    move onto that same track. They were accepted and then never applied; now they are.
     */
    private fun migrateRecordsOnce() {
        if (prefs.getBoolean(KEY_RECORDS_V3, false)) return
        val tracks = readTracks()
        val owner = tracks.firstOrNull { it.id == "track_main" } ?: tracks.firstOrNull()
        if (owner != null) {
            days.adoptUnownedRows(owner.id)
            val legacyWeekdays = legacyPlan.weekdayUnits
            saveReadingTracks(
                tracks.map { t ->
                    val withDays = if (t.id == owner.id && t.weekdayUnits.isEmpty() && legacyWeekdays.isNotEmpty()) {
                        t.copy(weekdayUnits = legacyWeekdays)
                    } else {
                        t
                    }
                    withDays.copy(isFrozen = false)
                }
            )
        }
        prefs.edit { putBoolean(KEY_RECORDS_V3, true) }
    }

    private companion object {
        const val PREFS = "wird_position"
        const val KEY_UNIT = "position_unit"
        const val KEY_START_SURAH = "start_surah"
        const val KEY_START_AYAH = "start_ayah"
        const val KEY_DEFAULT_UNITS = "default_units"
        const val KEY_THEME = "theme_mode"
        const val KEY_SEEN_CHROME = "seen_chrome"
        const val KEY_NAME = "reader_name"
        const val KEY_COMMITMENT = "commitment"
        fun commitmentKey(trackId: String): String = "commitment_$trackId"
        fun declinedKey(trackId: String): String = "declined_$trackId"
        const val KEY_FIRED = "nudge_fired_at"
        const val KEY_ARMED_FOR = "nudge_armed_for"
        const val KEY_NUDGE = "nudge_schedule"
        const val KEY_AUDIO = "audio_quality"
        const val KEY_AWAY = "away_period"
        const val KEY_PAGE_NIGHT = "page_night"
        const val KEY_DIRECTION = "reading_direction"
        const val KEY_MODEL = "recitation_model"
        const val KEY_LOCK_ORIENTATION = "lock_orientation"
        const val KEY_LANDSCAPE_ORIENTATION = "landscape_orientation"
        const val KEY_KEEP_AWAKE = "keep_screen_awake"
        const val KEY_SURAH_TRANSLATED = "surah_translated_name"
        const val KEY_AYAH_BEFORE_TRANS = "ayah_before_translation"
        const val KEY_CUSTOM_AYAH_TEXT_SIZE = "custom_ayah_text_size"
        const val KEY_AYAH_TEXT_SIZE = "ayah_text_size"
        const val KEY_TRANS_TEXT_SIZE = "translation_text_size"
        const val KEY_STREAMING_AUDIO = "streaming_audio"
        const val KEY_DOWNLOAD_AMOUNT = "download_amount"
        const val KEY_SELECTED_TRANS = "selected_translation"
        const val KEY_SELECTED_RECITER = "selected_reciter"
        const val KEY_NIGHT_TEXT_BRIGHTNESS = "night_text_brightness"
        const val KEY_NIGHT_BG_BRIGHTNESS = "night_bg_brightness"
        const val KEY_RECENT_PAGES = "recent_pages"
        const val KEY_READING_TRACKS = "reading_tracks_v2"
        const val KEY_READING_TRACKS_UNREADABLE = "reading_tracks_unreadable"
        const val KEY_LIFE_SPACES = "life_spaces_json"
        const val KEY_ACTIVE_TRACK_ID = "active_track_id"
        const val KEY_TRACK_SCHEDULE_MODE = "track_schedule_mode"
        const val KEY_SEEN_TOOLKIT_TOUR = "seen_toolkit_tour"
        const val KEY_ASK_GEMINI_ID = "ask_gemini_id"
        const val KEY_REMINDER_PERMISSIONS_DUE = "reminder_permissions_due"
        const val KEY_SET_UP = "set_up"
        const val KEY_RECORDS_V3 = "records_one_copy_v3"
        const val FIELD = " | "
        const val AWAY_SEP = ".."
        fun weekdayKey(day: DayOfWeek) = "units_${day.name}"
    }
}

/** "PRAYER MAGHRIB 30", "PRAYERS FAJR,ASR,ISHA 15", "CLOCK 20:00 2", or "OFF". Readable on purpose — see DayLogStore. */
internal fun encodeSchedule(schedule: NudgeSchedule): String = when (schedule) {
    is NudgeSchedule.Off -> "OFF"
    // Minutes carry an "m" so they can never be mistaken for the hours written before 2026-10-03.
    is NudgeSchedule.AtClockTime -> "CLOCK ${schedule.time} ${schedule.repeatIntervalMinutes}m"
    is NudgeSchedule.AfterPrayer -> "PRAYER ${schedule.prayer.name} ${schedule.offsetMinutes}"
    is NudgeSchedule.AfterPrayers -> "PRAYERS ${schedule.prayers.joinToString(",") { it.name }} ${schedule.offsetMinutes}"
}

internal fun decodeSchedule(raw: String?): NudgeSchedule {
    if (raw == null) return NudgeSchedule.Default
    val parts = raw.split(" ")
    return runCatching {
        when (parts[0]) {
            "OFF" -> NudgeSchedule.Off
            "CLOCK" -> {
                val time = LocalTime.parse(parts[1])
                // "45m" is minutes. A bare number is the old whole-hours form: "2" is 120 minutes.
                val raw = parts.getOrNull(2).orEmpty()
                val repeat = if (raw.endsWith("m")) raw.dropLast(1).toIntOrNull() ?: 0
                else (raw.toIntOrNull() ?: 0) * 60
                NudgeSchedule.AtClockTime(time, repeat)
            }
            "PRAYER" -> NudgeSchedule.AfterPrayer(
                prayer = Prayer.valueOf(parts[1]),
                offsetMinutes = parts.getOrNull(2)?.toIntOrNull() ?: 30,
            )
            "PRAYERS" -> {
                val prayers = parts.getOrNull(1)?.split(",")?.mapNotNull {
                    runCatching { Prayer.valueOf(it) }.getOrNull()
                }?.toSet() ?: setOf(Prayer.MAGHRIB)
                val offset = parts.getOrNull(2)?.toIntOrNull() ?: 15
                NudgeSchedule.AfterPrayers(prayers, offset)
            }
            else -> NudgeSchedule.Default
        }
    }.getOrDefault(NudgeSchedule.Default)
}
