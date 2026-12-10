package io.github.michaelsibony.planning.technicien

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class TechnicienCreation(
    @field:NotBlank
    @field:Size(max = 120)
    val nom: String,
    @field:Pattern(regexp = "^[A-Za-z0-9-]{3,20}$", message = "3 à 20 lettres, chiffres ou tirets")
    val matricule: String,
    @field:Size(max = 20)
    val competences: Set<String> = emptySet(),
)

data class TechnicienModification(
    @field:Size(min = 1, max = 120)
    val nom: String? = null,
    @field:Size(max = 20)
    val competences: Set<String>? = null,
    val actif: Boolean? = null,
)

data class TechnicienReponse(
    val id: UUID,
    val matricule: String,
    val nom: String,
    val competences: Set<String>,
    val actif: Boolean,
    val creeLe: Instant,
)

fun Technicien.enReponse(): TechnicienReponse =
    TechnicienReponse(
        id = id,
        matricule = matricule,
        nom = nom,
        competences = competences.toSortedSet(),
        actif = actif,
        creeLe = creeLe,
    )
