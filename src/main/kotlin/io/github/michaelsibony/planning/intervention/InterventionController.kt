package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.commun.PageReponse
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/interventions")
@Tag(name = "Interventions", description = "Création, affectation sans chevauchement et suivi du statut")
class InterventionController(
    private val service: InterventionService,
) {
    @PostMapping
    @Operation(summary = "Créer une intervention à planifier")
    fun creer(
        @Valid
        @RequestBody
        requete: InterventionCreation,
    ): ResponseEntity<InterventionReponse> {
        val intervention = service.creer(requete)
        return ResponseEntity.created(URI.create("/api/interventions/${intervention.id}")).body(intervention)
    }

    @GetMapping
    @Operation(summary = "Rechercher des interventions (statut, technicien, période ; pages à partir de 0)")
    fun lister(
        @RequestParam statut: StatutIntervention?,
        @RequestParam technicienId: UUID?,
        @RequestParam du: Instant?,
        @RequestParam au: Instant?,
        @RequestParam page: Int?,
        @RequestParam taille: Int?,
    ): PageReponse<InterventionReponse> = service.lister(statut, technicienId, du, au, page, taille)

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une intervention")
    fun obtenir(
        @PathVariable id: UUID,
    ): InterventionReponse = service.obtenir(id)

    @PutMapping("/{id}/affectation")
    @Operation(summary = "Affecter un technicien (refusé en cas de chevauchement ou de compétence manquante)")
    fun affecter(
        @PathVariable id: UUID,
        @RequestBody requete: AffectationRequete,
    ): InterventionReponse = service.affecter(id, requete.technicienId)

    @DeleteMapping("/{id}/affectation")
    @Operation(summary = "Retirer le technicien d'une intervention planifiée")
    fun desaffecter(
        @PathVariable id: UUID,
    ): InterventionReponse = service.desaffecter(id)

    @PutMapping("/{id}/creneau")
    @Operation(summary = "Déplacer une intervention sur un autre créneau")
    fun replanifier(
        @PathVariable id: UUID,
        @RequestBody requete: CreneauRequete,
    ): InterventionReponse = service.replanifier(id, requete)

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut (EN_COURS, TERMINEE, ANNULEE)")
    fun changerStatut(
        @PathVariable id: UUID,
        @RequestBody requete: ChangementStatutRequete,
    ): InterventionReponse = service.changerStatut(id, requete.statut)
}
