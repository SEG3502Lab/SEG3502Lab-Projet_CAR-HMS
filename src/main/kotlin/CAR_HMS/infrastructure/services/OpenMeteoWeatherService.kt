package CAR_HMS.infrastructure.services

import CAR_HMS.application.services.WeatherService
import CAR_HMS.application.services.WeatherServiceUnavailableException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.LocalDate

/**
 * Prévisions Open-Meteo (gratuit, sans clé). La CCN ne publie pas les coordonnées des
 * points de départ : la prévision porte sur le parc de la Gatineau.
 */
@Component
@Profile("!contracts")
class OpenMeteoWeatherService(
    @Value("\${carhms.weather.url:https://api.open-meteo.com/v1/forecast}")
    private val url: String
) : WeatherService {

    private val logger = LoggerFactory.getLogger(OpenMeteoWeatherService::class.java)
    private val timeout = Duration.ofSeconds(5)
    private val client = HttpClient.newBuilder().connectTimeout(timeout).build()
    private val json = JsonMapper.builder().build()

    override fun forecast(location: String, date: LocalDate): String =
        try {
            val uri = URI.create(
                "$url?latitude=45.51&longitude=-75.85&daily=weather_code" +
                    "&timezone=America%2FToronto&start_date=$date&end_date=$date"
            )
            val response = client.send(
                HttpRequest.newBuilder(uri).timeout(timeout).GET().build(),
                HttpResponse.BodyHandlers.ofString()
            )
            check(response.statusCode() == 200) { "HTTP ${response.statusCode()}" }
            val code = json.readTree(response.body()).path("daily").path("weather_code").path(0)
            check(code.isNumber) { "réponse sans prévision" }
            condition(code.asInt())
        } catch (exception: Exception) {
            if (exception is InterruptedException) Thread.currentThread().interrupt()
            logger.warn("Service météo indisponible : {}", exception.toString())
            throw WeatherServiceUnavailableException()
        }

    /** Codes météo de l'OMM. */
    private fun condition(code: Int): String = when (code) {
        in 51..67, in 80..82, in 95..99 -> "pluie"
        in 71..77, 85, 86 -> "neige"
        else -> "dégagé"
    }
}
