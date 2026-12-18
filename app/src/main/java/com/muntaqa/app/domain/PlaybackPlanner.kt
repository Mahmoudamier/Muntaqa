package com.muntaqa.app.domain

import java.util.Collections
import java.util.Random

/**
 * Pure, deterministic (given a [Random]) planning logic for the short-video feed.
 *
 * Rules:
 *  - RANDOM: unwatched eligible videos come first in each cycle, then watched
 *    ones; both groups are shuffled. No video repeats until every eligible video
 *    has appeared in the current cycle. A new cycle never starts with the video
 *    that was just shown when another option exists.
 *  - UNWATCHED: only unwatched eligible videos, shuffled into fresh cycles.
 *  - RECENTLY_WATCHED: eligible videos with a watch timestamp, newest first.
 *
 * [resolve] restores a persisted cycle after an app restart, so the feed
 * continues where it left off instead of reshuffling.
 */
object PlaybackPlanner {

    private val SPEED_ORDER = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

    fun resolve(
        cycle: FeedCycle?,
        mode: FeedMode,
        eligible: List<Video>,
        random: Random = Random(),
    ): FeedCycle {
        val eligibleIds = eligible.mapTo(HashSet()) { it.id }

        if (cycle != null && cycle.mode == mode) {
            val currentValid = cycle.currentId?.takeIf { it in eligibleIds }
            val remaining = cycle.remaining.filter { it in eligibleIds }
            if (currentValid != null) {
                return cycle.copy(currentId = currentValid, remaining = remaining)
            }
            if (remaining.isNotEmpty()) {
                val next = remaining.first()
                return cycle.copy(
                    currentId = next,
                    remaining = remaining.drop(1),
                    lastShownId = next,
                )
            }
        }

        val queue = buildCycleQueue(mode, eligible, avoidFirst = cycle?.lastShownId, random = random)
        if (queue.isEmpty()) {
            return FeedCycle(mode = mode, currentId = null, remaining = emptyList(), lastShownId = cycle?.lastShownId)
        }
        val first = queue.first()
        return FeedCycle(mode = mode, currentId = first, remaining = queue.drop(1), lastShownId = first)
    }

    /**
     * Called when the viewer reaches the final loaded page. If the current cycle
     * still has queued videos, nothing is appended. Otherwise a fresh cycle is
     * appended, starting with a video other than [FeedCycle.currentId] when possible.
     */
    fun extend(
        cycle: FeedCycle,
        eligible: List<Video>,
        random: Random = Random(),
    ): Pair<FeedCycle, List<Long>> {
        if (cycle.currentId == null || cycle.remaining.isNotEmpty()) {
            return cycle to emptyList()
        }
        val eligibleIds = eligible.mapTo(HashSet()) { it.id }
        if (cycle.currentId !in eligibleIds) {
            return cycle to emptyList()
        }
        val queue = buildCycleQueue(
            mode = cycle.mode,
            eligible = eligible,
            avoidFirst = cycle.currentId,
            random = random,
        )
        if (queue.isEmpty()) return cycle to emptyList()
        return cycle.copy(remaining = queue) to queue
    }

    /**
     * Builds one full cycle for [mode]. Every eligible video appears at most once.
     */
    fun buildCycleQueue(
        mode: FeedMode,
        eligible: List<Video>,
        avoidFirst: Long?,
        random: Random = Random(),
    ): List<Long> {
        val queue: List<Long> = when (mode) {
            FeedMode.RANDOM -> {
                val unwatched = eligible.filter { !it.isWatched }.shuffled(random)
                val watched = eligible.filter { it.isWatched }.shuffled(random)
                val unwatchedIds = unwatched.map { it.id }.toMutableList()
                val watchedIds = watched.map { it.id }.toMutableList()

                if (unwatchedIds.size > 1 && unwatchedIds.first() == avoidFirst) {
                    Collections.rotate(unwatchedIds, -1)
                } else if (unwatchedIds.size == 1 && watchedIds.isNotEmpty() && unwatchedIds.first() == avoidFirst) {
                    // Do not repeat the only unwatched video immediately; let one watched video go first.
                    Collections.swap(watchedIds, 0, watchedIds.lastIndex)
                    return watchedIds + unwatchedIds
                }
                unwatchedIds + watchedIds
            }

            FeedMode.UNWATCHED -> {
                val ids = eligible.filter { !it.isWatched }.shuffled(random).map { it.id }.toMutableList()
                if (ids.size > 1 && ids.first() == avoidFirst) {
                    Collections.rotate(ids, -1)
                }
                ids
            }

            FeedMode.RECENTLY_WATCHED -> {
                val ids = eligible
                    .filter { it.lastWatchedAt != null }
                    .sortedWith(compareByDescending<Video> { it.lastWatchedAt }.thenByDescending { it.id })
                    .map { it.id }
                    .toMutableList()
                if (ids.size > 1 && ids.first() == avoidFirst) {
                    Collections.swap(ids, 0, 1)
                }
                ids
            }
        }
        if (queue.size > 1 && queue.first() == avoidFirst) {
            val swapIndex = 1 + random.nextInt(queue.size - 1)
            return queue.toMutableList().apply { Collections.swap(this, 0, swapIndex) }
        }
        return queue
    }

    /** Normalizes any stored speed to one of the five supported values. */
    fun normalizeSpeed(speed: Float): Float = SPEED_ORDER.minBy { kotlin.math.abs(it - speed) }

    val supportedSpeeds: List<Float> get() = SPEED_ORDER
}
