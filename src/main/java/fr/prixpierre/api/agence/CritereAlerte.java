package fr.prixpierre.api.agence;

/**
 * Critère d'alerte : un code postal obligatoire, et des filtres optionnels ({@code null} = pas de filtre).
 *
 * @param id       identifiant, {@code null} à la création
 * @param prixMax  budget maximum, comparé au nouveau prix après la baisse
 */
public record CritereAlerte(
        Long id,
        String codePostal,
        String typeBien,
        Double surfaceMin,
        Double surfaceMax,
        Integer prixMax) {
}
