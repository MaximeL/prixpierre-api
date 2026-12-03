package fr.prixpierre.api.alerte;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Tâches planifiées d'Alerte prix, désactivables avec {@code prixpierre.alertes.planification=false}. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "prixpierre.alertes.planification", havingValue = "true", matchIfMissing = true)
public class PlanificationAlertes {

    private final AlerteService service;

    public PlanificationAlertes(AlerteService service) {
        this.service = service;
    }

    /** Génère les alertes au démarrage puis à intervalle régulier. */
    @Scheduled(initialDelayString = "PT5S", fixedDelayString = "${prixpierre.alertes.delai-generation:PT5M}")
    public void genererLesAlertes() {
        service.generer();
    }

    /** Récapitulatif quotidien des agences en mode quotidien. */
    @Scheduled(cron = "${prixpierre.alertes.cron-recapitulatif:0 0 7 * * *}", zone = "Europe/Paris")
    public void envoyerLesRecapitulatifs() {
        service.envoyerRecapitulatifs();
    }
}
