package io.github.michaelsibony.planning.technicien

import io.github.michaelsibony.planning.TestIntegration
import io.github.michaelsibony.planning.domaine.StatutIntervention
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.util.UUID

class TechnicienApiTest : TestIntegration() {
    @Test
    fun `cree un technicien avec des competences normalisees`() {
        mockMvc
            .post("/api/techniciens") {
                contentType = MediaType.APPLICATION_JSON
                content =
                    """
                    {"nom": "Technicien Nord", "matricule": "tech-001", "competences": [" Plomberie", "CHAUFFAGE"]}
                    """.trimIndent()
            }.andExpect {
                status { isCreated() }
                header { exists("Location") }
                jsonPath("$.matricule") { value("TECH-001") }
                jsonPath("$.competences[0]") { value("chauffage") }
                jsonPath("$.competences[1]") { value("plomberie") }
                jsonPath("$.actif") { value(true) }
            }
    }

    @Test
    fun `refuse un matricule deja attribue`() {
        creerTechnicien("TECH-001")

        mockMvc
            .post("/api/techniciens") {
                contentType = MediaType.APPLICATION_JSON
                content = corps(TechnicienCreation(nom = "Autre technicien", matricule = "tech-001"))
            }.andExpect {
                status { isConflict() }
                jsonPath("$.code") { value("conflit") }
            }
    }

    @Test
    fun `valide les donnees recues`() {
        mockMvc
            .post("/api/techniciens") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"nom": " ", "matricule": "x"}"""
            }.andExpect {
                status { isBadRequest() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
                jsonPath("$.code") { value("validation") }
                jsonPath("$.erreurs.length()") { value(2) }
            }
    }

    @Test
    fun `refuse les champs inconnus et le json invalide`() {
        mockMvc
            .post("/api/techniciens") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"nom": "Technicien", "matricule": "TECH-009", "salaire": 1}"""
            }.andExpect { status { isBadRequest() } }

        mockMvc
            .post("/api/techniciens") {
                contentType = MediaType.APPLICATION_JSON
                content = "{pas du json"
            }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `renvoie une erreur 404 au format probleme`() {
        mockMvc.get("/api/techniciens/${UUID.randomUUID()}").andExpect {
            status { isNotFound() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.code") { value("ressource_introuvable") }
        }
    }

    @Test
    fun `modifie et desactive un technicien`() {
        val technicien = creerTechnicien("TECH-002", setOf("plomberie"))

        mockMvc
            .patch("/api/techniciens/${technicien.id}") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"competences": ["Electricite"], "actif": false}"""
            }.andExpect {
                status { isOk() }
                jsonPath("$.competences.length()") { value(1) }
                jsonPath("$.competences[0]") { value("electricite") }
                jsonPath("$.actif") { value(false) }
            }

        mockMvc.get("/api/techniciens?actif=false").andExpect { jsonPath("$.total") { value(1) } }
        mockMvc.get("/api/techniciens?actif=true").andExpect { jsonPath("$.total") { value(0) } }
    }

    @Test
    fun `pagine la liste des techniciens`() {
        listOf("TECH-003", "TECH-004", "TECH-005").forEach { creerTechnicien(it) }

        mockMvc.get("/api/techniciens?taille=2&page=1").andExpect {
            status { isOk() }
            jsonPath("$.total") { value(3) }
            jsonPath("$.pages") { value(2) }
            jsonPath("$.page") { value(1) }
            jsonPath("$.elements.length()") { value(1) }
        }
    }

    @Test
    fun `donne le planning et les disponibilites`() {
        val plombier = creerTechnicien("TECH-010", setOf("plomberie"))
        val electricien = creerTechnicien("TECH-011", setOf("electricite"))
        val matin = creerIntervention(8, 10, "plomberie")
        affecter(matin.id, plombier.id).andExpect { status { isOk() } }
        val annulee = creerIntervention(14, 16)
        affecter(annulee.id, plombier.id).andExpect { status { isOk() } }
        changerStatut(annulee.id, StatutIntervention.ANNULEE).andExpect { status { isOk() } }

        mockMvc.get("/api/techniciens/${plombier.id}/planning?du=${heure(0)}&au=${heure(24)}").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(matin.id.toString()) }
        }
        mockMvc.get("/api/techniciens/disponibles?debut=${heure(9)}&fin=${heure(11)}").andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(electricien.id.toString()) }
        }
        mockMvc.get("/api/techniciens/disponibles?debut=${heure(10)}&fin=${heure(12)}&competence=Plomberie").andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(plombier.id.toString()) }
        }
        mockMvc.get("/api/techniciens/disponibles?debut=${heure(14)}&fin=${heure(15)}").andExpect {
            jsonPath("$.length()") { value(2) }
        }
    }

    @Test
    fun `refuse une periode de planning inversee`() {
        val technicien = creerTechnicien("TECH-012")

        mockMvc.get("/api/techniciens/${technicien.id}/planning?du=${heure(10)}&au=${heure(8)}").andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("donnees_invalides") }
        }
    }
}
