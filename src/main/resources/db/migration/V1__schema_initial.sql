-- Schéma initial. Compatible PostgreSQL (exécution) et H2 en mode PostgreSQL (tests).

CREATE TABLE technicien (
    id        UUID         NOT NULL,
    matricule VARCHAR(20)  NOT NULL,
    nom       VARCHAR(120) NOT NULL,
    actif     BOOLEAN      NOT NULL DEFAULT TRUE,
    cree_le   TIMESTAMP WITH TIME ZONE NOT NULL,
    version   BIGINT       NOT NULL,
    CONSTRAINT pk_technicien PRIMARY KEY (id),
    CONSTRAINT uq_technicien_matricule UNIQUE (matricule)
);

CREATE TABLE technicien_competence (
    technicien_id UUID        NOT NULL,
    competence    VARCHAR(60) NOT NULL,
    CONSTRAINT pk_technicien_competence PRIMARY KEY (technicien_id, competence),
    CONSTRAINT fk_technicien_competence_technicien
        FOREIGN KEY (technicien_id) REFERENCES technicien (id) ON DELETE CASCADE
);

CREATE INDEX ix_technicien_competence_competence ON technicien_competence (competence);

CREATE TABLE intervention (
    id                 UUID         NOT NULL,
    titre              VARCHAR(200) NOT NULL,
    description        VARCHAR(2000),
    adresse            VARCHAR(300) NOT NULL,
    debut              TIMESTAMP WITH TIME ZONE NOT NULL,
    fin                TIMESTAMP WITH TIME ZONE NOT NULL,
    competence_requise VARCHAR(60),
    technicien_id      UUID,
    statut             VARCHAR(20)  NOT NULL,
    cree_le            TIMESTAMP WITH TIME ZONE NOT NULL,
    modifie_le         TIMESTAMP WITH TIME ZONE NOT NULL,
    version            BIGINT       NOT NULL,
    CONSTRAINT pk_intervention PRIMARY KEY (id),
    CONSTRAINT fk_intervention_technicien FOREIGN KEY (technicien_id) REFERENCES technicien (id),
    CONSTRAINT ck_intervention_creneau CHECK (debut < fin),
    CONSTRAINT ck_intervention_statut
        CHECK (statut IN ('A_PLANIFIER', 'PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE')),
    CONSTRAINT ck_intervention_technicien_requis
        CHECK (technicien_id IS NOT NULL OR statut IN ('A_PLANIFIER', 'ANNULEE'))
);

-- Recherche des chevauchements : technicien puis bornes du créneau.
CREATE INDEX ix_intervention_technicien_creneau ON intervention (technicien_id, debut, fin);
CREATE INDEX ix_intervention_statut_debut ON intervention (statut, debut);
