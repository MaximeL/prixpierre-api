package fr.prixpierre.api.secteur;

/** Code postal où PrixPierre a au moins une annonce. */
public record Secteur(String ville, String codePostal, long nbAnnonces) {
}
