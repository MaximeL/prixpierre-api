package fr.prixpierre.api.alerte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class EnvoiAlertesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JavaMailSender mailSender;

    @Test
    void envoieUnEMailParAlerteAuxAgencesEnModeImmediat() throws Exception {
        // AG-1001 (2 alertes) et AG-1003 (1 alerte) sont en mode immédiat ; AG-1002 attend son récapitulatif.
        mockMvc.perform(post("/alertes/generer"))
                .andExpect(jsonPath("$.nbAlertesCreees").value(4))
                .andExpect(jsonPath("$.nbEmailsEnvoyes").value(3));

        var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(3)).send(messages.capture());
        var premier = messages.getAllValues().getFirst();
        assertThat(premier.getTo()).containsExactly("contact@agence-du-marais.example");
        assertThat(premier.getFrom()).isEqualTo("alertes@prixpierre.example");
        assertThat(premier.getSubject()).isEqualTo("Baisse de prix : appartement 82,1 m² à Paris (-8,8 %)");
        assertThat(premier.getText())
                .contains("13 septembre 2026")
                .contains("1 049 000 € → 957 000 €")
                .contains("http://localhost:4200/annonces/PP-002252");
    }

    @Test
    void nEnvoiePasDeuxFoisLaMemeAlerte() throws Exception {
        mockMvc.perform(post("/alertes/generer"));
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(0));
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void envoieUnRecapitulatifParAgenceEnModeQuotidien() throws Exception {
        mockMvc.perform(put("/agences/AG-1001/preferences")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"modeEnvoi\": \"quotidien\"}"));
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(1));

        mockMvc.perform(post("/alertes/recapitulatif")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(2));
        mockMvc.perform(post("/alertes/recapitulatif")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(0));

        var messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(3)).send(messages.capture());
        var recapitulatif = messages.getAllValues().get(1);
        assertThat(recapitulatif.getTo()).containsExactly("contact@agence-du-marais.example");
        assertThat(recapitulatif.getSubject()).isEqualTo("Alerte prix : 2 baisses de prix dans vos secteurs");
        assertThat(recapitulatif.getText()).contains("PP-002252").contains("PP-002331");
    }

    @Test
    void retenteLEnvoiApresUnEchec() throws Exception {
        doThrow(new MailSendException("SMTP indisponible")).when(mailSender).send(any(SimpleMailMessage.class));
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(0));

        org.mockito.Mockito.reset(mailSender);
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbEmailsEnvoyes").value(3));
    }

    @Test
    void nEnvoieRienAUneAgenceSansCritere() throws Exception {
        mockMvc.perform(post("/alertes/generer"));
        verify(mailSender, never()).send(org.mockito.ArgumentMatchers.<SimpleMailMessage>argThat(
                m -> m.getTo()[0].contains("nansouty")));
    }
}
