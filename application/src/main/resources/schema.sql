-- Création de la table Fourniture
CREATE TABLE if not exists fourniture
(
    id          SERIAL PRIMARY KEY,
    nom         VARCHAR(255)   NOT NULL,
    prix_ht     NUMERIC(10, 2) NOT NULL,
    fournisseur VARCHAR(255)   NOT NULL,
    treated     BOOLEAN default false
);

-- Création de la table BlobRecord
CREATE TABLE IF NOT EXISTS blob_record
(
    id            SERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    bucket_name   VARCHAR(255) NOT NULL,
    generation    BIGINT,
    fourniture_id INTEGER      NOT NULL REFERENCES fourniture (id)
);