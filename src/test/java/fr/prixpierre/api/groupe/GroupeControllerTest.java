package fr.prixpierre.api.groupe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import fr.prixpierre.api.TestApi;

@TestApi
class GroupeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Test
    void decritLeGroupeSesAgencesEtSesSecteurs() throws Exception {
        mockMvc.perform(get("/groupes/GR-BUSCA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Busca Immobilier Groupe"))
                .andExpect(jsonPath("$.agences.length()").value(2))
                .andExpect(jsonPath("$.secteurs.length()").value(3))
                .andExpect(jsonPath("$.secteurs[0].codePostal").value("31100"))
                .andExpect(jsonPath("$.secteurs[0].idAgence").value("AG-1005"));
    }

    @Test
    void renvoie404PourUnGroupeInconnu() throws Exception {
        mockMvc.perform(get("/groupes/GR-INCONNU")).andExpect(status().isNotFound());
    }

    @Test
    void refuseUnCodePostalAttribueAUneAutreAgenceDuGroupe() throws Exception {
        mockMvc.perform(post("/agences/AG-1005/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31300\"}"))
                .andExpect(status().isConflict())
                .andExpect(resultat -> assertThat(((ResponseStatusException) resultat.getResolvedException()).getReason())
                        .isEqualTo("Le code postal 31300 est attribué à Busca Immobilier Toulouse dans votre groupe"));
    }

    @Test
    void attribueUnCodePostalLibreALaPremiereAgenceQuiLeChoisit() throws Exception {
        mockMvc.perform(post("/agences/AG-1005/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31400\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/groupes/GR-BUSCA"))
                .andExpect(jsonPath("$.secteurs[?(@.codePostal == '31400')].idAgence").value("AG-1005"));
        mockMvc.perform(post("/agences/AG-1003/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31400\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void libereLeCodePostalQuandLAgenceSupprimeSonDernierCritere() throws Exception {
        var id = mockMvc.perform(get("/agences/AG-1005/criteres"))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        mockMvc.perform(delete("/agences/AG-1005/criteres/" + id)).andExpect(status().isNoContent());

        mockMvc.perform(get("/groupes/GR-BUSCA")).andExpect(jsonPath("$.secteurs.length()").value(2));
        mockMvc.perform(post("/agences/AG-1003/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31100\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void neLimitePasLesAgencesIndependantes() throws Exception {
        // AG-1004 n'a pas de groupe : elle peut suivre 31300 comme AG-1003.
        mockMvc.perform(post("/agences/AG-1004/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31300\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void reattribueUnCodePostalAvecSesCriteres() throws Exception {
        mockMvc.perform(put("/groupes/GR-BUSCA/secteurs/31300")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idAgence\": \"AG-1005\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secteurs[?(@.codePostal == '31300')].idAgence").value("AG-1005"));

        mockMvc.perform(get("/agences/AG-1003/criteres")).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/agences/AG-1005/criteres")).andExpect(jsonPath("$.length()").value(2));

        // La baisse de PP-002517 (31300) part désormais vers AG-1005, et plus vers AG-1003.
        mockMvc.perform(post("/alertes/generer"));
        mockMvc.perform(get("/agences/AG-1005/alertes"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAnnonce").value("PP-002517"));
        mockMvc.perform(get("/agences/AG-1003/alertes")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void refuseDAttribuerAUneAgenceHorsDuGroupe() throws Exception {
        mockMvc.perform(put("/groupes/GR-BUSCA/secteurs/31300")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idAgence\": \"AG-1001\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void neGenereQuUneAlerteParBaisseDansLeGroupe() throws Exception {
        // AG-1005 suit 31300 sans en être attributaire (insertion directe) : seule AG-1003 est alertée.
        JdbcClient.create(dataSource)
                .sql("INSERT INTO critere_alerte (id_agence, code_postal) VALUES ('AG-1005', '31300')")
                .update();
        mockMvc.perform(post("/alertes/generer"));
        mockMvc.perform(get("/groupes/GR-BUSCA/alertes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAgence").value("AG-1003"))
                .andExpect(jsonPath("$[0].nomAgence").value("Busca Immobilier Toulouse"));
    }
}
