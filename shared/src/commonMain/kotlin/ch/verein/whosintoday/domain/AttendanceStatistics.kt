package ch.verein.whosintoday.domain

import kotlin.math.roundToInt

internal fun attendancePercentage(present: Int, total: Int): Int? = if (total == 0) {
    null
} else {
    (100.0 * present / total).roundToInt()
}

internal class MemberAttendance(completedEvents: List<Event>, memberId: Long) {
    private val eligible = completedEvents.filter { memberId in it.attendance }
    val present = eligible.filter { it.attendance[memberId] == true }
    val absent = eligible.filter { it.attendance[memberId] == false }
    val percentage = attendancePercentage(present.size, eligible.size)
}

internal data class MemberAttendanceStatistic(val member: Member, val present: Int, val total: Int) {
    val percentage = attendancePercentage(present, total)
}

internal fun memberAttendanceRanking(events: List<Event>, members: List<Member>): List<MemberAttendanceStatistic> {
    val completed = events.filter(Event::closed)
    return members.map { member ->
        val history = MemberAttendance(completed, member.id)
        MemberAttendanceStatistic(member, history.present.size, history.present.size + history.absent.size)
    }.sortedWith(
        compareByDescending<MemberAttendanceStatistic> { if (it.total == 0) -1.0 else it.present.toDouble() / it.total }
            .thenBy { it.member.name.lowercase() }
            .thenBy { it.member.id },
    )
}
