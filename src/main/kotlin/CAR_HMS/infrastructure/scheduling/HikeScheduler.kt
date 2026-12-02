package CAR_HMS.infrastructure.scheduling

import CAR_HMS.application.dtos.queries.CloseHikeQuery
import CAR_HMS.application.dtos.queries.SendHikeReminderQuery
import CAR_HMS.application.usecases.CloseHike
import CAR_HMS.application.usecases.SendHikeReminder
import CAR_HMS.application.usecases.implementation.HikeAutomation
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

@Configuration
@EnableScheduling
@Profile("!contracts")
class SchedulingConfiguration

data class SchedulerRun(val closed: Int, val reminded: Int, val completed: Int)

@Component
@Profile("!contracts")
class HikeScheduler(
    private val automation: HikeAutomation,
    private val closeHike: CloseHike,
    private val sendReminder: SendHikeReminder,
    private val transactions: TransactionTemplate
) {

    private val logger = LoggerFactory.getLogger(HikeScheduler::class.java)

    @Scheduled(
        fixedDelayString = "\${carhms.scheduler.delay-ms:60000}",
        initialDelayString = "\${carhms.scheduler.delay-ms:60000}"
    )
    fun tick() {
        runDueActions()
    }

    /** Chaque randonnée a sa propre transaction : un échec n'interrompt pas les autres. */
    fun runDueActions(): SchedulerRun = SchedulerRun(
        closed = forEach(automation.dueForClosing(), "fermeture") {
            closeHike.closeHike(CloseHikeQuery(it))
        },
        reminded = forEach(automation.dueForReminder(), "rappel") {
            sendReminder.sendHikeReminder(SendHikeReminderQuery(it))
        },
        completed = forEach(automation.dueForCompletion(), "fin") {
            automation.complete(it)
        }
    )

    private fun forEach(hikeIds: List<String>, label: String, action: (String) -> Unit): Int =
        hikeIds.count { id ->
            runCatching { transactions.executeWithoutResult { action(id) } }
                .onFailure { logger.warn("Action planifiée « {} » refusée pour {} : {}", label, id, it.message) }
                .isSuccess
        }
}
