package CAR_HMS.infrastructure.web

import CAR_HMS.application.dtos.queries.CancelHikeQuery
import CAR_HMS.application.dtos.queries.CancelSignUpQuery
import CAR_HMS.application.dtos.queries.SignUpForHikeQuery
import CAR_HMS.application.dtos.results.MemberHike
import CAR_HMS.application.usecases.CancelHike
import CAR_HMS.application.usecases.CancelSignUp
import CAR_HMS.application.usecases.SignUpForHike
import CAR_HMS.application.usecases.implementation.HikeConsultation
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
@Profile("!contracts")
class SignUpController(
    private val consultation: HikeConsultation,
    private val signUpForHike: SignUpForHike,
    private val cancelSignUp: CancelSignUp,
    private val cancelHike: CancelHike
) {

    @GetMapping("/hikes/member")
    @Transactional
    fun memberHikes(): List<MemberHike> = consultation.listForCurrentUser()

    @PostMapping("/hikes/{hikeId}/signups")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    fun signUp(@PathVariable hikeId: String, authentication: Authentication): Map<String, String> =
        mapOf("signUpId" to signUpForHike.signUpForHike(SignUpForHikeQuery(hikeId, authentication.name)))

    @DeleteMapping("/signups/{signUpId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun cancel(@PathVariable signUpId: String, authentication: Authentication) {
        cancelSignUp.cancelSignUp(CancelSignUpQuery(signUpId, authentication.name))
    }

    @PostMapping("/hikes/{hikeId}/cancellation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    fun cancelHike(
        @PathVariable hikeId: String,
        @RequestBody request: CancellationRequest,
        authentication: Authentication
    ) {
        cancelHike.cancelHike(CancelHikeQuery(hikeId, authentication.name, request.reason))
    }
}

data class CancellationRequest(val reason: String)
