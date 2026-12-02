package CAR_HMS.infrastructure.services

import CAR_HMS.domain.common.Difficulty
import CAR_HMS.domain.trails.OpeningSeason
import CAR_HMS.domain.trails.Trail
import CAR_HMS.domain.trails.TrailId
import CAR_HMS.infrastructure.persistence.repositories.TrailRepositoryAdapter
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.core.io.ClassPathResource
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.text.Normalizer
import java.time.Duration
import java.time.MonthDay

/**
 * Réplique les sentiers de randonnée du parc de la Gatineau publiés par la CCN
 * (« Paths and Trails », Licence du gouvernement ouvert - Canada). Si l'API ne répond pas,
 * les sentiers déjà persistés sont conservés ; une base vide est remplie depuis la copie locale.
 */
@Component
@Profile("!contracts & !local-dev")
class NccTrailSynchronizer(
    private val trails: TrailRepositoryAdapter,
    @Value("\${carhms.ncc.url:https://services2.arcgis.com/WLyMuW006nKOfa5Z/arcgis/rest/services/NCC_Paths_and_Trails/FeatureServer/1/query}")
    private val url: String
) : ApplicationRunner {

    private val logger = LoggerFactory.getLogger(NccTrailSynchronizer::class.java)
    private val timeout = Duration.ofSeconds(10)
    private val client = HttpClient.newBuilder().connectTimeout(timeout).build()
    private val json = JsonMapper.builder().build()

    override fun run(args: ApplicationArguments) = synchronize()

    @Scheduled(cron = "\${carhms.ncc.cron:0 0 3 * * *}", zone = "America/Toronto")
    fun synchronize() {
        val published = runCatching { parse(download()) }
            .onFailure { logger.warn("API de la CCN indisponible : {}", it.toString()) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }

        val replica = published
            ?: if (trails.findAll().isEmpty()) {
                parse(ClassPathResource("ncc/gatineau-trails.json").inputStream.use { String(it.readBytes()) })
            } else {
                return
            }

        replica.forEach(trails::save)
        logger.info("{} sentiers de la CCN enregistrés", replica.size)
    }

    private fun download(): String {
        fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8)
        val where = "PORTFOLIO='Gatineau Park / Parc de la Gatineau' AND HIKING='Y'"
        val uri = URI.create(
            "$url?where=${encode(where)}&outFields=TRAIL_NAME,TRAIL_NAME_FR,DIFFICULTY,SEASON,SECTOR" +
                "&returnGeometry=false&resultRecordCount=2000&f=json"
        )
        val response = client.send(
            HttpRequest.newBuilder(uri).timeout(timeout).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        )
        check(response.statusCode() == 200) { "HTTP ${response.statusCode()}" }
        return response.body()
    }

    private data class Segment(val name: String, val difficulty: String, val season: String, val sector: String)

    /** Un sentier publié en plusieurs segments devient un seul agrégat. */
    private fun parse(body: String): List<Trail> {
        val features = json.readTree(body).path("features")
        val segments = (0 until features.size()).mapNotNull { index ->
            val attributes = features.path(index).path("attributes")
            fun read(field: String) = attributes.path(field).asString("").trim()
            val name = read("TRAIL_NAME_FR").ifBlank { read("TRAIL_NAME") }
            if (name.isBlank() || name == "N/A") null
            else Segment(name, read("DIFFICULTY"), read("SEASON"), read("SECTOR"))
        }

        return segments.groupBy { slug(it.name) }.map { (slug, parts) ->
            val name = parts.first().name.let { if (it.first().isDigit()) "Sentier $it" else it }
            val sector = parts.map { it.sector }.firstOrNull { it.isNotBlank() && it != "N/A" }
            Trail(
                id = TrailId("NCC-$slug"),
                name = name,
                difficulty = parts.mapNotNull { difficulty(it.difficulty) }.maxByOrNull { it.rank }
                    ?: Difficulty.MODERATE,
                hikingAllowed = true,
                season = season(parts.map { it.season }),
                trailhead = "Départ du sentier $name" +
                    (sector?.let { ", secteur ${it.lowercase()}" } ?: "") + ", parc de la Gatineau"
            )
        }
    }

    private fun difficulty(value: String): Difficulty? = when {
        value.startsWith("Easy") -> Difficulty.EASY
        value.startsWith("Most") -> Difficulty.VERY_HARD
        value.startsWith("Difficult") -> Difficulty.HARD
        else -> null
    }

    /** La CCN ne publie qu'une saison qualitative : les dates sont des hypothèses (H27). */
    private fun season(values: List<String>): OpeningSeason = when {
        values.all { it.startsWith("Summer") } -> OpeningSeason(MonthDay.of(5, 1), MonthDay.of(10, 31))
        values.all { it.startsWith("Winter") } -> OpeningSeason(MonthDay.of(12, 1), MonthDay.of(3, 31))
        else -> OpeningSeason(MonthDay.of(1, 1), MonthDay.of(12, 31))
    }

    private fun slug(name: String): String =
        Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
}
