package io.github.michaelsibony.planning

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.test.web.servlet.ResultActionsDsl
import java.nio.charset.StandardCharsets

/** Désérialise le corps de la réponse (lu en UTF-8). */
inline fun <reified T> ResultActionsDsl.lire(json: ObjectMapper): T =
    json.readValue<T>(andReturn().response.getContentAsString(StandardCharsets.UTF_8))
