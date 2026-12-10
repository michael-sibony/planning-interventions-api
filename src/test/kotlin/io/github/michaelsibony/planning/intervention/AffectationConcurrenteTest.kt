package io.github.michaelsibony.planning.intervention

import io.github.michaelsibony.planning.TestIntegration
import io.github.michaelsibony.planning.domaine.StatutIntervention
import io.github.michaelsibony.planning.technicien.TechnicienCreation
import io.github.michaelsibony.planning.technicien.TechnicienService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.RepeatedTest
import org.springframework.beans.factory.annotation.Autowired
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class AffectationConcurrenteTest : TestIntegration() {
    @Autowired
    lateinit var interventionService: InterventionService

    @Autowired
    lateinit var technicienService: TechnicienService

    @RepeatedTest(3)
    fun `deux affectations simultanees ne creent jamais de double reservation`() {
        val technicien = technicienService.creer(TechnicienCreation(nom = "Technicien Est", matricule = "TECH-200"))
        val interventions =
            listOf(8 to 10, 9 to 11).map { (debut, fin) ->
                val requete =
                    InterventionCreation(
                        titre = "Intervention de $debut h",
                        adresse = "1 place Centrale",
                        debut = heure(debut),
                        fin = heure(fin),
                    )
                interventionService.creer(requete)
            }

        val depart = CountDownLatch(1)
        val executeur = Executors.newFixedThreadPool(interventions.size)
        val issues =
            try {
                val taches =
                    interventions.map { intervention ->
                        executeur.submit<Result<InterventionReponse>> {
                            depart.await()
                            runCatching { interventionService.affecter(intervention.id, technicien.id) }
                        }
                    }
                depart.countDown()
                taches.map { it.get(30, TimeUnit.SECONDS) }
            } finally {
                executeur.shutdownNow()
            }

        assertThat(issues.count { it.isSuccess }).isEqualTo(1)
        val planifiees = interventionRepository.findAll().count { it.statut == StatutIntervention.PLANIFIEE }
        assertThat(planifiees).isEqualTo(1)
    }
}
