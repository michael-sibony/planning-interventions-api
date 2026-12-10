package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.TestIntegration
import io.github.michaelsibony.planning.domaine.StatutIntervention.ANNULEE
import io.github.michaelsibony.planning.domaine.StatutIntervention.EN_COURS
import io.github.michaelsibony.planning.domaine.StatutIntervention.TERMINEE
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.util.UUID

class InterventionApiTest : TestIntegration() {
    @Test
    fun `cree une intervention a planifier`() {
        mockMvc
            .post("/api/interventions") {
                contentType = MediaType.APPLICATION_JSON
                content =
                    corps(
                        InterventionCreation(
                            titre = "Fuite sous évier",
                            adresse = "4 allée des Peupliers",
                            debut = heure(8),
                            fin = heure(10).plusSeconds(1_800),
                            competenceRequise = " Plomberie ",
                        ),
                    )
            }.andExpect {
                status { isCreated() }
                header { exists("Location") }
                jsonPath("$.statut") { value("A_PLANIFIER") }
                jsonPath("$.dureeMinutes") { value(150) }
                jsonPath("$.competenceRequise") { value("plomberie") }
                jsonPath("$.technicienId") { isEmpty() }
                jsonPath("$.transitionsPossibles[0]") { value("ANNULEE") }
            }
    }

    @Test
    fun `refuse un creneau inverse ou trop long`() {
        listOf(10 to 8, 0 to 13).forEach { (debut, fin) ->
            val requete = InterventionCreation(titre = "Test", adresse = "Rue", debut = heure(debut), fin = heure(fin))
            mockMvc
                .post("/api/interventions") {
                    contentType = MediaType.APPLICATION_JSON
                    content = corps(requete)
                }.andExpect {
                    status { isUnprocessableEntity() }
                    jsonPath("$.code") { value("donnees_invalides") }
                }
        }
    }

    @Test
    fun `affecte un technicien disponible`() {
        val technicien = creerTechnicien("TECH-100")
        val intervention = creerIntervention(8, 10)

        affecter(intervention.id, technicien.id).andExpect {
            status { isOk() }
            jsonPath("$.statut") { value("PLANIFIEE") }
            jsonPath("$.technicienId") { value(technicien.id.toString()) }
        }
    }

    @Test
    fun `refuse une affectation qui chevauche le planning du technicien`() {
        val technicien = creerTechnicien("TECH-101")
        val premiere = creerIntervention(8, 10)
        val seconde = creerIntervention(9, 11)
        affecter(premiere.id, technicien.id).andExpect { status { isOk() } }

        affecter(seconde.id, technicien.id).andExpect {
            status { isConflict() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.code") { value("chevauchement") }
            jsonPath("$.interventionsEnConflit[0]") { value(premiere.id.toString()) }
        }
        mockMvc.get("/api/interventions/${seconde.id}").andExpect { jsonPath("$.statut") { value("A_PLANIFIER") } }
    }

    @Test
    fun `accepte des creneaux adjacents`() {
        val technicien = creerTechnicien("TECH-102")
        val matin = creerIntervention(8, 10)
        val suite = creerIntervention(10, 12)

        affecter(matin.id, technicien.id).andExpect { status { isOk() } }
        affecter(suite.id, technicien.id).andExpect { status { isOk() } }
    }

    @Test
    fun `une intervention annulee libere le creneau`() {
        val technicien = creerTechnicien("TECH-103")
        val annulee = creerIntervention(8, 10)
        val remplacante = creerIntervention(9, 11)
        affecter(annulee.id, technicien.id).andExpect { status { isOk() } }
        changerStatut(annulee.id, ANNULEE).andExpect { status { isOk() } }

        affecter(remplacante.id, technicien.id).andExpect { status { isOk() } }
    }

    @Test
    fun `exige un technicien existant actif et competent`() {
        val electricien = creerTechnicien("TECH-104", setOf("electricite"))
        val fuite = creerIntervention(8, 10, "plomberie")
        affecter(fuite.id, electricien.id).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("regle_metier") }
        }

