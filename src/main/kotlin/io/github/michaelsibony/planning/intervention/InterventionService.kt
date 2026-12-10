package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.commun.PageReponse
import io.github.michaelsibony.planning.commun.Pagination
import io.github.michaelsibony.planning.commun.enPageReponse
import io.github.michaelsibony.planning.domaine.ChevauchementException
import io.github.michaelsibony.planning.domaine.Creneau
import io.github.michaelsibony.planning.domaine.RegleMetierException
import io.github.michaelsibony.planning.domaine.RessourceIntrouvableException
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.domaine.TransitionInvalideException
import io.github.michaelsibony.planning.domaine.normaliserCompetence
import io.github.michaelsibony.planning.technicien.Technicien
import io.github.michaelsibony.planning.technicien.TechnicienRepository
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Service
@Transactional
class InterventionService(
    private val interventions: InterventionRepository,
    private val techniciens: TechnicienRepository,
    private val horloge: Clock,
) {
    private val journal = LoggerFactory.getLogger(javaClass)

    fun creer(requete: InterventionCreation): InterventionReponse {
        val creneau = Creneau(requete.debut, requete.fin)
        val maintenant = horloge.instant()
        val intervention =
            Intervention(
                titre = requete.titre.trim(),
                description = requete.description?.trim()?.ifEmpty { null },
                adresse = requete.adresse.trim(),
                debut = creneau.debut,
                fin = creneau.fin,
                competenceRequise = requete.competenceRequise?.let(::normaliserCompetence),
                creeLe = maintenant,
                modifieLe = maintenant,
            )
        return interventions.save(intervention).enReponse()
    }

    @Transactional(readOnly = true)
    fun obtenir(id: UUID): InterventionReponse = charger(id).enReponse()

    @Transactional(readOnly = true)
    fun lister(
        statut: StatutIntervention?,
        technicienId: UUID?,
        du: Instant?,
        au: Instant?,
        page: Int?,
        taille: Int?,
    ): PageReponse<InterventionReponse> {
        val filtre = InterventionSpecifications.filtrer(statut, technicienId, du, au)
        val requete = Pagination.requete(page, taille, Sort.by("debut", "id"))
        return interventions.findAll(filtre, requete).enPageReponse { it.enReponse() }
    }

    /**
     * Affecte l'intervention au technicien. Le technicien est verrouillé pendant la vérification
     * pour qu'aucune autre affectation concurrente ne puisse créer de chevauchement.
     */
    fun affecter(
        id: UUID,
        technicienId: UUID,
    ): InterventionReponse {
        val intervention = charger(id)
        if (!intervention.statut.replanifiable) {
            throw TransitionInvalideException("Une intervention ${intervention.statut} ne peut plus être affectée")
        }
        val technicien =
            techniciens.verrouiller(technicienId)
                ?: throw RessourceIntrouvableException("Technicien $technicienId introuvable")
        if (!technicien.actif) {
            throw RegleMetierException("Le technicien ${technicien.matricule} est inactif")
        }
        val competence = intervention.competenceRequise
        if (competence != null && competence !in technicien.competences) {
            throw RegleMetierException(
                "Le technicien ${technicien.matricule} n'a pas la compétence requise « $competence »",
            )
        }
        verifierDisponibilite(technicien, intervention.creneau, intervention.id)

        intervention.technicien = technicien
        intervention.statut = StatutIntervention.PLANIFIEE
        intervention.modifieLe = horloge.instant()
        journal.info("Intervention {} affectée au technicien {}", intervention.id, technicien.matricule)
        return intervention.enReponse()
    }

    fun desaffecter(id: UUID): InterventionReponse {
        val intervention = charger(id)
        if (intervention.statut != StatutIntervention.PLANIFIEE) {
            throw TransitionInvalideException("Seule une intervention planifiée peut être désaffectée")
        }
        intervention.technicien = null
        intervention.statut = StatutIntervention.A_PLANIFIER
        intervention.modifieLe = horloge.instant()
        return intervention.enReponse()
    }

    fun replanifier(
        id: UUID,
        requete: CreneauRequete,
    ): InterventionReponse {
        val creneau = Creneau(requete.debut, requete.fin)
        val intervention = charger(id)
        if (!intervention.statut.replanifiable) {
            throw TransitionInvalideException("Une intervention ${intervention.statut} ne peut plus être déplacée")
        }
        intervention.technicien?.let { actuel ->
            val technicien =
                techniciens.verrouiller(actuel.id)
                    ?: throw RessourceIntrouvableException("Technicien ${actuel.id} introuvable")
            verifierDisponibilite(technicien, creneau, intervention.id)
        }
        intervention.debut = creneau.debut
        intervention.fin = creneau.fin
        intervention.modifieLe = horloge.instant()
        return intervention.enReponse()
    }

    fun changerStatut(
        id: UUID,
        cible: StatutIntervention,
    ): InterventionReponse {
        val intervention = charger(id)
        if (cible !in intervention.statut.transitionsPossibles) {
            throw TransitionInvalideException("Passage du statut ${intervention.statut} au statut $cible impossible")
        }
        intervention.statut = cible
        intervention.modifieLe = horloge.instant()
        return intervention.enReponse()
    }

    private fun verifierDisponibilite(
        technicien: Technicien,
        creneau: Creneau,
        interventionExclue: UUID,
    ) {
        val conflits =
            interventions.chevauchements(
                technicienId = technicien.id,
                exclue = interventionExclue,
                debut = creneau.debut,
                fin = creneau.fin,
                statuts = StatutIntervention.OCCUPANT_L_AGENDA,
            )
        if (conflits.isNotEmpty()) {
            throw ChevauchementException(
                "Le technicien ${technicien.matricule} est déjà occupé sur ce créneau",
                conflits.map { it.id },
            )
        }
    }

    private fun charger(id: UUID): Intervention =
        interventions.findById(id).orElseThrow { RessourceIntrouvableException("Intervention $id introuvable") }
}
