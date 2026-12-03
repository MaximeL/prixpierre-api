package fr.prixpierre.api.alerte;

import java.time.LocalDate;

/** Alerte pas encore envoyée par e-mail, avec les coordonnées de l'agence destinataire. */
public record AlerteAEnvoyer(
        long id,
        String idAgence,
        String nomAgence,
        String email,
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
