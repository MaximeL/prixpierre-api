package fr.prixpierre.api.alerte;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class AlerteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void genereLesAlertesDesBaissesDes90DerniersJours() throws Exception {
        // Depuis le 4 septembre : AG-1001 (75011 le 4/09, 75012 le 13/09), AG-1002 (59160), AG-1003 (31300, 99 m²).
        mockMvc.perform(post("/alertes/generer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbAlertesCreees").value(4));

        mockMvc.perform(get("/agences/AG-1001/alertes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].idAnnonce").value("PP-002252"))
                .andExpect(jsonPath("$[0].ancienPrix").value(1049000))
                .andExpect(jsonPath("$[0].nouveauPrix").value(957000))
                .andExpect(jsonPath("$[0].ecartPourcent").value(-8.8))
                .andExpect(jsonPath("$[0].dateOuverture").doesNotExist());
        mockMvc.perform(get("/agences/AG-1003/alertes"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAnnonce").value("PP-002517"));
        mockMvc.perform(get("/agences/AG-1004/alertes")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void neCreeJamaisDeuxFoisLaMemeAlerte() throws Exception {
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbAlertesCreees").value(4));
        mockMvc.perform(post("/alertes/generer")).andExpect(jsonPath("$.nbAlertesCreees").value(0));
    }

    @Test
    void creeUneSeuleAlerteQuandPlusieursCriteresCorrespondent() throws Exception {
        mockMvc.perform(post("/agences/AG-1002/criteres")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"codePostal\": \"59160\", \"typeBien\": \"appartement\"}"));
        mockMvc.perform(post("/alertes/generer"));
        mockMvc.perform(get("/agences/AG-1002/alertes")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void marqueUneAlerteCommeOuverte() throws Exception {
        mockMvc.perform(post("/alertes/generer"));
        var id = mockMvc.perform(get("/agences/AG-1002/alertes"))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(post("/agences/AG-1002/alertes/" + id + "/ouverture")).andExpect(status().isNoContent());

        mockMvc.perform(get("/agences/AG-1002/alertes").param("nonLues", "true"))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/agences/AG-1002/alertes"))
                .andExpect(jsonPath("$[0].dateOuverture").value("2026-12-03T10:00:00"));
    }

    @Test
    void neMarquePasLAlerteDUneAutreAgence() throws Exception {
        mockMvc.perform(post("/alertes/generer"));
        var id = mockMvc.perform(get("/agences/AG-1002/alertes"))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(post("/agences/AG-1001/alertes/" + id + "/ouverture")).andExpect(status().isNotFound());
    }

    @Test
    void renvoie404PourLesAlertesDUneAgenceInconnue() throws Exception {
        mockMvc.perform(get("/agences/AG-9999/alertes")).andExpect(status().isNotFound());
    }
}
