package eus.hitz.core.domain.score

import eus.hitz.core.domain.content.CourseRepository
import eus.hitz.core.domain.progress.ProgressRepository
import eus.hitz.core.domain.score.ScoreRules.steps
import eus.hitz.core.domain.time.EpochClock
import eus.hitz.core.domain.time.ZoneProvider
import eus.hitz.core.domain.time.epochDay
import eus.hitz.core.model.CourseId
import eus.hitz.core.model.content.CefrLevel
import eus.hitz.core.model.content.Course
import eus.hitz.core.model.content.CourseUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

private const val WEEK_DAYS = 7

/**
 * The learner's [Score], updated whenever a step is completed. The history is rebuilt from the
 * completion times, so it needs no storage of its own and includes placement tests.
 */
class ObserveScoreUseCase @Inject constructor(
    private val courses: CourseRepository,
    private val progress: ProgressRepository,
    private val clock: EpochClock,
    private val zones: ZoneProvider,
) {
    operator fun invoke(courseId: CourseId = CourseId.BASQUE_FROM_SPANISH): Flow<Score> {
        val content = flow {
            val course = courses.getCourse(courseId)
            emit(course to course.sections.flatMap { it.units }.associateWith { courses.getUnit(courseId, it) })
        }
        return combine(content, progress.observeCompletions()) { (course, units), completions ->
            score(course, units, completions)
        }
    }

    private fun score(course: Course, units: Map<String, CourseUnit>, completions: Map<String, Long>): Score {
        val zone = zones.zone()
        val today = epochDay(clock.now(), zone)
        val groups = ScoreRules.groups(course, units)
        val max = ScoreRules.max(groups)
        // The day each required step was first completed, per group.
        val days = groups.map { group ->
            group.steps.mapNotNull { step ->
                completions[step]?.let {
                    epochDay(
                        it,
                        zone
                    )
                }
            }
        }
        fun pointsUntil(day: Long?): Float = groups.indices.sumOf { index ->
            val done = days[index].count { day == null || it <= day }
            ScoreRules.points(groups[index], done).toDouble()
        }.toFloat()
        val points = pointsUntil(null)
        val now = ScoreRules.value(points, max)
        val history = days.flatten().distinct().sorted().map { day ->
            ScorePoint(day, ScoreRules.value(pointsUntil(day), max))
        }
        val weekAgo = ScoreRules.value(pointsUntil(today - WEEK_DAYS), max)
        val level = groups.indices.firstOrNull { days[it].size < groups[it].steps.size }?.let { groups[it].level }
            ?: groups.lastOrNull()?.level ?: CefrLevel.A1
        val changeDays = days.flatten().distinct().sorted()
        return Score(
            value = now,
            max = max,
            level = level,
            progressToNext = ScoreRules.progressToNext(points, max),
            gainedThisWeek = now - weekAgo,
            history = history.filter { it.epochDay < today } + ScorePoint(today, now),
            milestones = milestones(course, units, completions, points) { end ->
                changeDays.firstOrNull { pointsUntil(it) >= end - EPSILON }
            },
        )
    }

    private fun milestones(
        course: Course,
        units: Map<String, CourseUnit>,
        completions: Map<String, Long>,
        points: Float,
        reachedOn: (end: Float) -> Long?,
    ): List<Milestone> {
        val ends = ScoreRules.sectionEnds(course, units)
        return ends.mapIndexed { index, end ->
            val start = ends.getOrNull(index - 1)?.points ?: 0f
            val reached = points >= end.points - EPSILON
            Milestone(
                level = end.level,
                points = (end.points + EPSILON).toInt(),
                section = end.section?.let { section ->
                    MilestoneSection(
                        id = section.id,
                        title = section.title,
                        description = section.description,
                        units = section.units.mapNotNull { units[it] }.map { unit ->
                            val steps = unit.steps()
                            MilestoneUnit(
                                id = unit.id,
                                title = unit.title,
                                goals = unit.goals,
                                isDone = steps.isNotEmpty() && steps.all { it in completions },
                            )
                        },
                    )
                },
                progress = when {
                    reached -> 1f
                    end.points <= start -> 0f
                    else -> ((points - start) / (end.points - start)).coerceIn(0f, 1f)
                },
                reachedOn = if (reached) reachedOn(end.points) else null,
            )
        }
    }
}

/** Float sums can fall a hair short of a section's end. */
private const val EPSILON = 0.001f
