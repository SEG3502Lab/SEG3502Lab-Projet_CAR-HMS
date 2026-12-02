package CAR_HMS.application.usecases.implementation

import CAR_HMS.application.dtos.results.MemberHike
import CAR_HMS.application.services.TimeService
import CAR_HMS.domain.authentication.AuthenticationFacade
import CAR_HMS.domain.hikes.Hike
import CAR_HMS.domain.hikes.HikeRepository
import CAR_HMS.domain.hikes.HikeStatus
import CAR_HMS.domain.hikes.HikesFacade
import CAR_HMS.domain.members.HikerId
import CAR_HMS.domain.members.MembersFacade
import CAR_HMS.domain.trails.TrailsFacade
import org.springframework.stereotype.Service

/** Lecture des randonnées selon l'utilisateur connecté, y compris les randonnées complètes. */
@Service
class HikeConsultation(
    private val access: AccessControl,
    private val authentication: AuthenticationFacade,
    private val members: MembersFacade,
    private val trails: TrailsFacade,
    private val hikes: HikeRepository,
    private val hikesFacade: HikesFacade,
    private val time: TimeService
) {

    fun listForCurrentUser(): List<MemberHike> {
        val email = access.requireLoggedIn()
        val administrator = authentication.isAdministrator(email)
        val hikerId = members.findHikerId(email)
        val skillRank = hikerId?.let { members.getProfile(email).skillLevel.rank }

        return listOf(HikeStatus.OPEN, HikeStatus.FULL, HikeStatus.CLOSED)
            .flatMap { hikes.findByStatus(it) }
            .filter { administrator || it.status != HikeStatus.CLOSED || involves(it, hikerId) }
            .sortedBy { it.schedule.startDateTime }
            .map { toView(it, hikerId, skillRank, administrator) }
    }

    private fun involves(hike: Hike, hikerId: HikerId?): Boolean =
        hikerId != null &&
            (hike.organizerId == hikerId || hike.signUps.any { it.hikerId == hikerId && it.isActive })

    private fun toView(hike: Hike, hikerId: HikerId?, skillRank: Int?, administrator: Boolean): MemberHike {
        val trail = trails.getTrail(hike.trailId)
        val signUp = hike.signUps.firstOrNull { it.hikerId == hikerId && it.isActive }
        val now = time.now()
        val acceptsChanges = (hike.status == HikeStatus.OPEN || hike.status == HikeStatus.FULL) &&
            now.isBefore(hike.schedule.registrationDeadline)

        return MemberHike(
            hikeId = hike.id.value,
            title = hike.title,
            description = hike.description,
            trailName = trail.name,
            trailhead = trail.trailhead,
            difficulty = trail.difficulty.label,
            startDateTime = hike.schedule.startDateTime,
            registrationDeadline = hike.schedule.registrationDeadline,
            status = hike.status.label,
            remainingSpots = hike.remainingSpots,
            reminderSent = hike.reminderSent,
            signUpId = signUp?.id?.value,
            signUpStatus = signUp?.status?.label,
            waitlistPosition = signUp?.waitlistPosition,
            canSignUp = acceptsChanges && signUp == null && skillRank != null &&
                hikesFacade.matchesSkill(skillRank, trail.difficulty),
            canCancelSignUp = acceptsChanges && signUp != null,
            canCancelHike = (administrator || hike.organizerId == hikerId) &&
                now.isBefore(hike.schedule.startDateTime)
        )
    }
}
