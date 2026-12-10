package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.domaine.Creneau
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.technicien.Technicien
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "intervention")
class Intervention(
    @Id
    var id: UUID = UUID.randomUUID(),
    @Column(nullable = false, length = 200)
    var titre: String,
    @Column(length = 2000)
    var description: String? = null,
    @Column(nullable = false, length = 300)
    var adresse: String,
    @Column(nullable = false)
    var debut: Instant,
    @Column(nullable = false)
    var fin: Instant,
    @Column(name = "competence_requise", length = 60)
    var competenceRequise: String? = null,
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technicien_id")
    var technicien: Technicien? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var statut: StatutIntervention = StatutIntervention.A_PLANIFIER,
    @Column(name = "cree_le", nullable = false)
    var creeLe: Instant = Instant.now(),
    @Column(name = "modifie_le", nullable = false)
    var modifieLe: Instant = Instant.now(),
    /** Verrouillage optimiste ; une valeur nulle signale aussi une entité jamais enregistrée. */
    @Version
    var version: Long? = null,
) {
    val creneau: Creneau
        get() = Creneau(debut, fin)
}