        val inactif = creerTechnicien("TECH-105", setOf("plomberie"))
        mockMvc.patch("/api/techniciens/${inactif.id}") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"actif": false}"""
        }
        affecter(fuite.id, inactif.id).andExpect { status { isUnprocessableEntity() } }

        affecter(fuite.id, UUID.randomUUID()).andExpect { status { isNotFound() } }
    }

    @Test
    fun `fait avancer le statut selon le cycle de vie`() {
        val technicien = creerTechnicien("TECH-106")
        val intervention = creerIntervention(8, 10)
        affecter(intervention.id, technicien.id).andExpect { status { isOk() } }

        changerStatut(intervention.id, EN_COURS).andExpect { jsonPath("$.statut") { value("EN_COURS") } }
        changerStatut(intervention.id, TERMINEE).andExpect {
            jsonPath("$.statut") { value("TERMINEE") }
            jsonPath("$.transitionsPossibles.length()") { value(0) }
        }
        changerStatut(intervention.id, ANNULEE).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("transition_invalide") }
        }
        affecter(intervention.id, technicien.id).andExpect { status { isConflict() } }

        val nonPlanifiee = creerIntervention(12, 13)
        changerStatut(nonPlanifiee.id, EN_COURS).andExpect { status { isConflict() } }
    }

    @Test
    fun `desaffecte une intervention planifiee`() {
        val technicien = creerTechnicien("TECH-107")
        val intervention = creerIntervention(8, 10)
        affecter(intervention.id, technicien.id).andExpect { status { isOk() } }

        mockMvc.delete("/api/interventions/${intervention.id}/affectation").andExpect {
            status { isOk() }
            jsonPath("$.statut") { value("A_PLANIFIER") }
            jsonPath("$.technicienId") { isEmpty() }
        }
        mockMvc.delete("/api/interventions/${intervention.id}/affectation").andExpect { status { isConflict() } }
    }

    @Test
    fun `replanifie en verifiant le planning du technicien`() {
        val technicien = creerTechnicien("TECH-108")
        val matin = creerIntervention(8, 10)
        val apresMidi = creerIntervention(12, 14)
        affecter(matin.id, technicien.id).andExpect { status { isOk() } }
        affecter(apresMidi.id, technicien.id).andExpect { status { isOk() } }

        deplacer(apresMidi.id, 9, 11).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("chevauchement") }
        }
        deplacer(apresMidi.id, 10, 12).andExpect {
            status { isOk() }
            jsonPath("$.debut") { value(heure(10).toString()) }
        }
        deplacer(matin.id, 0, 13).andExpect { status { isUnprocessableEntity() } }
    }

    @Test
    fun `recherche par statut technicien et periode`() {
        val technicien = creerTechnicien("TECH-109")
        val planifiee = creerIntervention(8, 10)
        affecter(planifiee.id, technicien.id).andExpect { status { isOk() } }
        val apresMidi = creerIntervention(12, 14)
        creerIntervention(32, 33)

        mockMvc.get("/api/interventions?statut=PLANIFIEE").andExpect { jsonPath("$.total") { value(1) } }
        mockMvc.get("/api/interventions?technicienId=${technicien.id}").andExpect {
            jsonPath("$.total") { value(1) }
            jsonPath("$.elements[0].id") { value(planifiee.id.toString()) }
        }
        mockMvc.get("/api/interventions?du=${heure(11)}&au=${heure(20)}").andExpect {
            jsonPath("$.total") { value(1) }
            jsonPath("$.elements[0].id") { value(apresMidi.id.toString()) }
        }
        mockMvc.get("/api/interventions?taille=2").andExpect {
            jsonPath("$.total") { value(3) }
            jsonPath("$.pages") { value(2) }
            jsonPath("$.elements[0].id") { value(planifiee.id.toString()) }
        }
    }

    @Test
    fun `refuse un statut inconnu`() {
        val intervention = creerIntervention(8, 10)

        mockMvc
            .patch("/api/interventions/${intervention.id}/statut") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"statut": "PERDUE"}"""
            }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `expose la documentation openapi et la sante`() {
        mockMvc.get("/v3/api-docs").andExpect {
            status { isOk() }
            jsonPath("$.paths['/api/interventions/{id}/affectation'].put") { exists() }
        }
        mockMvc.get("/actuator/health").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("UP") }
        }
    }

    private fun deplacer(
        interventionId: UUID,
        debut: Int,
        fin: Int,
    ) = mockMvc.put("/api/interventions/$interventionId/creneau") {
        contentType = MediaType.APPLICATION_JSON
        content = corps(CreneauRequete(heure(debut), heure(fin)))
    }
}
