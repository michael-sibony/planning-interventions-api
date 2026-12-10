package io.github.michaelsibony.planning.domaine

import java.util.UUID

/** Erreur métier prévue. Sa traduction en réponse HTTP est faite par la couche web. */
sealed class ErreurMetierException(message: String) : RuntimeException(message)

/** La ressource demandée n'existe pas. */
class RessourceIntrouvableException(message: String) : ErreurMetierException(message)

/** Les données reçues sont cohérentes en forme mais invalides pour le métier (ex. créneau inversé). */
class DonneesInvalidesException(message: String) : ErreurMetierException(message)

/** La ressource existe déjà (ex. matricule déjà attribué). */
class ConflitException(message: String) : ErreurMetierException(message)

/** Une règle de gestion empêche l'opération (ex. compétence manquante, technicien inactif). */
class RegleMetierException(message: String) : ErreurMetierException(message)

/** Le changement de statut demandé n'est pas permis depuis le statut actuel. */
class TransitionInvalideException(message: String) : ErreurMetierException(message)

/** Le technicien est déjà occupé sur tout ou partie du créneau. */
class ChevauchementException(
    message: String,
    val interventionsEnConflit: List<UUID>,
) : ErreurMetierException(message)
