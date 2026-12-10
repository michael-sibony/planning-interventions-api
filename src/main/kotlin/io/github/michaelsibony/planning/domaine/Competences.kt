package io.github.michaelsibony.planning.domaine

private const val LONGUEUR_MAX_COMPETENCE = 60

/** Normalise une compétence (espaces, casse) pour que « Plomberie » et « plomberie » soient identiques. */
fun normaliserCompetence(valeur: String): String {
    val competence = valeur.trim().lowercase()
    if (competence.isEmpty() || competence.length > LONGUEUR_MAX_COMPETENCE) {
        throw DonneesInvalidesException("Compétence invalide : « $valeur »")
    }
    return competence
}

fun normaliserCompetences(valeurs: Collection<String>): Set<String> = valeurs.map(::normaliserCompetence).toSortedSet()
