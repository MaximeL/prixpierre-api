package fr.prixpierre.api.groupe;

import java.util.List;

import fr.prixpierre.api.agence.Agence;

/** Groupe multi-sites ou réseau, avec ses agences et l'attribution de ses codes postaux. */
public record Groupe(String id, String nom, List<Agence> agences, List<AttributionSecteur> secteurs) {
}
