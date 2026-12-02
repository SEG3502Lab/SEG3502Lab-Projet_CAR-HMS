package CAR_HMS.infrastructure.web

import CAR_HMS.application.dtos.queries.TrailUsageReportQuery
import CAR_HMS.application.dtos.results.TrailUsageReportResponse
import CAR_HMS.application.usecases.GenerateTrailUsageReport
import org.springframework.context.annotation.Profile
import org.springframework.security.core.Authentication
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@Profile("!contracts")
class ReportController(private val report: GenerateTrailUsageReport) {

    @GetMapping("/api/admin/reports/trail-usage")
    @Transactional
    fun trailUsage(
        @RequestParam trailId: String,
        @RequestParam from: LocalDate,
        @RequestParam to: LocalDate,
        authentication: Authentication
    ): TrailUsageReportResponse =
        report.generate(TrailUsageReportQuery(authentication.name, trailId, from, to))
}
