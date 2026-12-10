package io.github.michaelsibony.planning.technicien

import io.github.michaelsibony.planning.commun.PageReponse
import io.github.michaelsibony.planning.intervention.InterventionReponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/techniciens")
@Tag(name = "Techniciens", description = "Équipe, compétences, planning et disponibilités")
class TechnicienController(
    private val service: TechnicienService,
) {
    @PostMapping
    @Operation(summary = "Créer un technicien")
    fun creer(
        @Valid
        @RequestBody
        requete: TechnicienCreation,
    ): ResponseEntity<TechnicienReponse> {
        val technicien = service.creer(requete)
        return ResponseEntity.created(URI.create("/api/techniciens/${technicien.id}")).body(technicien)
    }

    @GetMapping
    @Operation(summary = "Lister les techniciens (pages numérotées à partir de 0)")
    fun lister(
        @RequestParam actif: Boolean?,
        @RequestParam page: Int?,
        @RequestParam taille: Int?,
    ): PageReponse<TechnicienReponse> = service.lister(actif, page, taille)

    @GetMapping("/disponibles")
    @Operation(summary = "Techniciens actifs libres sur un créneau, avec une compétence éventuelle")
    fun disponibles(
        @RequestParam debut: Instant,
        @RequestParam fin: Instant,
        @RequestParam competence: String?,
    ): List<TechnicienReponse> = service.disponibles(debut, fin, competence)

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un technicien")
    fun obtenir(
        @PathVariable id: UUID,
    ): TechnicienReponse = service.obtenir(id)

    @PatchMapping("/{id}")
    @Operation(summary = "Modifier un technicien (nom, compétences, activation)")
    fun modifier(
        @PathVariable id: UUID,
        @Valid
        @RequestBody
        requete: TechnicienModification,
    ): TechnicienReponse = service.modifier(id, requete)

    @GetMapping("/{id}/planning")
    @Operation(summary = "Planning d'un technicien sur une période [du, au[")
    fun planning(
        @PathVariable id: UUID,
        @RequestParam du: Instant,
        @RequestParam au: Instant,
    ): List<InterventionReponse> = service.planning(id, du, au)
}
