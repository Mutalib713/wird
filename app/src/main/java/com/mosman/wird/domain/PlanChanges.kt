package com.mosman.wird.domain

/*
 * What the Companion's plan changes ("two pages a day", "half on Fridays") do to a track.
 */

/** The daily target in verses, or null when this track counts pages. */
val ReadingTrack.verseTarget: Int? get() = customTargetVerses?.takeIf { it > 0 }

/**
 * What this track goes by when that isn't pages, said so it can follow "This track". Null when it counts pages.
 */
val ReadingTrack.notInPages: String?
    get() = repeatSurah?.let(SurahIndex::byNumber)?.let { "repeats ${it.name}" }
        ?: verseTarget?.let { "counts verses, $it a day" }

/**
 * This track with [actions]' plan changes made. Actions about anything else are ignored.
 *
 * ⚠ A track that counts verses or repeats a sūrah stays as it is until the reader says "switch". Both win
 * over pages, so saving the pages alone changed nothing while the reply said it had.
 * [replyForAll] asks instead.
 */
fun ReadingTrack.withPlanChanges(actions: List<CompanionAction>): ReadingTrack {
    val switching = actions.any { it is CompanionAction.ChangePlan && it.switchToPages }
    if (notInPages != null && !switching) return this
    return actions.fold(if (switching) copy(customTargetVerses = null, repeatSurah = null) else this) { track, action ->
        when (action) {
            is CompanionAction.ChangePlan -> track.copy(dailyUnits = action.units)
            is CompanionAction.ChangeDayPlan -> track.copy(
                weekdayUnits = action.units?.let { track.weekdayUnits + (action.day to it) }
                    ?: (track.weekdayUnits - action.day),
            )
            else -> track
        }
    }
}
