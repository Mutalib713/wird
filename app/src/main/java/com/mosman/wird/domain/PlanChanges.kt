package com.mosman.wird.domain

/*
 * What the Companion's plan changes ("two pages a day", "half on Fridays") do to a track.
 */

/** The daily target in verses, or null when this track counts pages. */
val ReadingTrack.verseTarget: Int? get() = customTargetVerses?.takeIf { it > 0 }

/**
 * This track with [actions]' plan changes made. Actions about anything else are ignored.
 *
 * ⚠ A track that counts verses keeps its target until the reader says "switch". The verse target
 * always wins over pages, so saving the pages alone changed nothing while the reply said it had.
 * [replyForAll] asks instead.
 */
fun ReadingTrack.withPlanChanges(actions: List<CompanionAction>): ReadingTrack {
    val switching = actions.any { it is CompanionAction.ChangePlan && it.switchToPages }
    if (verseTarget != null && !switching) return this
    return actions.fold(if (switching) copy(customTargetVerses = null) else this) { track, action ->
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
