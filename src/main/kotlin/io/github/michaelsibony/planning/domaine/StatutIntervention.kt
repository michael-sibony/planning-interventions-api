package io.github.michaelsibony.planning.domaine

/** Cycle de vie d'une intervention. */
enum class StatutIntervention {
    /** Créée, sans technicien. */
    A_PLANIFIER,

    /** Affectée à un technicien sur un créneau. */
    PLANIFIEE,

    /** Le technicien est sur place. */
    EN_COURS,

    /** Travaux achevés. */
    TERMINEE,

    /** Abandonnée : le créneau du technicien est libéré. */
    ANNULEE,
    ;

    /** Statuts atteignables par un changement de statut explicite (l'affectation gère PLANIFIEE). */
    val transitionsPossibles: Set<StatutIntervention>
        get() =
            when (this) {
                A_PLANIFIER -> setOf(ANNULEE)
                PLANIFIEE -> setOf(EN_COURS, ANNULEE)
                EN_COURS -> setOf(TERMINEE, ANNULEE)
                TERMINEE, ANNULEE -> emptySet()
            }

    /** Vrai tant que l'intervention peut être (ré)affectée ou déplacée. */
    val replanifiable: Boolean
        get() = this == A_PLANIFIER || this == PLANIFIEE

    /** Vrai si l'intervention bloque l'agenda de son technicien. */
    val occupeLAgenda: Boolean
        get() = this == PLANIFIEE || this == EN_COURS || this == TERMINEE

    companion object {
        /** Statuts qui bloquent l'agenda d'un technicien (tous sauf « à planifier » et « annulée »). */
        val OCCUPANT_L_AGENDA: Set<StatutIntervention> = entries.filter { it.occupeLAgenda }.toSet()
    }
}
