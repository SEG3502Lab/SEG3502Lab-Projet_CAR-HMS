package CAR_HMS.application.usecases

import CAR_HMS.application.dtos.queries.TrailUsageReportQuery
import CAR_HMS.application.dtos.results.TrailUsageReportResponse

interface GenerateTrailUsageReport {
    fun generate(query: TrailUsageReportQuery): TrailUsageReportResponse
}
