package fr.prixpierre.api.annonce;

import java.time.LocalDate;

/**
 * Prix affiché d'une annonce à une date. La première ligne d'un historique est le prix de publication.
 */
public record HistoriquePrix(LocalDate dateChangement, int prix) {
}
