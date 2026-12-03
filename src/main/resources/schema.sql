CREATE TABLE annonce (
    id               VARCHAR(20)   PRIMARY KEY,
    date_publication DATE          NOT NULL,
    ville            VARCHAR(80)   NOT NULL,
    code_postal      VARCHAR(5)    NOT NULL,
    type_bien        VARCHAR(20)   NOT NULL,
    surface          DOUBLE        NOT NULL,
    nb_pieces        INT           NOT NULL,
    etage            INT,
    prix             INT           NOT NULL,
    description      VARCHAR(2000) NOT NULL
);

-- Historique des prix affichés : une ligne par changement de prix.
-- Aucune route de l'API ne l'expose pour l'instant.
CREATE TABLE historique_prix (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_annonce      VARCHAR(20) NOT NULL REFERENCES annonce (id),
    date_changement DATE        NOT NULL,
    prix            INT         NOT NULL
);

-- Groupes multi-sites et réseaux : plusieurs agences d'un même propriétaire.
CREATE TABLE groupe (
    id  VARCHAR(20)  PRIMARY KEY,
    nom VARCHAR(120) NOT NULL
);

-- Agences abonnées à Alerte prix. Pas d'authentification pour le pilote : l'agence est désignée dans l'URL.
CREATE TABLE agence (
    id         VARCHAR(20)  PRIMARY KEY,
    nom        VARCHAR(120) NOT NULL,
    ville      VARCHAR(80)  NOT NULL,
    email      VARCHAR(200) NOT NULL,
    groupe_id  VARCHAR(20)  REFERENCES groupe (id),        -- NULL pour une agence indépendante
    mode_envoi VARCHAR(10)  NOT NULL DEFAULT 'immediat'    -- 'immediat' ou 'quotidien'
);

-- Critères d'alerte d'une agence : un secteur (code postal) et des filtres optionnels.
CREATE TABLE critere_alerte (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_agence   VARCHAR(20) NOT NULL REFERENCES agence (id),
    code_postal VARCHAR(5)  NOT NULL,
    type_bien   VARCHAR(20),
    surface_min DOUBLE,
    surface_max DOUBLE,
    prix_max    INT
);

-- Dans un groupe, chaque code postal est attribué à une seule agence : elle seule reçoit les alertes de ce
-- secteur, ce qui évite qu'une baisse parte en double vers deux agences du même groupe.
CREATE TABLE attribution_secteur (
    groupe_id   VARCHAR(20) NOT NULL REFERENCES groupe (id),
    code_postal VARCHAR(5)  NOT NULL,
    id_agence   VARCHAR(20) NOT NULL REFERENCES agence (id),
    PRIMARY KEY (groupe_id, code_postal)
);

-- Alertes générées : une par agence et par baisse de prix correspondant à l'un de ses critères.
CREATE TABLE alerte (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_agence       VARCHAR(20) NOT NULL REFERENCES agence (id),
    id_annonce      VARCHAR(20) NOT NULL REFERENCES annonce (id),
    date_changement DATE        NOT NULL,
    ancien_prix     INT         NOT NULL,
    nouveau_prix    INT         NOT NULL,
    date_creation   TIMESTAMP   NOT NULL,
    date_envoi      TIMESTAMP,                -- e-mail envoyé (immédiat ou récapitulatif)
    date_ouverture  TIMESTAMP,                -- alerte ouverte dans l'application
    CONSTRAINT alerte_unique UNIQUE (id_agence, id_annonce, date_changement)
);
