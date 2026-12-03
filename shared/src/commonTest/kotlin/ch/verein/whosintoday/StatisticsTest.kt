package ch.verein.whosintoday

import ch.verein.whosintoday.domain.Event
import ch.verein.whosintoday.domain.Member
import ch.verein.whosintoday.domain.MemberAttendanceStatistic
import ch.verein.whosintoday.ui.EventStatistic
import ch.verein.whosintoday.ui.StatisticsSelection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StatisticsTest {
    @Test
    fun rankingIncludesAllMembersAndUsesOnlyCompletedEventsOnTheirRoster() {
        val archived = Member(1, "Zoe", active = false)
        val occasional = Member(2, "Amélie")
        val absent = Member(3, "Jonas")
        val noHistory = Member(4, "Lea")
        val members = listOf(noHistory, absent, occasional, archived)
        val first = Event("2026-10-21", mapOf(1L to true, 2L to true, 3L to false), closed = true)
        val second = Event("2026-11-04", mapOf(2L to false), closed = true)
        val open = Event("2026-11-18", mapOf(1L to false, 3L to true, 4L to true))

        val state = StatisticsSelection().view(listOf(open, second, first), members)

        assertEquals(
            listOf(
                MemberAttendanceStatistic(archived, 1, 1),
                MemberAttendanceStatistic(occasional, 1, 2),
                MemberAttendanceStatistic(absent, 0, 1),
                MemberAttendanceStatistic(noHistory, 0, 0),
            ),
            state.ranking,
        )
        assertEquals(listOf(100, 50, 0, null), state.ranking.map { it.percentage })
        val corrected = first.copy(attendance = first.attendance + (archived.id to false))
        val updated = StatisticsSelection().view(listOf(open, second, corrected), members)
        assertEquals(occasional, updated.ranking.first().member)
        assertEquals(0, updated.ranking.find { it.member == archived }?.percentage)
        assertEquals(emptyList(), StatisticsSelection().view(emptyList(), emptyList()).ranking)
    }

    @Test
    fun rankingBreaksEqualRatesByNameThenIdIncludingMembersWithoutHistory() {
        val first = Member(1, "Alex")
        val second = Member(2, "alex")
        val third = Member(3, "Zoe")
        val noHistory = Member(4, "Aaron")
        val otherNoHistory = Member(5, "Bea")
        val event = Event("2026-11-04", mapOf(1L to true, 2L to true, 3L to true), closed = true)

        val state = StatisticsSelection().view(listOf(event), listOf(otherNoHistory, third, second, noHistory, first))

        assertEquals(listOf(first, second, third, noHistory, otherNoHistory), state.ranking.map { it.member })
    }

    @Test
    fun rankingComparesUnroundedRatesRatherThanDisplayedPercentages() {
        val lower = Member(1, "Amélie")
        val higher = Member(2, "Zoe")
        val events = (0 until 301).map { index ->
            Event(
                date = "${2000 + index}-01-01",
                attendance = buildMap {
                    put(higher.id, index < 201)
                    if (index < 3) put(lower.id, index < 2)
                },
                closed = true,
            )
        }

        val state = StatisticsSelection().view(events, listOf(lower, higher))

        assertEquals(listOf(67, 67), state.ranking.map { it.percentage })
        assertEquals(listOf(higher, lower), state.ranking.map { it.member })
    }

    @Test
    fun historyExcludesOpenEventsAndEventsOutsideTheMemberRoster() {
        val member = Member(1, "Amélie Rey", active = false)
        val other = Member(2, "Jonas Berger")
        val present = Event("2026-10-21", mapOf(member.id to true, other.id to true), closed = true)
        val absent = Event("2026-11-04", mapOf(member.id to false), closed = true)
        val outsideRoster = Event("2026-11-11", mapOf(other.id to true), closed = true)
        val open = Event("2026-11-18", mapOf(member.id to true))
        val selection = StatisticsSelection(query = " AMÉ ", memberId = member.id)

        val state = selection.view(listOf(present, open, outsideRoster, absent), listOf(member, other))

        assertEquals(listOf(member), state.matches)
        val history = assertNotNull(state.history)
        assertEquals(listOf(present), history.present)
        assertEquals(listOf(absent), history.absent)
        assertEquals(50, history.percentage)
        assertEquals(75, state.overallPercentage)
        assertEquals(
            listOf(
                EventStatistic(outsideRoster.date, 1, 100),
                EventStatistic(absent.date, 0, 0),
                EventStatistic(present.date, 2, 100),
            ),
            state.events,
        )
    }

    @Test
    fun chartUsesEachEventsRosterAndLeavesUndefinedRatesBlank() {
        val member = Member(1, "Amélie Rey")
        val empty = Event("2026-10-21", emptyMap(), closed = true)
        val attended = Event("2026-11-04", mapOf(2L to true, 3L to true, 4L to false), closed = true)

        val state = StatisticsSelection(memberId = member.id).view(listOf(empty, attended), listOf(member))

        assertEquals(3, state.axisMax)
        assertEquals(67, state.overallPercentage)
        assertNull(StatisticsSelection().view(listOf(empty), emptyList()).overallPercentage)
        assertEquals(listOf(EventStatistic(attended.date, 2, 67), EventStatistic(empty.date, 0, null)), state.events)
        assertNull(assertNotNull(state.history).percentage)
    }
}
