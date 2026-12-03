package fr.prixpierre.api.baisse;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BaisseRepository {

    /**
     * Sous-requête des baisses de prix connues au {@code :aujourdhui}, aliasée {@code b}. Colonnes :
     * id_annonce, date_changement, ancien_prix, nouveau_prix, ecart_pourcent. Réutilisée par la génération
     * des alertes.
     */
    public static final String BAISSES = """
            (SELECT id_annonce, date_changement, ancien_prix, prix AS nouveau_prix,
                    CAST(ROUND((prix - ancien_prix) * 100.0 / ancien_prix, 1) AS DOUBLE) AS ecart_pourcent
             FROM (SELECT id_annonce, date_changement, prix,
                          LAG(prix) OVER (PARTITION BY id_annonce ORDER BY date_changement, id) AS ancien_prix
                   FROM historique_prix
                   WHERE date_changement <= :aujourdhui) h
             WHERE ancien_prix IS NOT NULL AND prix < ancien_prix) b
            """;

    private final JdbcClient jdbc;
    private final Clock horloge;

    public BaisseRepository(JdbcClient jdbc, Clock horloge) {
        this.jdbc = jdbc;
        this.horloge = horloge;
    }

    /** Baisses correspondant au filtre, de la plus récente à la plus ancienne. */
    public List<BaissePrix> lister(FiltreBaisses filtre) {
        var conditions = new ArrayList<String>();
        var requete = new StringBuilder("""
                SELECT b.id_annonce, a.ville, a.code_postal, a.type_bien, a.surface,
                       b.date_changement, b.ancien_prix, b.nouveau_prix, b.ecart_pourcent
                FROM """).append(BAISSES).append(" JOIN annonce a ON a.id = b.id_annonce");
        if (filtre.ville() != null) conditions.add("a.ville = :ville");
        if (filtre.codePostal() != null) conditions.add("a.code_postal = :codePostal");
        if (filtre.typeBien() != null) conditions.add("a.type_bien = :typeBien");
        if (filtre.surfaceMin() != null) conditions.add("a.surface >= :surfaceMin");
        if (filtre.surfaceMax() != null) conditions.add("a.surface <= :surfaceMax");
        if (filtre.prixMax() != null) conditions.add("b.nouveau_prix <= :prixMax");
        if (filtre.depuis() != null) conditions.add("b.date_changement >= :depuis");
        if (!conditions.isEmpty()) requete.append(" WHERE ").append(String.join(" AND ", conditions));
        requete.append(" ORDER BY b.date_changement DESC, b.id_annonce");

        var sql = jdbc.sql(requete.toString()).param("aujourdhui", LocalDate.now(horloge));
        if (filtre.ville() != null) sql = sql.param("ville", filtre.ville());
        if (filtre.codePostal() != null) sql = sql.param("codePostal", filtre.codePostal());
        if (filtre.typeBien() != null) sql = sql.param("typeBien", filtre.typeBien());
        if (filtre.surfaceMin() != null) sql = sql.param("surfaceMin", filtre.surfaceMin());
        if (filtre.surfaceMax() != null) sql = sql.param("surfaceMax", filtre.surfaceMax());
        if (filtre.prixMax() != null) sql = sql.param("prixMax", filtre.prixMax());
        if (filtre.depuis() != null) sql = sql.param("depuis", filtre.depuis());
        return sql.query(BaissePrix.class).list();
    }

    /** Statistiques par code postal, secteurs sans baisse compris, les plus touchés en premier. */
    public List<StatistiqueSecteur> statistiquesParSecteur(LocalDate depuis) {
        return jdbc.sql("""
                SELECT a.ville, a.code_postal,
                       COUNT(DISTINCT a.id) AS nb_annonces,
                       COUNT(DISTINCT b.id_annonce) AS nb_annonces_en_baisse,
                       COUNT(b.id_annonce) AS nb_baisses,
                       CAST(ROUND(AVG(b.ecart_pourcent), 1) AS DOUBLE) AS baisse_moyenne_pourcent,
                       CAST(ROUND(MEDIAN(b.ecart_pourcent), 1) AS DOUBLE) AS baisse_mediane_pourcent
                FROM annonce a
                LEFT JOIN """ + BAISSES + """
                  ON b.id_annonce = a.id AND b.date_changement >= :depuis
                GROUP BY a.ville, a.code_postal
                ORDER BY nb_baisses DESC, a.code_postal
                """)
                .param("aujourdhui", LocalDate.now(horloge))
                .param("depuis", depuis == null ? LocalDate.EPOCH : depuis)
                .query(StatistiqueSecteur.class)
                .list();
    }
}
