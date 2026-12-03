package fr.prixpierre.api.agence;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class AgenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeLesAgences() throws Exception {
        mockMvc.perform(get("/agences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].nom").value("Agence du Marais"));
    }

    @Test
    void renvoie404PourUneAgenceInconnue() throws Exception {
        mockMvc.perform(get("/agences/AG-9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/agences/AG-9999/criteres")).andExpect(status().isNotFound());
    }

    @Test
    void modifieLeModeDEnvoi() throws Exception {
        mockMvc.perform(put("/agences/AG-1001/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modeEnvoi\": \"quotidien\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modeEnvoi").value("quotidien"));
    }

    @Test
    void refuseUnModeDEnvoiInconnu() throws Exception {
        mockMvc.perform(put("/agences/AG-1001/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modeEnvoi\": \"sms\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listeLesCriteresDUneAgence() throws Exception {
        mockMvc.perform(get("/agences/AG-1003/criteres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].codePostal").value("31300"))
                .andExpect(jsonPath("$[1].surfaceMin").value(80.0));
    }

    @Test
    void ajouteEtSupprimeUnCritere() throws Exception {
        mockMvc.perform(post("/agences/AG-1004/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"33300\", \"typeBien\": \"\", \"prixMax\": 800000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.typeBien").doesNotExist())
                .andExpect(jsonPath("$.prixMax").value(800000));

        var id = mockMvc.perform(get("/agences/AG-1004/criteres"))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/agences/AG-1004/criteres/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/agences/AG-1004/criteres")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void neSupprimePasLeCritereDUneAutreAgence() throws Exception {
        mockMvc.perform(delete("/agences/AG-1004/criteres/1")).andExpect(status().isNotFound());
    }

    @Test
    void refuseUnCritereEnDouble() throws Exception {
        mockMvc.perform(post("/agences/AG-1003/criteres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codePostal\": \"31200\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void refuseUnCritereInvalide() throws Exception {
        for (var corps : new String[] {
                "{\"codePostal\": \"750\"}",
                "{\"codePostal\": \"75011\", \"typeBien\": \"chateau\"}",
                "{\"codePostal\": \"75011\", \"surfaceMin\": 100, \"surfaceMax\": 50}",
                "{\"codePostal\": \"75011\", \"prixMax\": 0}" }) {
            mockMvc.perform(post("/agences/AG-1004/criteres").contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isBadRequest());
        }
    }
}
