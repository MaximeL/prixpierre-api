package fr.prixpierre.api.alerte;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import fr.prixpierre.api.baisse.BaisseRepository;

@Repository
public class AlerteRepository {

    static final String COLONNES = """
            al.id, al.id_annonce, a.ville, a.code_postal, a.type_bien, a.surface, al.date_changement,
            al.ancien_prix, al.nouveau_prix,
            CAST(ROUND((al.nouveau_prix - al.ancien_prix) * 100.0 / al.ancien_prix, 1) AS DOUBLE) AS ecart_pourcent,
            al.date_creation, al.date_ouverture
            """;

    private final JdbcClient jdbc;

    public AlerteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Crée une alerte pour chaque couple (agence, baisse) où la baisse, survenue entre {@code debut} et
     * {@code aujourdhui}, correspond à au moins un critère de l'agence. Une alerte existante n'est jamais recréée.
     *
     * @return le nombre d'alertes créées
     */
    public int generer(LocalDate debut, LocalDate aujourdhui, LocalDateTime maintenant) {
        return jdbc.sql("""
                INSERT INTO alerte (id_agence, id_annonce, date_changement, ancien_prix, nouveau_prix, date_creation)
                SELECT DISTINCT c.id_agence, b.id_annonce, b.date_changement, b.ancien_prix, b.nouveau_prix, :maintenant
                FROM """ + BaisseRepository.BAISSES + """
                JOIN annonce a ON a.id = b.id_annonce
                JOIN critere_alerte c ON c.code_postal = a.code_postal
                JOIN agence ag ON ag.id = c.id_agence
                     AND (c.type_bien IS NULL OR c.type_bien = a.type_bien)
                     AND (c.surface_min IS NULL OR a.surface >= c.surface_min)
                     AND (c.surface_max IS NULL OR a.surface <= c.surface_max)
                     AND (c.prix_max IS NULL OR b.nouveau_prix <= c.prix_max)
                WHERE b.date_changement >= :debut
                  -- Dans un groupe, seule l'agence à qui le code postal est attribué reçoit l'alerte.
                  AND (ag.groupe_id IS NULL OR EXISTS (SELECT 1 FROM attribution_secteur s
                                                       WHERE s.groupe_id = ag.groupe_id
                                                         AND s.code_postal = a.code_postal
                                                         AND s.id_agence = ag.id))
                  AND NOT EXISTS (SELECT 1 FROM alerte x
                                  WHERE x.id_agence = c.id_agence
                                    AND x.id_annonce = b.id_annonce
                                    AND x.date_changement = b.date_changement)
                """)
                .param("debut", debut)
                .param("aujourdhui", aujourdhui)
                .param("maintenant", maintenant)
                .update();
    }

    /** Alertes d'une agence, les plus récentes baisses en premier. */
    public List<Alerte> lister(String idAgence, boolean nonLuesSeulement) {
        return jdbc.sql("SELECT " + COLONNES + """
                FROM alerte al JOIN annonce a ON a.id = al.id_annonce
                WHERE al.id_agence = :idAgence
                """ + (nonLuesSeulement ? " AND al.date_ouverture IS NULL" : "") + """
                 ORDER BY al.date_changement DESC, al.id DESC
                """)
                .param("idAgence", idAgence)
                .query(Alerte.class)
                .list();
    }

    /**
     * Marque une alerte comme ouverte, sans écraser une première ouverture.
     *
     * @return {@code true} si l'alerte existe et appartient à l'agence
     */
    public boolean ouvrir(String idAgence, long idAlerte, LocalDateTime maintenant) {
        var existe = jdbc.sql("SELECT COUNT(*) FROM alerte WHERE id = :id AND id_agence = :idAgence")
                .param("id", idAlerte)
                .param("idAgence", idAgence)
                .query(Long.class)
                .single() == 1;
        if (existe) {
            jdbc.sql("UPDATE alerte SET date_ouverture = :maintenant WHERE id = :id AND date_ouverture IS NULL")
                    .param("maintenant", maintenant)
                    .param("id", idAlerte)
                    .update();
        }
        return existe;
    }

    /** Alertes pas encore envoyées des agences dans le mode d'envoi donné, groupées par agence. */
    public List<AlerteAEnvoyer> aEnvoyer(String modeEnvoi) {
        return jdbc.sql("""
                SELECT al.id, ag.id AS id_agence, ag.nom AS nom_agence, ag.email, al.id_annonce, a.ville, a.code_postal,
                       a.type_bien, a.surface, al.date_changement, al.ancien_prix, al.nouveau_prix,
                       CAST(ROUND((al.nouveau_prix - al.ancien_prix) * 100.0 / al.ancien_prix, 1) AS DOUBLE) AS ecart_pourcent
                FROM alerte al
                JOIN agence ag ON ag.id = al.id_agence
                JOIN annonce a ON a.id = al.id_annonce
                WHERE al.date_envoi IS NULL AND ag.mode_envoi = :mode
                ORDER BY ag.id, al.date_changement DESC, al.id
                """)
                .param("mode", modeEnvoi)
                .query(AlerteAEnvoyer.class)
                .list();
    }

    public void marquerEnvoyees(List<Long> ids, LocalDateTime maintenant) {
        if (ids.isEmpty()) {
            return;
        }
        jdbc.sql("UPDATE alerte SET date_envoi = :maintenant WHERE id IN (:ids)")
                .param("maintenant", maintenant)
                .param("ids", ids)
                .update();
    }
}
