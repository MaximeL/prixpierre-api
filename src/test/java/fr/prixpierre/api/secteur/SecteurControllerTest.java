package fr.prixpierre.api.secteur;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import fr.prixpierre.api.TestApi;

@TestApi
class SecteurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeLesCodesPostauxCouverts() throws Exception {
        mockMvc.perform(get("/secteurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(27))
                .andExpect(jsonPath("$[0].ville").value("Bordeaux"))
                .andExpect(jsonPath("$[0].codePostal").value("33300"))
                .andExpect(jsonPath("$[0].nbAnnonces").value(2));
    }
}
