package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.technicien.Technicien
import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import java.time.Instant
import java.util.UUID

/** Filtres combinables de la recherche d'interventions. */
object InterventionSpecifications {
    fun filtrer(
        statut: StatutIntervention?,
        technicienId: UUID?,
        du: Instant?,
        au: Instant?,
    ): Specification<Intervention> =
        Specification<Intervention> { racine, _, cb ->
            val conditions = mutableListOf<Predicate>()
            if (statut != null) {
                conditions.add(cb.equal(racine.get<StatutIntervention>("statut"), statut))
            }
            if (technicienId != null) {
                conditions.add(cb.equal(racine.get<Technicien>("technicien").get<UUID>("id"), technicienId))
            }
            if (au != null) {
                conditions.add(cb.lessThan(racine.get<Instant>("debut"), au))
            }
            if (du != null) {
                conditions.add(cb.greaterThan(racine.get<Instant>("fin"), du))
            }
            cb.and(*conditions.toTypedArray())
        }
}
