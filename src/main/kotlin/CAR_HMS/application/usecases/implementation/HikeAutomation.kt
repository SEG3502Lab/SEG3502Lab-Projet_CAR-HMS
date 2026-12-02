package CAR_HMS.application.usecases.implementation

import CAR_HMS.application.services.TimeService
import CAR_HMS.domain.hikes.HikeId
import CAR_HMS.domain.hikes.HikeRepository
import CAR_HMS.domain.hikes.HikeStatus
import CAR_HMS.domain.hikes.HikesFacade
import org.springframework.stereotype.Service
import java.time.Duration

/** Détermine les actions échues ; le déclencheur (planificateur) reste dans l'infrastructure. */
@Service
class HikeAutomation(
    private val hikes: HikeRepository,
    private val hikesFacade: HikesFacade,
    private val time: TimeService
) {

    fun dueForClosing(): List<String> {
        val now = time.now()
        return listOf(HikeStatus.OPEN, HikeStatus.FULL)
            .flatMap { hikes.findByStatus(it) }
            .filter { !now.isBefore(it.schedule.registrationDeadline) }
            .map { it.id.value }
    }

    fun dueForReminder(): List<String> {
        val now = time.now()
        return listOf(HikeStatus.OPEN, HikeStatus.FULL, HikeStatus.CLOSED)
            .flatMap { hikes.findByStatus(it) }
            .filter {
                !it.reminderSent &&
                    it.schedule.startDateTime.isAfter(now) &&
                    !it.schedule.startDateTime.isAfter(now.plus(REMINDER_WINDOW))
            }
            .map { it.id.value }
    }

    fun dueForCompletion(): List<String> {
        val now = time.now()
        return listOf(HikeStatus.OPEN, HikeStatus.FULL, HikeStatus.CLOSED)
            .flatMap { hikes.findByStatus(it) }
            .filter { !now.isBefore(it.schedule.startDateTime.plus(it.schedule.expectedDuration)) }
            .map { it.id.value }
    }

    fun complete(hikeId: String) = hikesFacade.completeHike(HikeId(hikeId), time.now())

    private companion object {
        val REMINDER_WINDOW: Duration = Duration.ofHours(24)
    }
}
