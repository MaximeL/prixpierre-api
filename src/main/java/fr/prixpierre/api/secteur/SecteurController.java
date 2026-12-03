package fr.prixpierre.api.secteur;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/secteurs")
public class SecteurController {

    private final JdbcClient jdbc;

    public SecteurController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Villes et codes postaux couverts, triés par ville puis code postal. */
    @GetMapping
    public List<Secteur> lister() {
        return jdbc.sql("""
                SELECT ville, code_postal, COUNT(*) AS nb_annonces
                FROM annonce
                GROUP BY ville, code_postal
                ORDER BY ville, code_postal
                """)
                .query(Secteur.class)
                .list();
    }
}
