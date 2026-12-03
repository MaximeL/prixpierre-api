package fr.prixpierre.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Clock;
import java.time.Instant;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Test d'intégration sur la base H2 réelle : date du jour figée au 3 décembre 2026, tâches planifiées
 * désactivées, envoi d'e-mails simulé, et chaque test annulé en fin d'exécution pour ne pas modifier les
 * données des autres. Tous les tests partagent ce même contexte, et donc la même base H2.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = "prixpierre.alertes.planification=false")
@AutoConfigureMockMvc
@Import(TestApi.HorlogeFigee.class)
@MockitoBean(types = JavaMailSender.class)
@Transactional
public @interface TestApi {

    @TestConfiguration
    class HorlogeFigee {

        @Bean
        @Primary
        Clock horlogeFigee() {
            return Clock.fixed(Instant.parse("2026-12-03T09:00:00Z"), HorlogeConfig.FUSEAU);
        }
    }
}
