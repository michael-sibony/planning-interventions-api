package io.github.michaelsibony.planning.technicien

import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "technicien")
class Technicien(
    @Id
    var id: UUID = UUID.randomUUID(),
    @Column(nullable = false, unique = true, length = 20)
    var matricule: String,
    @Column(nullable = false, length = 120)
    var nom: String,
    @ElementCollection
    @CollectionTable(name = "technicien_competence", joinColumns = [JoinColumn(name = "technicien_id")])
    @Column(name = "competence", nullable = false, length = 60)
    var competences: MutableSet<String> = mutableSetOf(),
    @Column(nullable = false)
    var actif: Boolean = true,
    @Column(name = "cree_le", nullable = false)
    var creeLe: Instant = Instant.now(),
    /** Verrouillage optimiste ; une valeur nulle signale aussi une entité jamais enregistrée. */
    @Version
    var version: Long? = null,
)
