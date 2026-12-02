package CAR_HMS.application.dtos.results

import java.time.LocalDateTime

/** Vue d'une randonnée pour l'utilisateur connecté. */
data class MemberHike(
    val hikeId: String,
    val title: String,
    val description: String,
    val trailName: String,
    val trailhead: String,
    val difficulty: String,
    val startDateTime: LocalDateTime,
    val registrationDeadline: LocalDateTime,
    val status: String,
    val remainingSpots: Int,
    val reminderSent: Boolean,
    val signUpId: String?,
    val signUpStatus: String?,
    val waitlistPosition: Int?,
    val canSignUp: Boolean,
    val canCancelSignUp: Boolean,
    val canCancelHike: Boolean
)
