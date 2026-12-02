package CAR_HMS.infrastructure.services

import CAR_HMS.application.services.EmailService
import CAR_HMS.domain.notifications.EmailMessage
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Envoi SMTP. Une panne ne fait jamais échouer le cas d'utilisation : le message est mis
 * en file d'attente (en mémoire) puis réessayé.
 */
@Component
@Profile("!contracts")
class SmtpEmailService(
    private val sender: JavaMailSender,
    @Value("\${carhms.mail.from:no-reply@carhms.ca}")
    private val from: String
) : EmailService {

    private val logger = LoggerFactory.getLogger(SmtpEmailService::class.java)
    private val pending = ConcurrentLinkedQueue<EmailMessage>()

    override fun send(message: EmailMessage) {
        if (!deliver(message)) pending.add(message)
    }

    @Scheduled(fixedDelayString = "\${carhms.mail.retry-ms:60000}")
    fun retryPending() {
        repeat(pending.size) {
            val message = pending.poll() ?: return
            send(message)
        }
    }

    private fun deliver(message: EmailMessage): Boolean =
        try {
            sender.send(
                SimpleMailMessage().apply {
                    this.from = this@SmtpEmailService.from
                    setTo(message.recipient)
                    subject = message.subject
                    text = message.body
                }
            )
            true
        } catch (exception: MailException) {
            logger.warn("Service de courriel indisponible, nouvel essai prévu : {}", exception.message)
            false
        }
}
