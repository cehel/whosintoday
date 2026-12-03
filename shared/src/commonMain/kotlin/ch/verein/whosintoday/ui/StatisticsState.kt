package ch.verein.whosintoday.ui

import ch.verein.whosintoday.domain.Event
import ch.verein.whosintoday.domain.Member
import ch.verein.whosintoday.domain.MemberAttendance
import ch.verein.whosintoday.domain.MemberAttendanceStatistic
import ch.verein.whosintoday.domain.attendancePercentage
import ch.verein.whosintoday.domain.memberAttendanceRanking
import org.jetbrains.compose.resources.StringResource
import whosintoday.shared.generated.resources.Res
import whosintoday.shared.generated.resources.events
import whosintoday.shared.generated.resources.people
import whosintoday.shared.generated.resources.ranking

internal enum class StatisticsPanel(val label: StringResource) {
    Events(Res.string.events),
    People(Res.string.people),
    Ranking(Res.string.ranking),
}

internal data class StatisticsSelection(
    val panel: StatisticsPanel = StatisticsPanel.Events,
    val query: String = "",
    val memberId: Long? = null,
) {
    fun view(events: List<Event>, sortedMembers: List<Member>): StatisticsViewState {
        val completed = events.filter(Event::closed).sortedByDescending(Event::date)
        val member = sortedMembers.find { it.id == memberId }
        val name = query.trim()
        val matches = if (name.isEmpty()) emptyList() else sortedMembers.filter { it.name.contains(name, ignoreCase = true) }
        return StatisticsViewState(
            panel = panel,
            query = query,
            matches = matches,
            member = member,
            history = member?.let { MemberAttendance(completed, it.id) },
            events = completed.map { EventStatistic(it.date, it.present, attendancePercentage(it.present, it.total)) },
            axisMax = completed.maxOfOrNull(Event::total) ?: 0,
            overallPercentage = attendancePercentage(completed.sumOf(Event::present), completed.sumOf(Event::total)),
            ranking = memberAttendanceRanking(completed, sortedMembers),
        )
    }
}

internal data class StatisticsViewState(
    val panel: StatisticsPanel,
    val query: String,
    val matches: List<Member>,
    val member: Member?,
    val history: MemberAttendance?,
    val events: List<EventStatistic>,
    val axisMax: Int,
    val overallPercentage: Int?,
    val ranking: List<MemberAttendanceStatistic>,
)

internal data class EventStatistic(val date: String, val present: Int, val percentage: Int?)
