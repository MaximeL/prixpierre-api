package fr.prixpierre.api.alerte;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlerteService {

    private static final Logger LOG = LoggerFactory.getLogger(AlerteService.class);

    private final AlerteRepository repository;
    private final EnvoiAlertes envoi;
    private final Clock horloge;
    private final int fenetreJours;

    public AlerteService(AlerteRepository repository, EnvoiAlertes envoi, Clock horloge,
            @Value("${prixpierre.alertes.fenetre-jours:90}") int fenetreJours) {
        this.repository = repository;
        this.envoi = envoi;
        this.horloge = horloge;
        this.fenetreJours = fenetreJours;
    }

    /**
     * Crée les alertes des baisses récentes qui correspondent aux critères des agences, puis envoie par e-mail
     * celles des agences en mode immédiat.
     */
    @Transactional
    public ResultatGeneration generer() {
        var aujourdhui = LocalDate.now(horloge);
        var nbAlertes = repository.generer(aujourdhui.minusDays(fenetreJours), aujourdhui, LocalDateTime.now(horloge));
        var nbEmails = envoi.envoyerAlertesImmediates();
        LOG.info("Alerte prix : {} alerte(s) créée(s), {} e-mail(s) envoyé(s)", nbAlertes, nbEmails);
        return new ResultatGeneration(nbAlertes, nbEmails);
    }

    /** Envoie le récapitulatif des alertes en attente aux agences en mode quotidien. */
    @Transactional
    public ResultatGeneration envoyerRecapitulatifs() {
        var nbEmails = envoi.envoyerRecapitulatifs();
        LOG.info("Alerte prix : {} récapitulatif(s) envoyé(s)", nbEmails);
        return new ResultatGeneration(0, nbEmails);
    }
}
