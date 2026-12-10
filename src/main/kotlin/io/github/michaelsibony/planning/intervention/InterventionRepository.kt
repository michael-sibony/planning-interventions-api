package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.domaine.StatutIntervention
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

interface InterventionRepository : JpaRepository<Intervention, UUID>, JpaSpecificationExecutor<Intervention> {
    /** Interventions du technicien qui occupent une partie de [debut, fin[, en excluant l'intervention donnée. */
    @Query(
        """
        select i from Intervention i
        where i.technicien.id = :technicienId
          and i.id <> :exclue
          and i.statut in :statuts
          and i.debut < :fin
          and i.fin > :debut
        order by i.debut
        """,
    )
    fun chevauchements(
        technicienId: UUID,
        exclue: UUID,
        debut: Instant,
        fin: Instant,
        statuts: Collection<StatutIntervention>,
    ): List<Intervention>

    @Query(
        """
        select i from Intervention i
        where i.technicien.id = :technicienId
          and i.statut <> :exclu
          and i.debut < :au
          and i.fin > :du
        order by i.debut
        """,
    )
    fun planning(
        technicienId: UUID,
        du: Instant,
        au: Instant,
        exclu: StatutIntervention,
    ): List<Intervention>
}
