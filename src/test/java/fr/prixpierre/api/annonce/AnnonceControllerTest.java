package fr.prixpierre.api.annonce;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class AnnonceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeToutesLesAnnonces() throws Exception {
        mockMvc.perform(get("/annonces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(40));
    }

    @Test
    void filtreParVille() throws Exception {
        mockMvc.perform(get("/annonces").param("ville", "Lyon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].ville").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is("Lyon"))));
    }

    @Test
    void renvoieLeDetailDUneAnnonce() throws Exception {
        mockMvc.perform(get("/annonces/PP-001669"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ville").value("Lyon"))
                .andExpect(jsonPath("$.prix").value(241000));
    }

    @Test
    void renvoie404PourUneAnnonceInconnue() throws Exception {
        mockMvc.perform(get("/annonces/PP-999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void renvoieLHistoriqueDesPrixDuPlusAncienAuPlusRecent() throws Exception {
        mockMvc.perform(get("/annonces/PP-001694/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].dateChangement").value("2026-03-17"))
                .andExpect(jsonPath("$[0].prix").value(210000))
                .andExpect(jsonPath("$[2].prix").value(192000));
    }

    @Test
    void renvoieUnHistoriqueVidePourUneAnnonceSansChangement() throws Exception {
        mockMvc.perform(get("/annonces/PP-001669/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void ignoreLesChangementsDatesDansLeFutur() throws Exception {
        mockMvc.perform(get("/annonces/PP-002749/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].prix").value(231000));
    }

    @Test
    void renvoie404PourLHistoriqueDUneAnnonceInconnue() throws Exception {
        mockMvc.perform(get("/annonces/PP-999999/historique"))
                .andExpect(status().isNotFound());
    }
}
