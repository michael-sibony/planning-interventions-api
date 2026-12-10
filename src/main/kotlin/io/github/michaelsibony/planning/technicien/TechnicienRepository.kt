package io.github.michaelsibony.planning.technicien

import io.github.michaelsibony.planning.domaine.StatutIntervention
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface TechnicienRepository : JpaRepository<Technicien, UUID> {
    fun existsByMatricule(matricule: String): Boolean

    fun findByActif(
        actif: Boolean,
        pageable: Pageable,
    ): Page<Technicien>

    /**
     * Charge le technicien avec un verrou en écriture (SELECT ... FOR UPDATE) : deux affectations
     * simultanées au même technicien sont traitées l'une après l'autre, jamais en parallèle.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Technicien t where t.id = :id")
    fun verrouiller(id: UUID): Technicien?

    @Query(
        """
        select t from Technicien t
        where t.actif = true
          and not exists (
            select i.id from Intervention i
            where i.technicien = t and i.statut in :statuts and i.debut < :fin and i.fin > :debut
          )
        order by t.nom, t.id
        """,
    )
    fun disponibles(
        debut: Instant,
        fin: Instant,
        statuts: Collection<StatutIntervention>,
    ): List<Technicien>

    @Query(
        """
        select t from Technicien t join t.competences c
        where t.actif = true
          and c = :competence
          and not exists (
            select i.id from Intervention i
            where i.technicien = t and i.statut in :statuts and i.debut < :fin and i.fin > :debut
          )
        order by t.nom, t.id
        """,
    )
    fun disponiblesAvecCompetence(
        debut: Instant,
        fin: Instant,
        statuts: Collection<StatutIntervention>,
        competence: String,
    ): List<Technicien>
}
