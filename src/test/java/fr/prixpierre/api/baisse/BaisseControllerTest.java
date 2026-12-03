package fr.prixpierre.api.baisse;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class BaisseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeToutesLesBaissesConnuesAujourdhui() throws Exception {
        // 21 baisses : la répétition de prix de PP-001928 et le changement futur de PP-002749 sont exclus.
        mockMvc.perform(get("/baisses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(21))
                .andExpect(jsonPath("$[0].idAnnonce").value("PP-002658"))
                .andExpect(jsonPath("$[0].dateChangement").value("2026-11-27"))
                .andExpect(jsonPath("$[0].ancienPrix").value(341000))
                .andExpect(jsonPath("$[0].nouveauPrix").value(318000))
                .andExpect(jsonPath("$[0].ecartPourcent").value(-6.7));
    }

    @Test
    void ignoreUneRepetitionDuMemePrix() throws Exception {
        mockMvc.perform(get("/baisses").param("codePostal", "31100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idAnnonce").value("PP-001928"))
                .andExpect(jsonPath("$[0].dateChangement").value("2026-06-02"));
    }

    @Test
    void filtreParCritères() throws Exception {
        mockMvc.perform(get("/baisses")
                        .param("ville", "Toulouse")
                        .param("typeBien", "appartement")
                        .param("surfaceMin", "90")
                        .param("prixMax", "510000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].ville").value(everyItem(is("Toulouse"))));
    }

    @Test
    void filtreParDate() throws Exception {
        mockMvc.perform(get("/baisses").param("depuis", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void refuseUneSurfaceMinSupérieureALaSurfaceMax() throws Exception {
        mockMvc.perform(get("/baisses").param("surfaceMin", "100").param("surfaceMax", "50"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void calculeLesStatistiquesParSecteur() throws Exception {
        // 31200 (Toulouse) : PP-001714 baisse deux fois, -8,5 % puis -0,6 %.
        mockMvc.perform(get("/baisses/secteurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(27))
                .andExpect(jsonPath("$[?(@.codePostal == '31200')].nbAnnonces").value(2))
                .andExpect(jsonPath("$[?(@.codePostal == '31200')].nbAnnoncesEnBaisse").value(1))
                .andExpect(jsonPath("$[?(@.codePostal == '31200')].nbBaisses").value(2))
                .andExpect(jsonPath("$[?(@.codePostal == '31200')].baisseMoyennePourcent").value(-4.6))
                .andExpect(jsonPath("$[?(@.codePostal == '69008')].nbBaisses").value(0))
                .andExpect(jsonPath("$[?(@.codePostal == '69008')].baisseMoyennePourcent").value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())));
    }

    @Test
    void limiteLesStatistiquesAUnePeriode() throws Exception {
        mockMvc.perform(get("/baisses/secteurs").param("depuis", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codePostal").value("31300"))
                .andExpect(jsonPath("$[0].nbBaisses").value(1))
                .andExpect(jsonPath("$[1].codePostal").value("59160"))
                .andExpect(jsonPath("$[2].nbBaisses").value(0));
    }
}
