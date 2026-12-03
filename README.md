# prixpierre-api

API REST de **PrixPierre**, un SaaS **fictif** de données immobilières créé par Atheïa pour la formation « Claude AI pour la tech Flash ». Les données sont générées : elles ne décrivent aucun bien réel.

## Stack

Java 21, Spring Boot 4, Spring JDBC (`JdbcClient`), base H2 en mémoire initialisée au démarrage avec `schema.sql` et `data.sql`, tests MockMvc.

## Lancer

```
./mvnw test             # tests (mvnw.cmd sous Windows)
./mvnw spring-boot:run  # API sur http://localhost:8080
```

## Routes

| Méthode | Route | Description |
| :- | :- | :- |
| GET | `/annonces` | Liste des annonces, de la plus récente à la plus ancienne ; filtre optionnel `?ville=Lyon` |
| GET | `/annonces/{id}` | Détail d'une annonce ; 404 si elle n'existe pas |
| GET | `/annonces/{id}/historique` | Historique des prix affichés, du plus ancien au plus récent |
| GET | `/secteurs` | Villes et codes postaux couverts |
| GET | `/baisses` | Baisses de prix, filtres `ville`, `codePostal`, `typeBien`, `surfaceMin`, `surfaceMax`, `prixMax`, `depuis` |
| GET | `/baisses/secteurs` | Baisses par code postal (nombre, écart moyen et médian), filtre `depuis` |
| GET | `/agences`, `/agences/{id}` | Agences abonnées à Alerte prix |
| PUT | `/agences/{id}/preferences` | Mode d'envoi des alertes : `{"modeEnvoi": "immediat" \| "quotidien"}` |
| GET, POST | `/agences/{id}/criteres` | Critères d'alerte (code postal, type de bien, surface, budget) ; 409 si le critère existe déjà |
| DELETE | `/agences/{id}/criteres/{idCritere}` | Suppression d'un critère |
| GET | `/agences/{id}/alertes` | Alertes reçues ; `?nonLues=true` pour les non lues |
| POST | `/agences/{id}/alertes/{idAlerte}/ouverture` | Marque une alerte comme ouverte |
| POST | `/alertes/generer` | Génère les alertes et envoie les e-mails immédiats (sinon toutes les 5 minutes) |
| POST | `/alertes/recapitulatif` | Envoie le récapitulatif quotidien (sinon chaque jour à 7 h) |

## Données

- Table `annonce` : 40 annonces.
- Table `historique_prix` : prix affichés successifs de 16 annonces (la première ligne est le prix de publication). Une ligne au même prix que la précédente n'est pas une baisse, et les dates futures sont ignorées.
- Tables `agence`, `critere_alerte` et `alerte` : 4 agences fictives du pilote Alerte prix et leurs critères ; les alertes sont générées au démarrage.

## E-mails

Sans configuration, les e-mails d'alerte sont écrits dans les logs. Pour les recevoir dans un serveur SMTP local comme [Mailpit](https://mailpit.axllent.org/) :

```
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.mail.host=localhost --spring.mail.port=1025"
```

Le front Angular est dans le dépôt `prixpierre-web`, les données complètes et les outils d'analyse dans `prixpierre-data`.
