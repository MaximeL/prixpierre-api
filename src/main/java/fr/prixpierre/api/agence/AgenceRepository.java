package fr.prixpierre.api.agence;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AgenceRepository {

    private final JdbcClient jdbc;

    public AgenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Agence> findAll() {
        return jdbc.sql("SELECT id, nom, ville, email, groupe_id, mode_envoi FROM agence ORDER BY nom")
                .query(Agence.class)
                .list();
    }

    public Optional<Agence> findById(String id) {
        return jdbc.sql("SELECT id, nom, ville, email, groupe_id, mode_envoi FROM agence WHERE id = :id")
                .param("id", id)
                .query(Agence.class)
                .optional();
    }

    public void modifierModeEnvoi(String id, String modeEnvoi) {
        jdbc.sql("UPDATE agence SET mode_envoi = :mode WHERE id = :id")
                .param("mode", modeEnvoi)
                .param("id", id)
                .update();
    }

    public List<CritereAlerte> criteres(String idAgence) {
        return jdbc.sql("""
                SELECT id, code_postal, type_bien, surface_min, surface_max, prix_max
                FROM critere_alerte WHERE id_agence = :idAgence ORDER BY code_postal, id
                """)
                .param("idAgence", idAgence)
                .query(CritereAlerte.class)
                .list();
    }

    public CritereAlerte ajouterCritere(String idAgence, CritereAlerte critere) {
        var cle = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO critere_alerte (id_agence, code_postal, type_bien, surface_min, surface_max, prix_max)
                VALUES (:idAgence, :codePostal, :typeBien, :surfaceMin, :surfaceMax, :prixMax)
                """)
                .param("idAgence", idAgence)
                .param("codePostal", critere.codePostal())
                .param("typeBien", critere.typeBien())
                .param("surfaceMin", critere.surfaceMin())
                .param("surfaceMax", critere.surfaceMax())
                .param("prixMax", critere.prixMax())
                .update(cle, "id");
        return new CritereAlerte(cle.getKey().longValue(), critere.codePostal(), critere.typeBien(),
                critere.surfaceMin(), critere.surfaceMax(), critere.prixMax());
    }

    /** @return {@code true} si le critère existait et appartenait à l'agence */
    public boolean supprimerCritere(String idAgence, long idCritere) {
        return jdbc.sql("DELETE FROM critere_alerte WHERE id = :id AND id_agence = :idAgence")
                .param("id", idCritere)
                .param("idAgence", idAgence)
                .update() == 1;
    }
}
