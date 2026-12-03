package fr.prixpierre.api.baisse;

import java.time.LocalDate;

/**
 * Baisse du prix affiché d'une annonce : une ligne d'historique dont le prix est strictement inférieur à la
 * précédente. Une ligne au même prix (annonce republiée) n'est pas une baisse.
 *
 * @param ecartPourcent écart avec l'ancien prix, négatif, arrondi à une décimale
 */
public record BaissePrix(
        String idAnnonce,
        String ville,
        String codePostal,
        String typeBien,
        double surface,
        LocalDate dateChangement,
        int ancienPrix,
        int nouveauPrix,
        double ecartPourcent) {
}
