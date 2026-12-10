package io.github.michaelsibony.planning.domaine

import java.time.Duration
import java.time.Instant

/**
 * Plage horaire semi-ouverte [debut, fin[ : deux créneaux qui se touchent (l'un finit à 10 h,
 * l'autre commence à 10 h) ne se chevauchent pas.
 */
data class Creneau(
    val debut: Instant,
    val fin: Instant,
) {
    init {
        if (!debut.isBefore(fin)) {
            throw DonneesInvalidesException("Le début du créneau doit précéder sa fin")
        }
        if (Duration.between(debut, fin) > DUREE_MAXIMALE) {
            throw DonneesInvalidesException("Un créneau ne peut pas dépasser $HEURES_MAXIMALES heures")
        }
    }

    val duree: Duration
        get() = Duration.between(debut, fin)

    /** Vrai si les deux créneaux partagent au moins un instant. */
    fun chevauche(autre: Creneau): Boolean = debut < autre.fin && autre.debut < fin

    companion object {
        const val HEURES_MAXIMALES = 12L
        val DUREE_MAXIMALE: Duration = Duration.ofHours(HEURES_MAXIMALES)
    }
}
