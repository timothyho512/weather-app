CREATE TABLE favourites (
    id          UUID          PRIMARY KEY,
    label       VARCHAR(200)  NOT NULL,
    latitude    NUMERIC(9,6)  NOT NULL,
    longitude   NUMERIC(9,6)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_favourites_coordinates UNIQUE (latitude, longitude)
);
