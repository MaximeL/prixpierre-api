package fr.prixpierre.api.alerte;

/** Bilan d'une génération d'alertes ou d'un envoi de récapitulatifs. */
public record ResultatGeneration(int nbAlertesCreees, int nbEmailsEnvoyes) {
}
