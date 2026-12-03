package fr.prixpierre.api.baisse;

import java.time.LocalDate;

/** Critères optionnels de recherche des baisses ; un champ {@code null} ne filtre pas. */
public record FiltreBaisses(
        String ville,
        String codePostal,
        String typeBien,
        Double surfaceMin,
        Double surfaceMax,
        Integer prixMax,
        LocalDate depuis) {
}
