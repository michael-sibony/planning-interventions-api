package io.github.michaelsibony.planning.domaine

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.Duration
import java.time.Instant

class CreneauTest {
    private val minuit = Instant.parse("2026-12-14T00:00:00Z")

    private fun creneau(debut: Long, fin: Long) = Creneau(minuit.plus(heures(debut)), minuit.plus(heures(fin)))

    private fun heures(nombre: Long): Duration = Duration.ofHours(nombre)

    @ParameterizedTest(name = "[{0} h, {1} h[ et [{2} h, {3} h[ : chevauchement = {4}")
    @CsvSource(
        "8, 10, 9, 11, true",
        "8, 12, 9, 10, true",
        "8, 10, 8, 10, true",
        "8, 10, 10, 12, false",
        "8, 10, 6, 8, false",
        "8, 10, 11, 12, false",
    )
    fun `detecte les chevauchements dans les deux sens`(a1: Long, a2: Long, b1: Long, b2: Long, attendu: Boolean) {
        val premier = creneau(a1, a2)
        val second = creneau(b1, b2)

        assertThat(premier.chevauche(second)).isEqualTo(attendu)
        assertThat(second.chevauche(premier)).isEqualTo(attendu)
    }

    @Test
    fun `refuse un creneau vide ou inverse`() {
        assertThrows<DonneesInvalidesException> { creneau(10, 10) }
        assertThrows<DonneesInvalidesException> { creneau(10, 9) }
    }

    @Test
    fun `limite la duree a douze heures`() {
        assertThat(creneau(0, 12).duree).isEqualTo(heures(12))
        assertThrows<DonneesInvalidesException> { creneau(0, 13) }
    }
}
