package io.github.michaelsibony.planning

import com.fasterxml.jackson.databind.ObjectMapper
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.intervention.AffectationRequete
import io.github.michaelsibony.planning.intervention.ChangementStatutRequete
import io.github.michaelsibony.planning.intervention.InterventionCreation
import io.github.michaelsibony.planning.intervention.InterventionReponse
import io.github.michaelsibony.planning.intervention.InterventionRepository
import io.github.michaelsibony.planning.technicien.TechnicienCreation
import io.github.michaelsibony.planning.technicien.TechnicienReponse
import io.github.michaelsibony.planning.technicien.TechnicienRepository
import org.junit.jupiter.api.AfterEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.Duration
import java.time.Instant
import java.util.UUID

/** Base des tests d'intégration : contexte Spring complet, base H2 créée par Flyway, vidée après chaque test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class TestIntegration {
    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var json: ObjectMapper

    @Autowired
    lateinit var interventionRepository: InterventionRepository

    @Autowired
    lateinit var technicienRepository: TechnicienRepository

    @AfterEach
    fun viderLaBase() {
        interventionRepository.deleteAllInBatch()
        technicienRepository.deleteAllInBatch()
    }

    /** Instant situé `nombre` heures après le lundi 14 décembre 2026 à minuit (UTC). */
    fun heure(nombre: Int): Instant = LUNDI.plus(Duration.ofHours(nombre.toLong()))

    fun corps(objet: Any): String = json.writeValueAsString(objet)

    fun creerTechnicien(
        matricule: String,
        competences: Set<String> = emptySet(),
    ): TechnicienReponse {
        val requete =
            TechnicienCreation(
                nom = "Technicien $matricule",
                matricule = matricule,
                competences = competences,
            )
        return envoyer(mockMvc.post("/api/techniciens") { jsonDe(requete) })
    }

    fun creerIntervention(
        debut: Int,
        fin: Int,
        competence: String? = null,
    ): InterventionReponse {
        val requete =
            InterventionCreation(
                titre = "Remplacement d'un chauffe-eau",
                adresse = "12 rue des Artisans",
                debut = heure(debut),
                fin = heure(fin),
                competenceRequise = competence,
            )
        return envoyer(mockMvc.post("/api/interventions") { jsonDe(requete) })
    }

    fun affecter(
        interventionId: UUID,
        technicienId: UUID,
    ): ResultActionsDsl =
        mockMvc.put("/api/interventions/$interventionId/affectation") {
            jsonDe(AffectationRequete(technicienId))
        }

    fun changerStatut(
        interventionId: UUID,
        statut: StatutIntervention,
    ): ResultActionsDsl =
        mockMvc.patch("/api/interventions/$interventionId/statut") {
            jsonDe(ChangementStatutRequete(statut))
        }

    private fun MockHttpServletRequestDsl.jsonDe(objet: Any) {
        contentType = MediaType.APPLICATION_JSON
        content = corps(objet)
    }

    private inline fun <reified T> envoyer(resultat: ResultActionsDsl): T =
        resultat
            .andExpect { status { isCreated() } }
            .lire(json)

    companion object {
        val LUNDI: Instant = Instant.parse("2026-12-14T00:00:00Z")
    }
}
