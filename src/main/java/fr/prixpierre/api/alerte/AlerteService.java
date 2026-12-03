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
    private final Clock horloge;
    private final int fenetreJours;

    public AlerteService(AlerteRepository repository, Clock horloge,
            @Value("${prixpierre.alertes.fenetre-jours:90}") int fenetreJours) {
        this.repository = repository;
        this.horloge = horloge;
        this.fenetreJours = fenetreJours;
    }

    /** Crée les alertes des baisses récentes qui correspondent aux critères des agences. */
    @Transactional
    public ResultatGeneration generer() {
        var aujourdhui = LocalDate.now(horloge);
        var nbAlertes = repository.generer(aujourdhui.minusDays(fenetreJours), aujourdhui, LocalDateTime.now(horloge));
        LOG.info("Alerte prix : {} alerte(s) créée(s)", nbAlertes);
        return new ResultatGeneration(nbAlertes);
    }
}
