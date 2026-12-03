package fr.prixpierre.api.groupe;

/** Code postal attribué à une agence d'un groupe : elle seule reçoit les alertes de ce secteur. */
public record AttributionSecteur(String codePostal, String idAgence, String nomAgence) {
}
