package eus.hitz.core.domain.score

import eus.hitz.core.model.content.LocalizedText

/**
 * Where the learner stands in the course, on a scale aligned with the CEFR (see [ScoreRules]):
 * finishing the course gives [max], the top of its last level.
 */
data class Score(
    val value: Int,
    /** The top of the course: what its published sections add up to (29 with A1 only). */
    val max: Int,
    /** The CEFR level being worked on: the first one not finished, or the last one. */
    val level: String,
    /** From 0 to 1: the way to the next point; 1 when the top is reached. */
    val progressToNext: Float,
    /** Points gained in the last 7 days. */
    val gainedThisWeek: Int,
    /** The score at the end of each day it changed, oldest first, ending with today. */
    val history: List<ScorePoint>,
    /** Every section of the course as a stage of the score, in course order (see [Milestone]). */
    val milestones: List<Milestone>,
) {
    val isTop: Boolean get() = value >= max

    /** The first milestone not reached yet; none when every one is. */
    val nextMilestone: Milestone? get() = milestones.firstOrNull { !it.isReached }
}

data class ScorePoint(val epochDay: Long, val value: Int)

/**
 * A section of the course as a stage of the score: finishing it takes the score to [points]. The
 * levels published section by section also have milestones for the sections still to come, with
 * no [section], so the scale shows where the level ends.
 */
data class Milestone(
    val level: String,
    /** The score the milestone is reached with. */
    val points: Int,
    /** The section it stands for; null for one that is planned but not published yet. */
    val section: MilestoneSection?,
    /** From 0 to 1: the way from the milestone before to this one; 1 once it is reached. */
    val progress: Float,
    /** The day the score reached it; null while it has not. */
    val reachedOn: Long?,
) {
    val isReached: Boolean get() = progress >= 1f
}

data class MilestoneSection(
    val id: String,
    val title: LocalizedText,
    /** What the learner can do once the section is finished. */
    val description: LocalizedText,
    val units: List<MilestoneUnit>,
)

/** A unit of a milestone's section, with the goals the learner can do once it [isDone]. */
data class MilestoneUnit(
    val id: String,
    val title: LocalizedText,
    val goals: List<LocalizedText>,
    val isDone: Boolean,
)
