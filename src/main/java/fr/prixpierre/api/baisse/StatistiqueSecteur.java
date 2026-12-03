package fr.prixpierre.api.baisse;

/**
 * Baisses de prix d'un secteur (code postal) sur une période.
 *
 * @param baisseMoyennePourcent  moyenne des écarts en %, {@code null} si aucune baisse
 * @param baisseMedianePourcent  médiane des écarts en %, {@code null} si aucune baisse
 */
public record StatistiqueSecteur(
        String ville,
        String codePostal,
        long nbAnnonces,
        long nbAnnoncesEnBaisse,
        long nbBaisses,
        Double baisseMoyennePourcent,
        Double baisseMedianePourcent) {
}
