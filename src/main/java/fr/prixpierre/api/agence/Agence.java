package fr.prixpierre.api.agence;

/**
 * Agence abonnée à Alerte prix.
 *
 * @param groupeId  groupe multi-sites ou réseau ({@code /groupes/{id}}), {@code null} pour une agence indépendante
 * @param modeEnvoi {@code immediat} (un e-mail par baisse) ou {@code quotidien} (récapitulatif)
 */
public record Agence(String id, String nom, String ville, String email, String groupeId, String modeEnvoi) {

    public static final String IMMEDIAT = "immediat";
    public static final String QUOTIDIEN = "quotidien";
}
