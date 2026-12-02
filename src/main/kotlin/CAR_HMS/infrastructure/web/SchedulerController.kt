package CAR_HMS.infrastructure.web

import CAR_HMS.application.dtos.queries.CloseHikeQuery
import CAR_HMS.application.dtos.queries.SendHikeReminderQuery
import CAR_HMS.application.usecases.CloseHike
import CAR_HMS.application.usecases.SendHikeReminder
import CAR_HMS.infrastructure.scheduling.HikeScheduler
import CAR_HMS.infrastructure.scheduling.SchedulerRun
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

/** Déclenchement manuel, réservé à l'administrateur, pour les tests et la démonstration. */
@RestController
@RequestMapping("/api/admin")
@Profile("!contracts")
class SchedulerController(
    private val scheduler: HikeScheduler,
    private val closeHike: CloseHike,
    private val sendReminder: SendHikeReminder
) {

    @PostMapping("/scheduler/run")
    fun run(): SchedulerRun = scheduler.runDueActions()

    @PostMapping("/hikes/{hikeId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun close(@PathVariable hikeId: String) {
        closeHike.closeHike(CloseHikeQuery(hikeId))
    }

    @PostMapping("/hikes/{hikeId}/reminder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun remind(@PathVariable hikeId: String) {
        sendReminder.sendHikeReminder(SendHikeReminderQuery(hikeId))
    }
}
