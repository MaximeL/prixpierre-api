package fr.prixpierre.api;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Horloge de l'application, remplaçable en test pour figer la date du jour. */
@Configuration
public class HorlogeConfig {

    public static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");

    @Bean
    public Clock horloge() {
        return Clock.system(FUSEAU);
    }
}
