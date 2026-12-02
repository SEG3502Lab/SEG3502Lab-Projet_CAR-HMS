package CAR_HMS.application.dtos.results

import java.time.LocalDate

data class TrailUsageReportResponse(
    val trailId: String,
    val trailName: String,
    val from: LocalDate,
    val to: LocalDate,
    val hikeCount: Int,
    val participantCount: Int,
    val cancelledHikeCount: Int
)
