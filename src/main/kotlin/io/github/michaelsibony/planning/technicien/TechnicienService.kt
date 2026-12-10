package io.github.michaelsibony.planning.technicien

import io.github.michaelsibony.planning.commun.PageReponse
import io.github.michaelsibony.planning.commun.Pagination
import io.github.michaelsibony.planning.commun.enPageReponse
import io.github.michaelsibony.planning.domaine.ConflitException
import io.github.michaelsibony.planning.domaine.Creneau
import io.github.michaelsibony.planning.domaine.DonneesInvalidesException
import io.github.michaelsibony.planning.domaine.RessourceIntrouvableException
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.domaine.normaliserCompetence
import io.github.michaelsibony.planning.domaine.normaliserCompetences
import io.github.michaelsibony.planning.intervention.InterventionReponse
import io.github.michaelsibony.planning.intervention.InterventionRepository
import io.github.michaelsibony.planning.intervention.enReponse
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Service
@Transactional
class TechnicienService(
    private val techniciens: TechnicienRepository,
    private val interventions: InterventionRepository,
    private val horloge: Clock,
) {
    fun creer(requete: TechnicienCreation): TechnicienReponse {
        val matricule = requete.matricule.trim().uppercase()
        if (techniciens.existsByMatricule(matricule)) {
            throw ConflitException("Le matricule $matricule est déjà attribué")
        }
        val technicien =
            Technicien(
                matricule = matricule,
                nom = requete.nom.trim(),
                competences = normaliserCompetences(requete.competences).toMutableSet(),
                creeLe = horloge.instant(),
            )
        return techniciens.save(technicien).enReponse()
    }

    @Transactional(readOnly = true)
    fun obtenir(id: UUID): TechnicienReponse = charger(id).enReponse()

    @Transactional(readOnly = true)
    fun lister(
        actif: Boolean?,
        page: Int?,
        taille: Int?,
    ): PageReponse<TechnicienReponse> {
        val requete = Pagination.requete(page, taille, Sort.by("nom", "id"))
        val resultat = if (actif == null) techniciens.findAll(requete) else techniciens.findByActif(actif, requete)
        return resultat.enPageReponse { it.enReponse() }
    }

    fun modifier(
        id: UUID,
        requete: TechnicienModification,
    ): TechnicienReponse {
        val technicien = charger(id)
        requete.nom?.let { technicien.nom = it.trim() }
        requete.competences?.let {
            technicien.competences.clear()
            technicien.competences.addAll(normaliserCompetences(it))
        }
        requete.actif?.let { technicien.actif = it }
        return technicien.enReponse()
    }

    /** Interventions du technicien qui recouvrent la période [du, au[, hors annulations. */
    @Transactional(readOnly = true)
    fun planning(
        id: UUID,
        du: Instant,
        au: Instant,
    ): List<InterventionReponse> {
        charger(id)
        if (!du.isBefore(au)) {
            throw DonneesInvalidesException("Le début de la période doit précéder sa fin")
        }
        return interventions.planning(id, du, au, StatutIntervention.ANNULEE).map { it.enReponse() }
    }

    /** Techniciens actifs libres sur tout le créneau, éventuellement filtrés par compétence. */
    @Transactional(readOnly = true)
    fun disponibles(
        debut: Instant,
        fin: Instant,
        competence: String?,
    ): List<TechnicienReponse> {
        val creneau = Creneau(debut, fin)
        val occupants = StatutIntervention.OCCUPANT_L_AGENDA
        val resultat =
            if (competence.isNullOrBlank()) {
                techniciens.disponibles(creneau.debut, creneau.fin, occupants)
            } else {
                val recherchee = normaliserCompetence(competence)
                techniciens.disponiblesAvecCompetence(creneau.debut, creneau.fin, occupants, recherchee)
            }
        return resultat.map { it.enReponse() }
    }

    private fun charger(id: UUID): Technicien =
        techniciens.findById(id).orElseThrow { RessourceIntrouvableException("Technicien $id introuvable") }
}
