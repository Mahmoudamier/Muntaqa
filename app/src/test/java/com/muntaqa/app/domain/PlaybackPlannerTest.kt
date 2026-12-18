package com.muntaqa.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class PlaybackPlannerTest {

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private fun video(
        id: Long,
        watched: Boolean = false,
        lastWatchedAt: Long? = null,
        excluded: Boolean = false,
        folderExcluded: Boolean = false,
    ) = Video(
        id = id,
        uri = "content://media/external/video/media/$id",
        displayName = "clip_$id.mp4",
        folderName = "Movies",
        folderPath = "Movies/",
        durationMs = 30_000L,
        sizeBytes = 1_000_000L,
        dateAddedSeconds = 1_700_000_000L + id,
        dateModifiedSeconds = 1_700_000_000L + id,
        width = 1080,
        height = 1920,
        mimeType = "video/mp4",
        isWatched = watched,
        isExcluded = excluded,
        lastWatchedAt = lastWatchedAt,
        folderExcluded = folderExcluded,
    )

    private fun queue(
        mode: FeedMode,
        eligible: List<Video>,
        avoidFirst: Long? = null,
        seed: Long = 42L,
    ): List<Long> = PlaybackPlanner.buildCycleQueue(mode, eligible, avoidFirst, Random(seed))

    // ------------------------------------------------------------------
    // RANDOM mode
    // ------------------------------------------------------------------

    @Test
    fun randomCycle_containsEveryEligibleVideoExactlyOnce() {
        val eligible = (1L..12L).map { video(it, watched = it % 3L == 0L) }
        val result = queue(FeedMode.RANDOM, eligible)

        assertEquals(eligible.size, result.size)
        assertEquals(eligible.map { it.id }.toSet(), result.toSet())
    }

    @Test
    fun randomCycle_placesAllUnwatchedBeforeAnyWatched() {
        val unwatched = (1L..6L).map { video(it, watched = false) }
        val watched = (7L..12L).map { video(it, watched = true) }
        val result = queue(FeedMode.RANDOM, unwatched + watched, seed = 7L)

        val unwatchedIds = unwatched.map { it.id }.toSet()
        val lastUnwatchedIndex = result.indexOfLast { it in unwatchedIds }
        val firstWatchedIndex = result.indexOfFirst { it !in unwatchedIds }

        assertTrue("expected all unwatched first, got $result", lastUnwatchedIndex < firstWatchedIndex)
    }

    @Test
    fun randomCycle_neverStartsWithAvoidedVideoAcrossManySeeds() {
        val eligible = (1L..10L).map { video(it, watched = it > 6L) }
        repeat(200) { seed ->
            val base = queue(FeedMode.RANDOM, eligible, seed = seed.toLong())
            val avoided = base.first()
            val next = queue(FeedMode.RANDOM, eligible, avoidFirst = avoided, seed = seed.toLong() + 1000L)
            assertEquals(eligible.size, next.size)
            assertNotEquals("seed=$seed repeated $avoided", avoided, next.first())
        }
    }

    @Test
    fun randomCycle_singleUnwatchedAvoidedByPuttingWatchedFirst() {
        val onlyUnwatched = video(1L, watched = false)
        val watched = listOf(video(2L, watched = true), video(3L, watched = true))
        val result = queue(FeedMode.RANDOM, listOf(onlyUnwatched) + watched, avoidFirst = 1L, seed = 3L)

        assertEquals(3, result.size)
        assertNotEquals(1L, result.first())
        assertEquals(1L, result.last())
        assertEquals(setOf(1L, 2L, 3L), result.toSet())
    }

    @Test
    fun randomCycle_withOnlyOneEligibleVideo_repeatsItAtBoundary() {
        val only = listOf(video(9L))
        val result = queue(FeedMode.RANDOM, only, avoidFirst = 9L)
        assertEquals(listOf(9L), result)
    }

    // ------------------------------------------------------------------
    // UNWATCHED mode
    // ------------------------------------------------------------------

    @Test
    fun unwatchedMode_onlyContainsUnwatchedVideos() {
        val eligible = (1L..8L).map { video(it, watched = it % 2L == 0L) }
        val result = queue(FeedMode.UNWATCHED, eligible, seed = 11L)

        val expected = eligible.filter { !it.isWatched }.map { it.id }.toSet()
        assertEquals(expected, result.toSet())
        assertEquals(expected.size, result.size)
    }

    @Test
    fun unwatchedMode_avoidsRepeatingFirstVideoWhenMoreThanOneExists() {
        val eligible = (1L..5L).map { video(it) }
        repeat(50) { seed ->
            val first = queue(FeedMode.UNWATCHED, eligible, seed = seed.toLong()).first()
            val next = queue(FeedMode.UNWATCHED, eligible, avoidFirst = first, seed = seed.toLong())
            assertEquals(eligible.size, next.size)
            assertNotEquals(first, next.first())
        }
    }

    @Test
    fun unwatchedMode_isEmptyWhenEverythingIsWatched() {
        val eligible = (1L..4L).map { video(it, watched = true) }
        assertTrue(queue(FeedMode.UNWATCHED, eligible).isEmpty())
    }

    // ------------------------------------------------------------------
    // RECENTLY_WATCHED mode
    // ------------------------------------------------------------------

    @Test
    fun recentMode_ordersNewestWatchedFirstAndSkipsNeverWatched() {
        val eligible = listOf(
            video(1L, watched = true, lastWatchedAt = 100L),
            video(2L, watched = true, lastWatchedAt = 300L),
            video(3L, watched = false, lastWatchedAt = null),
            video(4L, watched = true, lastWatchedAt = 200L),
        )
        val result = queue(FeedMode.RECENTLY_WATCHED, eligible)
        assertEquals(listOf(2L, 4L, 1L), result)
    }

    @Test
    fun recentMode_avoidsRepeatingMostRecentVideo() {
        val eligible = listOf(
            video(1L, watched = true, lastWatchedAt = 300L),
            video(2L, watched = true, lastWatchedAt = 200L),
            video(3L, watched = true, lastWatchedAt = 100L),
        )
        val result = queue(FeedMode.RECENTLY_WATCHED, eligible, avoidFirst = 1L)
        assertNotEquals(1L, result.first())
        assertEquals(setOf(1L, 2L, 3L), result.toSet())
    }

    // ------------------------------------------------------------------
    // resolve()
    // ------------------------------------------------------------------

    @Test
    fun resolve_restoresPersistedCycleAndDropsRemovedVideos() {
        val eligible = (1L..5L).map { video(it) }
        val saved = FeedCycle(
            mode = FeedMode.RANDOM,
            currentId = 3L,
            remaining = listOf(4L, 99L, 1L),
            lastShownId = 3L,
        )

        val resolved = PlaybackPlanner.resolve(saved, FeedMode.RANDOM, eligible, Random(1L))

        assertEquals(3L, resolved.currentId)
        assertEquals(listOf(4L, 1L), resolved.remaining)
        assertEquals(FeedMode.RANDOM, resolved.mode)
    }

    @Test
    fun resolve_promotesFirstRemainingWhenCurrentWasRemoved() {
        val eligible = (1L..5L).map { video(it) }
        val saved = FeedCycle(
            mode = FeedMode.RANDOM,
            currentId = 99L,
            remaining = listOf(4L, 2L, 5L),
            lastShownId = 99L,
        )

        val resolved = PlaybackPlanner.resolve(saved, FeedMode.RANDOM, eligible, Random(1L))

        assertEquals(4L, resolved.currentId)
        assertEquals(listOf(2L, 5L), resolved.remaining)
        assertEquals(4L, resolved.lastShownId)
    }

    @Test
    fun resolve_ignoresCycleFromAnotherModeAndBuildsFreshQueue() {
        val eligible = (1L..6L).map { video(it, watched = it <= 2L) }
        val saved = FeedCycle(
            mode = FeedMode.RECENTLY_WATCHED,
            currentId = 1L,
            remaining = listOf(2L),
            lastShownId = 1L,
        )

        val resolved = PlaybackPlanner.resolve(saved, FeedMode.UNWATCHED, eligible, Random(5L))

        assertEquals(FeedMode.UNWATCHED, resolved.mode)
        val all = listOfNotNull(resolved.currentId) + resolved.remaining
        assertEquals(setOf(3L, 4L, 5L, 6L), all.toSet())
        assertEquals(4, all.size)
    }

    @Test
    fun resolve_buildsFullCycleFromScratchWhenNothingSaved() {
        val eligible = (1L..7L).map { video(it, watched = it % 2L == 0L) }
        val resolved = PlaybackPlanner.resolve(null, FeedMode.RANDOM, eligible, Random(9L))

        val all = listOfNotNull(resolved.currentId) + resolved.remaining
        assertEquals(eligible.size, all.size)
        assertEquals(eligible.map { it.id }.toSet(), all.toSet())
        assertEquals(resolved.currentId, resolved.lastShownId)
        assertEquals(FeedMode.RANDOM, resolved.mode)
    }

    @Test
    fun resolve_handlesEmptyLibraryGracefully() {
        val resolved = PlaybackPlanner.resolve(null, FeedMode.RANDOM, emptyList(), Random(1L))
        assertNull(resolved.currentId)
        assertTrue(resolved.remaining.isEmpty())
        assertNull(resolved.lastShownId)
    }

    @Test
    fun resolve_keepsLegacyCycleWithoutCurrentButWithRemaining() {
        val eligible = (1L..4L).map { video(it) }
        val saved = FeedCycle(
            mode = FeedMode.RANDOM,
            currentId = null,
            remaining = listOf(2L, 3L, 4L),
            lastShownId = 2L,
        )

        val resolved = PlaybackPlanner.resolve(saved, FeedMode.RANDOM, eligible, Random(1L))

        assertEquals(2L, resolved.currentId)
        assertEquals(listOf(3L, 4L), resolved.remaining)
    }

    // ------------------------------------------------------------------
    // extend()
    // ------------------------------------------------------------------

    @Test
    fun extend_doesNothingWhileCurrentCycleStillHasRemaining() {
        val eligible = (1L..4L).map { video(it) }
        val cycle = FeedCycle(mode = FeedMode.RANDOM, currentId = 1L, remaining = listOf(2L, 3L), lastShownId = 1L)

        val (updated, appended) = PlaybackPlanner.extend(cycle, eligible, Random(1L))

        assertTrue(appended.isEmpty())
        assertEquals(cycle, updated)
    }

    @Test
    fun extend_appendsAFreshFullCycleAtBoundaryWithoutRepeatingCurrent() {
        val eligible = (1L..6L).map { video(it, watched = it <= 3L) }
        val cycle = FeedCycle(mode = FeedMode.RANDOM, currentId = 5L, remaining = emptyList(), lastShownId = 5L)

        val (updated, appended) = PlaybackPlanner.extend(cycle, eligible, Random(3L))

        assertEquals(eligible.size, appended.size)
        assertEquals(eligible.map { it.id }.toSet(), appended.toSet())
        assertNotEquals(5L, appended.first())
        assertEquals(appended, updated.remaining)
        assertEquals(5L, updated.currentId)
    }

    @Test
    fun extend_returnsNothingWhenCurrentVideoIsNoLongerEligible() {
        val eligible = (1L..3L).map { video(it) }
        val cycle = FeedCycle(mode = FeedMode.RANDOM, currentId = 99L, remaining = emptyList(), lastShownId = 99L)

        val (_, appended) = PlaybackPlanner.extend(cycle, eligible, Random(1L))
        assertTrue(appended.isEmpty())
    }

    @Test
    fun extend_returnsNothingForEmptyCycle() {
        val eligible = (1L..3L).map { video(it) }
        val (_, appended) = PlaybackPlanner.extend(FeedCycle(mode = FeedMode.RANDOM), eligible, Random(1L))
        assertTrue(appended.isEmpty())
    }

    // ------------------------------------------------------------------
    // Whole-session simulation
    // ------------------------------------------------------------------

    @Test
    fun simulatedSessions_coverEveryVideoPerCycleWithoutAdjacentRepeats() {
        val random = Random(2026L)
        val eligible = (1L..9L).map { video(it, watched = it <= 3L) }
        val cycleSize = eligible.size

        var cycle = PlaybackPlanner.resolve(null, FeedMode.RANDOM, eligible, random)
        val history = ArrayList<Long>()
        history += cycle.currentId!!

        var guard = 0
        while (history.size < cycleSize * 4 && guard < 200) {
            guard++
            if (cycle.remaining.isNotEmpty()) {
                // Advance one page: the next remaining video becomes current.
                cycle = cycle.copy(
                    currentId = cycle.remaining.first(),
                    remaining = cycle.remaining.drop(1),
                    lastShownId = cycle.remaining.first(),
                )
            } else {
                val (extended, appended) = PlaybackPlanner.extend(cycle, eligible, random)
                assertTrue("expected a new cycle to be appended", appended.isNotEmpty())
                cycle = extended.copy(
                    currentId = appended.first(),
                    remaining = appended.drop(1),
                    lastShownId = appended.first(),
                )
            }
            history += cycle.currentId!!
        }

        assertEquals(cycleSize * 4, history.size)
        // No two consecutive pages show the same video.
        for (i in 1 until history.size) {
            assertNotEquals("adjacent repeat at $i", history[i - 1], history[i])
        }
        // Every consecutive block of N pages covers all eligible videos exactly once.
        history.chunked(cycleSize).forEachIndexed { index, chunk ->
            assertEquals("cycle $index is not a full permutation: $chunk", eligible.map { it.id }.toSet(), chunk.toSet())
        }
    }

    @Test
    fun simulatedRestart_continuesFromPersistedPosition() {
        val eligible = (1L..8L).map { video(it) }
        val first = PlaybackPlanner.resolve(null, FeedMode.RANDOM, eligible, Random(77L))

        // The viewer advances two pages, then the app process is recreated.
        val afterOne = first.copy(
            currentId = first.remaining[0],
            remaining = first.remaining.drop(1),
            lastShownId = first.remaining[0],
        )
        val afterTwo = afterOne.copy(
            currentId = afterOne.remaining[0],
            remaining = afterOne.remaining.drop(1),
            lastShownId = afterOne.remaining[0],
        )

        val restored = PlaybackPlanner.resolve(afterTwo, FeedMode.RANDOM, eligible, Random(12345L))

        assertEquals(afterTwo.currentId, restored.currentId)
        assertEquals(afterTwo.remaining, restored.remaining)
    }

    // ------------------------------------------------------------------
    // Eligibility, speeds, models
    // ------------------------------------------------------------------

    @Test
    fun eligibility_excludesIndividualAndFolderExclusions() {
        val all = listOf(
            video(1L),
            video(2L, excluded = true),
            video(3L, folderExcluded = true),
            video(4L, watched = true),
        )
        val eligible = all.filter { it.isEligibleForFeed }

        assertEquals(listOf(1L, 4L), eligible.map { it.id })
        assertFalse(all[1].isEligibleForFeed)
        assertFalse(all[2].isEligibleForFeed)
        assertTrue(all[3].isEligibleForFeed)
    }

    @Test
    fun normalizeSpeed_snapsToNearestSupportedValue() {
        assertEquals(0.75f, PlaybackPlanner.normalizeSpeed(0.1f), 0.0001f)
        assertEquals(0.75f, PlaybackPlanner.normalizeSpeed(0.85f), 0.0001f)
        assertEquals(1f, PlaybackPlanner.normalizeSpeed(0.95f), 0.0001f)
        assertEquals(1.25f, PlaybackPlanner.normalizeSpeed(1.2f), 0.0001f)
        assertEquals(1.5f, PlaybackPlanner.normalizeSpeed(1.4f), 0.0001f)
        assertEquals(2f, PlaybackPlanner.normalizeSpeed(1.9f), 0.0001f)
        assertEquals(2f, PlaybackPlanner.normalizeSpeed(5f), 0.0001f)
        assertEquals(listOf(0.75f, 1f, 1.25f, 1.5f, 2f), PlaybackPlanner.supportedSpeeds)
    }

    @Test
    fun resumePoint_onlyAppliesToPartiallyWatchedVideos() {
        val base = video(1L)
        assertFalse(base.copy(watchProgressMs = 0L).hasResumePoint)
        assertFalse(base.copy(watchProgressMs = 1_000L).hasResumePoint)
        assertTrue(base.copy(watchProgressMs = 5_000L).hasResumePoint)
        assertFalse(base.copy(watchProgressMs = 28_000L).hasResumePoint)
        assertFalse(base.copy(watchProgressMs = 5_000L, isWatched = true).hasResumePoint)
    }

    @Test
    fun title_stripsExtensionAndKeepsNamesWithoutOne() {
        assertEquals("clip_1", video(1L).title)
        assertEquals("family trip", video(1L).copy(displayName = "family trip").title)
        assertEquals("archive", video(1L).copy(displayName = "archive.tar").title)
        assertEquals("clip_1", video(1L).copy(displayName = "clip_1").title)
    }
}
