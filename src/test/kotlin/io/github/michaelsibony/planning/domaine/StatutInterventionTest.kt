package io.github.michaelsibony.planning.domaine

import io.github.michaelsibony.planning.domaine.StatutIntervention.A_PLANIFIER
import io.github.michaelsibony.planning.domaine.StatutIntervention.ANNULEE
import io.github.michaelsibony.planning.domaine.StatutIntervention.EN_COURS
import io.github.michaelsibony.planning.domaine.StatutIntervention.PLANIFIEE
import io.github.michaelsibony.planning.domaine.StatutIntervention.TERMINEE
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class StatutInterventionTest {
    @Test
    fun `suit le cycle de vie attendu`() {
        assertThat(A_PLANIFIER.transitionsPossibles).containsExactly(ANNULEE)
        assertThat(PLANIFIEE.transitionsPossibles).containsExactlyInAnyOrder(EN_COURS, ANNULEE)
        assertThat(EN_COURS.transitionsPossibles).containsExactlyInAnyOrder(TERMINEE, ANNULEE)
        assertThat(TERMINEE.transitionsPossibles).isEmpty()
        assertThat(ANNULEE.transitionsPossibles).isEmpty()
    }

    @Test
    fun `seules les interventions actives occupent l agenda`() {
        assertThat(StatutIntervention.OCCUPANT_L_AGENDA).containsExactlyInAnyOrder(PLANIFIEE, EN_COURS, TERMINEE)
    }

    @Test
    fun `seules les interventions non commencees se replanifient`() {
        assertThat(StatutIntervention.entries.filter { it.replanifiable }).containsExactly(A_PLANIFIER, PLANIFIEE)
    }

    @Test
    fun `normalise les competences`() {
        assertThat(normaliserCompetences(listOf(" Plomberie ", "ELECTRICITE", "plomberie")))
            .containsExactly("electricite", "plomberie")
        assertThatThrownBy { normaliserCompetence("   ") }.isInstanceOf(DonneesInvalidesException::class.java)
    }
}
