package io.github.michaelsibony.planning.web

import io.github.michaelsibony.planning.domaine.ChevauchementException
import io.github.michaelsibony.planning.domaine.ConflitException
import io.github.michaelsibony.planning.domaine.DonneesInvalidesException
import io.github.michaelsibony.planning.domaine.ErreurMetierException
import io.github.michaelsibony.planning.domaine.RegleMetierException
import io.github.michaelsibony.planning.domaine.RessourceIntrouvableException
import io.github.michaelsibony.planning.domaine.TransitionInvalideException
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/**
 * Traduit les erreurs en réponses `application/problem+json` (RFC 9457) avec un champ `code` stable.
 * Les erreurs techniques de Spring MVC (JSON illisible, paramètre mal typé, route inconnue...) sont
 * gérées par [ResponseEntityExceptionHandler], au même format.
 */
@RestControllerAdvice
class GestionnaireErreurs : ResponseEntityExceptionHandler() {
    private val journal = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ErreurMetierException::class)
    fun erreurMetier(erreur: ErreurMetierException): ProblemDetail {
        val (statut, code, titre) =
            when (erreur) {
                is RessourceIntrouvableException ->
                    Triple(HttpStatus.NOT_FOUND, "ressource_introuvable", "Ressource introuvable")
                is DonneesInvalidesException ->
                    Triple(HttpStatus.UNPROCESSABLE_ENTITY, "donnees_invalides", "Données invalides")
                is RegleMetierException ->
                    Triple(HttpStatus.UNPROCESSABLE_ENTITY, "regle_metier", "Règle métier non respectée")
                is ConflitException ->
                    Triple(HttpStatus.CONFLICT, "conflit", "Conflit")
                is TransitionInvalideException ->
                    Triple(HttpStatus.CONFLICT, "transition_invalide", "Transition de statut invalide")
                is ChevauchementException ->
                    Triple(HttpStatus.CONFLICT, "chevauchement", "Créneau déjà occupé")
            }
        val probleme = probleme(statut, code, titre, erreur.message ?: titre)
        if (erreur is ChevauchementException) {
            probleme.setProperty("interventionsEnConflit", erreur.interventionsEnConflit)
        }
        return probleme
    }

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun modificationConcurrente(erreur: OptimisticLockingFailureException): ProblemDetail {
        journal.info("Modification concurrente détectée : {}", erreur.message)
        return probleme(
            HttpStatus.CONFLICT,
            "modification_concurrente",
            "Modification concurrente",
            "La ressource a été modifiée entre-temps, rechargez-la puis réessayez",
        )
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun integrite(erreur: DataIntegrityViolationException): ProblemDetail {
        journal.warn("Contrainte d'intégrité violée : {}", erreur.mostSpecificCause.message)
        return probleme(
            HttpStatus.CONFLICT,
            "integrite",
            "Conflit",
            "L'opération viole une contrainte d'intégrité des données",
        )
    }

    override fun handleMethodArgumentNotValid(
        ex: MethodArgumentNotValidException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val probleme = ex.body
        probleme.title = "Données invalides"
        probleme.detail = "La requête contient des données invalides"
        probleme.setProperty("code", "validation")
        val erreurs =
            ex.bindingResult.fieldErrors.map { erreur ->
                mapOf("champ" to erreur.field, "message" to (erreur.defaultMessage ?: "invalide"))
            }
        probleme.setProperty("erreurs", erreurs)
        return handleExceptionInternal(ex, probleme, headers, status, request)
    }

    private fun probleme(
        statut: HttpStatus,
        code: String,
        titre: String,
        detail: String,
    ): ProblemDetail {
        val probleme = ProblemDetail.forStatusAndDetail(statut, detail)
        probleme.title = titre
        probleme.setProperty("code", code)
        return probleme
    }
}
