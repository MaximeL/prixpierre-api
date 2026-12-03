package fr.prixpierre.api.groupe;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import fr.prixpierre.api.agence.Agence;

@Repository
public class GroupeRepository {

    private final JdbcClient jdbc;

    public GroupeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> nom(String idGroupe) {
        return jdbc.sql("SELECT nom FROM groupe WHERE id = :id").param("id", idGroupe).query(String.class).optional();
    }

    public List<Agence> agences(String idGroupe) {
        return jdbc.sql("SELECT id, nom, ville, email, groupe_id, mode_envoi FROM agence WHERE groupe_id = :id ORDER BY nom")
                .param("id", idGroupe)
                .query(Agence.class)
                .list();
    }

    public List<AttributionSecteur> attributions(String idGroupe) {
        return jdbc.sql("""
                SELECT s.code_postal, s.id_agence, ag.nom AS nom_agence
                FROM attribution_secteur s JOIN agence ag ON ag.id = s.id_agence
                WHERE s.groupe_id = :id ORDER BY s.code_postal
                """)
                .param("id", idGroupe)
                .query(AttributionSecteur.class)
                .list();
    }

    public Optional<AttributionSecteur> attribution(String idGroupe, String codePostal) {
        return jdbc.sql("""
                SELECT s.code_postal, s.id_agence, ag.nom AS nom_agence
                FROM attribution_secteur s JOIN agence ag ON ag.id = s.id_agence
                WHERE s.groupe_id = :id AND s.code_postal = :codePostal
                """)
                .param("id", idGroupe)
                .param("codePostal", codePostal)
                .query(AttributionSecteur.class)
                .optional();
    }

    public void attribuer(String idGroupe, String codePostal, String idAgence) {
        jdbc.sql("""
                MERGE INTO attribution_secteur (groupe_id, code_postal, id_agence)
                KEY (groupe_id, code_postal) VALUES (:id, :codePostal, :idAgence)
                """)
                .param("id", idGroupe)
                .param("codePostal", codePostal)
                .param("idAgence", idAgence)
                .update();
    }

    /** Transfère à l'agence les critères des autres agences du groupe sur ce code postal. */
    public void transfererCriteres(String idGroupe, String codePostal, String idAgence) {
        jdbc.sql("""
                UPDATE critere_alerte SET id_agence = :idAgence
                WHERE code_postal = :codePostal
                  AND id_agence IN (SELECT id FROM agence WHERE groupe_id = :id)
                """)
                .param("id", idGroupe)
                .param("codePostal", codePostal)
                .param("idAgence", idAgence)
                .update();
    }

    /** Libère le code postal si l'agence n'a plus aucun critère dessus. */
    public void libererSiInutilise(String idGroupe, String codePostal, String idAgence) {
        jdbc.sql("""
                DELETE FROM attribution_secteur
                WHERE groupe_id = :id AND code_postal = :codePostal AND id_agence = :idAgence
                  AND NOT EXISTS (SELECT 1 FROM critere_alerte
                                  WHERE id_agence = :idAgence AND code_postal = :codePostal)
                """)
                .param("id", idGroupe)
                .param("codePostal", codePostal)
                .param("idAgence", idAgence)
                .update();
    }

    public List<AlerteDuGroupe> alertes(String idGroupe) {
        return jdbc.sql("""
                SELECT al.id, ag.id AS id_agence, ag.nom AS nom_agence, al.id_annonce, a.ville, a.code_postal,
                       a.type_bien, a.surface, al.date_changement, al.ancien_prix, al.nouveau_prix,
                       CAST(ROUND((al.nouveau_prix - al.ancien_prix) * 100.0 / al.ancien_prix, 1) AS DOUBLE) AS ecart_pourcent,
                       al.date_creation, al.date_ouverture
                FROM alerte al
                JOIN agence ag ON ag.id = al.id_agence
                JOIN annonce a ON a.id = al.id_annonce
                WHERE ag.groupe_id = :id
                ORDER BY al.date_changement DESC, al.id DESC
                """)
                .param("id", idGroupe)
                .query(AlerteDuGroupe.class)
                .list();
    }
}
