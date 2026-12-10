package io.github.michaelsibony.planning.commun

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort

/** Page de résultats renvoyée par l'API (numérotation des pages à partir de 0). */
data class PageReponse<T>(
    val elements: List<T>,
    val total: Long,
    val page: Int,
    val taille: Int,
    val pages: Int,
)

fun <E, T> Page<E>.enPageReponse(transformation: (E) -> T): PageReponse<T> =
    PageReponse(
        elements = content.map(transformation),
        total = totalElements,
        page = number,
        taille = size,
        pages = totalPages,
    )

object Pagination {
    const val TAILLE_PAR_DEFAUT = 20
    const val TAILLE_MAXIMALE = 100

    /** Construit une requête de page en bornant les valeurs reçues. */
    fun requete(
        page: Int?,
        taille: Int?,
        tri: Sort,
    ): PageRequest {
        val numero = (page ?: 0).coerceAtLeast(0)
        val nombre = (taille ?: TAILLE_PAR_DEFAUT).coerceIn(1, TAILLE_MAXIMALE)
        return PageRequest.of(numero, nombre, tri)
    }
}
