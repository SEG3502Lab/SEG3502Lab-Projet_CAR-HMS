package CAR_HMS.application.dtos.queries

import java.time.LocalDate

data class TrailUsageReportQuery(
    val adminEmail: String,
    val trailId: String,
    val from: LocalDate,
    val to: LocalDate
)
