package fr.prixpierre.api.alerte;

import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import fr.prixpierre.api.agence.Agence;

/**
 * Envoi des alertes par e-mail : un message par alerte pour les agences en mode {@code immediat}, un
 * récapitulatif par agence pour celles en mode {@code quotidien}. Sans serveur SMTP configuré
 * ({@code spring.mail.host}), les messages sont écrits dans les logs.
 */
@Service
public class EnvoiAlertes {

    private static final Logger LOG = LoggerFactory.getLogger(EnvoiAlertes.class);
    private static final Locale FRANCAIS = Locale.FRANCE;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", FRANCAIS);

    private final AlerteRepository repository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final Clock horloge;
    private final String expediteur;
    private final String urlFront;

    public EnvoiAlertes(AlerteRepository repository, ObjectProvider<JavaMailSender> mailSender, Clock horloge,
            @Value("${prixpierre.alertes.expediteur:alertes@prixpierre.example}") String expediteur,
            @Value("${prixpierre.front.url:http://localhost:4200}") String urlFront) {
        this.repository = repository;
        this.mailSender = mailSender;
        this.horloge = horloge;
        this.expediteur = expediteur;
        this.urlFront = urlFront;
    }

    /** @return le nombre d'e-mails envoyés */
    public int envoyerAlertesImmediates() {
        var envoyes = 0;
        for (var alerte : repository.aEnvoyer(Agence.IMMEDIAT)) {
            var sujet = "Baisse de prix : %s %s à %s (%s %%)".formatted(alerte.typeBien(), surface(alerte),
                    alerte.ville(), pourcent(alerte.ecartPourcent()));
            var texte = "Bonjour,\n\nUne annonce de votre secteur vient de baisser de prix.\n\n"
                    + ligne(alerte) + "\n\nL'équipe PrixPierre\n";
            if (envoyer(alerte.email(), sujet, texte, List.of(alerte.id()))) {
                envoyes++;
            }
        }
        return envoyes;
    }

    /** @return le nombre d'e-mails envoyés, un par agence ayant des alertes en attente */
    public int envoyerRecapitulatifs() {
        var parAgence = repository.aEnvoyer(Agence.QUOTIDIEN).stream()
                .collect(Collectors.groupingBy(AlerteAEnvoyer::idAgence, LinkedHashMap::new, Collectors.toList()));
        var envoyes = 0;
        for (var alertes : parAgence.values()) {
            var sujet = "Alerte prix : %d baisse%s de prix dans vos secteurs".formatted(alertes.size(),
                    alertes.size() > 1 ? "s" : "");
            var texte = "Bonjour,\n\nVoici les baisses de prix repérées dans vos secteurs depuis notre dernier envoi.\n\n"
                    + alertes.stream().map(this::ligne).collect(Collectors.joining("\n\n"))
                    + "\n\nL'équipe PrixPierre\n";
            if (envoyer(alertes.getFirst().email(), sujet, texte, alertes.stream().map(AlerteAEnvoyer::id).toList())) {
                envoyes++;
            }
        }
        return envoyes;
    }

    private boolean envoyer(String destinataire, String sujet, String texte, List<Long> idsAlertes) {
        var sender = mailSender.getIfAvailable();
        if (sender == null) {
            LOG.info("E-mail non envoyé (pas de serveur SMTP configuré) à {} : {}\n{}", destinataire, sujet, texte);
        } else {
            var message = new SimpleMailMessage();
            message.setFrom(expediteur);
            message.setTo(destinataire);
            message.setSubject(sujet);
            message.setText(texte);
            try {
                sender.send(message);
            } catch (MailException e) {
                LOG.warn("Échec de l'envoi à {}, nouvel essai au prochain passage : {}", destinataire, e.getMessage());
                return false;
            }
        }
        repository.marquerEnvoyees(idsAlertes, LocalDateTime.now(horloge));
        return true;
    }

    private String ligne(AlerteAEnvoyer alerte) {
        return "- %s %s à %s (%s), le %s : %s € → %s € (%s %%)\n  %s/annonces/%s".formatted(
                alerte.typeBien(), surface(alerte), alerte.ville(), alerte.codePostal(),
                DATE.format(alerte.dateChangement()), euros(alerte.ancienPrix()), euros(alerte.nouveauPrix()),
                pourcent(alerte.ecartPourcent()), urlFront, alerte.idAnnonce());
    }

    private static String surface(AlerteAEnvoyer alerte) {
        return NumberFormat.getNumberInstance(FRANCAIS).format(alerte.surface()) + " m²";
    }

    private static String euros(int montant) {
        return NumberFormat.getIntegerInstance(FRANCAIS).format(montant);
    }

    private static String pourcent(double valeur) {
        var format = NumberFormat.getNumberInstance(FRANCAIS);
        format.setMinimumFractionDigits(1);
        format.setMaximumFractionDigits(1);
        return format.format(valeur);
    }
}
