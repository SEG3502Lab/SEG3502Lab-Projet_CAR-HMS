package CAR_HMS.application.usecases.implementation

import CAR_HMS.application.dtos.queries.TrailUsageReportQuery
import CAR_HMS.application.dtos.results.TrailUsageReportResponse
import CAR_HMS.application.services.TimeService
import CAR_HMS.application.usecases.GenerateTrailUsageReport
import CAR_HMS.domain.hikes.HikeRepository
import CAR_HMS.domain.hikes.HikeStatus
import CAR_HMS.domain.reports.HikeUsageRecord
import CAR_HMS.domain.reports.ReportPeriod
import CAR_HMS.domain.reports.ReportsFacade
import CAR_HMS.domain.trails.TrailId
import CAR_HMS.domain.trails.TrailsFacade
import org.springframework.stereotype.Service

@Service
class GenerateTrailUsageReportImpl(
    private val access: AccessControl,
    private val trails: TrailsFacade,
    private val hikes: HikeRepository,
    private val reports: ReportsFacade,
    private val time: TimeService
) : GenerateTrailUsageReport {

    override fun generate(query: TrailUsageReportQuery): TrailUsageReportResponse {
        access.requireAdministrator(query.adminEmail)
        val trail = trails.getTrail(TrailId(query.trailId))
        val now = time.now()

        // Seules les sorties déjà parties ou annulées comptent comme utilisation.
        val records = HikeStatus.entries
            .flatMap { hikes.findByStatus(it) }
            .filter { it.trailId == trail.id }
            .filter { it.status == HikeStatus.CANCELLED || !it.schedule.startDateTime.isAfter(now) }
            .map {
                HikeUsageRecord(
                    it.schedule.startDateTime.toLocalDate(),
                    it.confirmedHikerIds.size,
                    it.status == HikeStatus.CANCELLED
                )
            }

        val report = reports.trailUsageReport(trail.id, ReportPeriod(query.from, query.to), records)

        return TrailUsageReportResponse(
            trail.id.value, trail.name, query.from, query.to,
            report.hikeCount, report.participantCount, report.cancelledHikeCount
        )
    }
}
