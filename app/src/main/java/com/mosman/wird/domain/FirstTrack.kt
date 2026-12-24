package com.mosman.wird.domain

import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * The answers a new reader gives while making their first track, what is wrong with them, and how
 * they are said back. The screens are in ui/firstrun. The design is design-source/new-look.
 */

enum class StartBy(val label: String) { SURAH("Sūrah"), PAGE("Page"), VERSE("Verse") }

enum class DailyAmount(val label: String, val units: Int) {
    HALF("Half a page", 1), ONE("1 page", 2), TWO("2 pages", 4), VERSES("A number of verses", 0)
}

enum class RemindBy { PRAYER, CLOCK, OFF }

/** Serializable, so a call or a rotation in the middle of the questions doesn't lose the answers. */
data class FirstTrack(
    val name: String = "",
    val type: TrackType = TrackType.TILAWAH,
    val everyDay: Boolean = true,
    val days: Set<DayOfWeek> = emptySet(),
    val direction: ReadingDirection = ReadingDirection.TOWARDS_FATIHAH,
    val startBy: StartBy = StartBy.SURAH,
    /** False until the reader picks a start, so changing the order can still suggest one. */
    val startChosen: Boolean = false,
    val surah: Int = 114,
    // Typed numbers can be empty or nonsense while someone is still typing, hence the nulls.
    val page: Int? = 604,
    val ayah: Int? = 1,
    val amount: DailyAmount = DailyAmount.ONE,
    val verses: Int? = 10,
    val intention: String? = null,
    val remindBy: RemindBy = RemindBy.PRAYER,
    val prayers: Set<Prayer> = setOf(Prayer.MAGHRIB),
    val minutesAfter: Int = 30,
    val time: LocalTime = LocalTime.of(20, 0),
    /** Minutes between reminders until the day is read. 0 means once. */
    val repeat: Int? = 0,
) : Serializable {

    val trackName: String get() = name.trim().ifEmpty { DEFAULT_NAME }

    /** Empty means every day, the way [ReadingTrack.activeDays] says it. */
    val activeDays: Set<DayOfWeek> get() = if (everyDay) emptySet() else days

    private val daysAWeek: Int get() = if (everyDay) 7 else days.size

    /** Reading towards Al-Fātiḥah usually starts at An-Nās, and the other way at Al-Fātiḥah. */
    fun withDirection(to: ReadingDirection): FirstTrack {
        if (startChosen) return copy(direction = to)
        val from = if (to == ReadingDirection.TOWARDS_FATIHAH) 114 else 1
        return copy(direction = to, startBy = StartBy.SURAH, surah = from, ayah = 1)
    }

    /** Where the track starts, or null while the page or verse typed doesn't exist. */
    val start: PickedPosition?
        get() = when (startBy) {
            StartBy.PAGE -> page?.takeIf { it in 1..Mushaf.PAGES }?.let(::startOfPage)
            StartBy.SURAH -> atVerse(surah to 1)
            StartBy.VERSE -> ayah?.takeIf { it in 1..VerseIndex.versesIn(surah) }?.let { atVerse(surah to it) }
        }

    val startPage: Int? get() = start?.let { Mushaf.pageOf(it.unit) }

    /** "An-Nas, verse 1". */
    fun startLabel(): String {
        val (inSurah, verse) = start?.verse ?: return ""
        return "${SurahIndex.byNumber(inSurah)?.name}, verse $verse"
    }

    /** What stops this question being finished, said to the reader. Null when the answer is usable. */
    fun problemWith(question: Question): String? = when (question) {
        Question.DAYS -> "Pick at least one day.".takeIf { !everyDay && days.isEmpty() }
        Question.START -> when {
            start != null -> null
            startBy == StartBy.PAGE -> "Pick a page from 1 to ${Mushaf.PAGES}."
            else -> "${SurahIndex.byNumber(surah)?.name} has ${VerseIndex.versesIn(surah)} verses."
        }
        Question.AMOUNT -> "Type how many verses, from 1 to $ALL_VERSES."
            .takeIf { amount == DailyAmount.VERSES && (verses == null || verses !in 1..ALL_VERSES) }
        Question.INTENTION -> "Write your own, or pick one above.".takeIf { intention?.isBlank() == true }
        Question.REMINDER -> when {
            remindBy == RemindBy.PRAYER && prayers.isEmpty() -> "Pick at least one prayer."
            remindBy == RemindBy.CLOCK && (repeat == null || repeat != 0 && repeat !in REPEAT_RANGE) ->
                "Repeat every ${REPEAT_RANGE.first} to ${REPEAT_RANGE.last} minutes."
            else -> null
        }
        else -> null
    }

    /** How long the whole Qur'an takes at this pace, or null while the amount isn't usable. */
    fun paceFor(choice: DailyAmount): String? {
        val readingDays = when {
            daysAWeek == 0 -> return null
            choice != DailyAmount.VERSES -> Mushaf.TOTAL_UNITS / choice.units.toDouble()
            verses == null || verses !in 1..ALL_VERSES -> return null
            else -> ALL_VERSES / verses.toDouble()
        }
        return spanLabel(readingDays / daysAWeek * 7)
    }

    fun reminder(): NudgeSchedule = when (remindBy) {
        RemindBy.OFF -> NudgeSchedule.Off
        RemindBy.CLOCK -> NudgeSchedule.AtClockTime(time, repeat ?: 0)
        RemindBy.PRAYER -> prayers.singleOrNull()?.let { NudgeSchedule.AfterPrayer(it, minutesAfter) }
            ?: NudgeSchedule.AfterPrayers(prayers, minutesAfter)
    }

    fun reminderLabel(): String = reminder().label()

    /** These answers as a track, keeping [current]'s id and anything the questions don't cover. */
    fun onto(current: ReadingTrack): ReadingTrack {
        val picked = requireNotNull(start) { "No usable start in $this" }
        return current.copy(
            name = trackName,
            type = type,
            intention = intention?.trim()?.ifEmpty { null },
            customTargetVerses = verses.takeIf { amount == DailyAmount.VERSES },
            activeDays = activeDays,
            positionUnit = picked.unit,
            direction = direction,
            dailyUnits = if (amount == DailyAmount.VERSES) current.dailyUnits else amount.units,
            weekdayUnits = emptyMap(),
            startVerseSurah = picked.verse?.first,
            startVerseAyah = picked.verse?.second,
            repeatSurah = null,
        )
    }

    /** The answers so far, in a few words each, for the line under the progress bar. */
    fun saidBefore(question: Question): List<String> = Question.entries
        .takeWhile { it != question }
        .mapNotNull { asked ->
            when (asked) {
                Question.NAME -> trackName
                Question.GOAL -> type.label
                Question.DAYS -> daysLabel()
                Question.ORDER -> direction.arrowLabel()
                Question.START -> startPage?.let { "from page $it" }
                Question.AMOUNT -> amountLabel()
                Question.INTENTION, Question.REMINDER, Question.REVIEW -> null
            }
        }

    /** "Half a page", "1 page" or "10 verses". */
    fun amountLabel(): String = when {
        amount != DailyAmount.VERSES -> amount.label
        verses == 1 -> "1 verse"
        else -> "$verses verses"
    }

    /** "Every day" or "Mon–Thu", as the track will say it. */
    fun daysLabel(): String = ReadingTrack(id = "", name = "", activeDays = activeDays).daysLabel()

    /** The first day this track is due, today included. */
    fun firstDay(today: LocalDate): LocalDate =
        generateSequence(today) { it.plusDays(1) }.first { everyDay || it.dayOfWeek in days }

    /** "Page 604: An-Nas 1 – Al-Ikhlas 4": the portion Home will open with. */
    fun firstPortion(today: LocalDate): String {
        val track = onto(ReadingTrack(id = "", name = trackName))
        val portion = track.assignmentOn(firstDay(today))
        return "Page ${portion.startPage}: ${portion.title(start?.verse)}"
    }

    companion object {
        const val DEFAULT_NAME = "Daily Qur'an"
        const val MAX_NAME = 50
        const val MAX_INTENTION = 80
        const val ALL_VERSES = 6236
        val REPEAT_RANGE = 5..720

        private fun atVerse(verse: Pair<Int, Int>) =
            PickedPosition(unit = (VerseIndex.pageOf(verse) - 1) * Mushaf.UNITS_PER_PAGE, verse = verse)
    }
}

/** The questions, in the order they are asked. */
enum class Question { NAME, GOAL, DAYS, ORDER, START, AMOUNT, INTENTION, REMINDER, REVIEW }

fun ReadingDirection.arrowLabel(): String =
    if (this == ReadingDirection.TOWARDS_FATIHAH) "An-Nās → Al-Fātiḥah" else "Al-Fātiḥah → An-Nās"

private const val DAYS_A_MONTH = 30.44

/** A number of days, said roughly: "about 30 days", "about 20 months", "about 2 years and 3 months". */
internal fun spanLabel(days: Double): String {
    val months = days / DAYS_A_MONTH
    if (months < 1.5) return "about ${days.roundToInt()} days"
    if (months < 24) return "about ${months.roundToInt()} months"
    // Rounded to whole months first, so eleven and a half months over never reads as "and 12 months".
    val years = floor(months.roundToInt() / 12.0).toInt()
    val over = months.roundToInt() % 12
    return "about $years years" + when (over) {
        0 -> ""
        1 -> " and 1 month"
        else -> " and $over months"
    }
}
