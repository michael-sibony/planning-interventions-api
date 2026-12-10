package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.domaine.StatutIntervention
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class InterventionCreation(
    @field:NotBlank
    @field:Size(max = 200)
    val titre: String,
    @field:Size(max = 2000)
    val description: String? = null,
    @field:NotBlank
    @field:Size(max = 300)
    val adresse: String,
    val debut: Instant,
    val fin: Instant,
    @field:Size(max = 60)
    val competenceRequise: String? = null,
)

data class AffectationRequete(
    val technicienId: UUID,
)

data class CreneauRequete(
    val debut: Instant,
    val fin: Instant,
)

data class ChangementStatutRequete(
    val statut: StatutIntervention,
)

data class InterventionReponse(
    val id: UUID,
    val titre: String,
    val description: String?,
    val adresse: String,
    val debut: Instant,
    val fin: Instant,
    val dureeMinutes: Long,
    val competenceRequise: String?,
    val technicienId: UUID?,
    val statut: StatutIntervention,
    val transitionsPossibles: Set<StatutIntervention>,
    val creeLe: Instant,
    val modifieLe: Instant,
)

fun Intervention.enReponse(): InterventionReponse =
    InterventionReponse(
        id = id,
        titre = titre,
        description = description,
        adresse = adresse,
        debut = debut,
        fin = fin,
        dureeMinutes = creneau.duree.toMinutes(),
        competenceRequise = competenceRequise,
        technicienId = technicien?.id,
        statut = statut,
        transitionsPossibles = statut.transitionsPossibles,
        creeLe = creeLe,
        modifieLe = modifieLe,
    )
