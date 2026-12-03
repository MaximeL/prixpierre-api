package fr.prixpierre.api.alerte;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Alerte reçue par une agence pour une baisse de prix.
 *
 * @param dateOuverture date d'ouverture dans l'application, {@code null} si l'alerte n'a pas été lue
 */
public record Alerte(
        long id,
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
