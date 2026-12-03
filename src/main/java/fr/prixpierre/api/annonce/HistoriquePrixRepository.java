package fr.prixpierre.api.annonce;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class HistoriquePrixRepository {

    private final JdbcClient jdbc;
    private final Clock horloge;

    public HistoriquePrixRepository(JdbcClient jdbc, Clock horloge) {
        this.jdbc = jdbc;
        this.horloge = horloge;
    }

    /** Historique d'une annonce, du plus ancien au plus récent. Les changements datés dans le futur sont ignorés. */
    public List<HistoriquePrix> findByAnnonce(String idAnnonce) {
        return jdbc.sql("""
                SELECT date_changement, prix FROM historique_prix
                WHERE id_annonce = :id AND date_changement <= :aujourdhui
                ORDER BY date_changement, id
                """)
                .param("id", idAnnonce)
                .param("aujourdhui", LocalDate.now(horloge))
                .query(HistoriquePrix.class)
                .list();
    }
}
