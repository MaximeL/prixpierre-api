package fr.prixpierre.api.groupe;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Alerte d'une agence du groupe, vue par la direction du groupe ou la tête de réseau. */
public record AlerteDuGroupe(
        long id,
        String idAgence,
        String nomAgence,
        String idAnnonce,
        String ville,
        String codePostal,
        String typeBien,
        double surface,
        LocalDate dateChangement,
        int ancienPrix,
        int nouveauPrix,
        double ecartPourcent,
        LocalDateTime dateCreation,
        LocalDateTime dateOuverture) {
}
