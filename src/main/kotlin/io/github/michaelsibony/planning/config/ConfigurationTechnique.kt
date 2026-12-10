package io.github.michaelsibony.planning.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class ConfigurationTechnique {
    /** Horloge injectée dans les services : les horodatages sont en UTC et remplaçables en test. */
    @Bean
    fun horloge(): Clock = Clock.systemUTC()

    @Bean
    fun documentationOpenApi(): OpenAPI {
        val info =
            Info()
                .title("API de planification d'interventions")
                .version("1.0.0")
                .description(DESCRIPTION)
                .license(License().name("MIT").url("https://opensource.org/licenses/MIT"))
        return OpenAPI().info(info)
    }

    private companion object {
        const val DESCRIPTION =
            "Planification des interventions de techniciens : créneaux, affectation sans chevauchement, " +
                "compétences requises et suivi du statut. Les erreurs suivent le format RFC 9457 " +
                "(application/problem+json) avec un champ code stable."
    }
}
