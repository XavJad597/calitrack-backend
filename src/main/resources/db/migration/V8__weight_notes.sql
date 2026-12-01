-- V8: weight measurements + daily notes

-- Several weigh-ins per day are allowed; history is never overwritten.
CREATE TABLE weight_measurements (
    id          bigint       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    measured_on date         NOT NULL DEFAULT current_date,
    weight_kg   numeric(4,1) NOT NULL,                 -- 1 decimal
    note        text,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT weight_measurements_range CHECK (weight_kg BETWEEN 20 AND 500),
    CONSTRAINT weight_measurements_note_length CHECK (note IS NULL OR char_length(note) <= 500)
);
-- History list, latest weight, 30-day chart.
CREATE INDEX idx_weight_measurements_user_date ON weight_measurements (user_id, measured_on DESC, id DESC);

-- One note per user per day (the app upserts).
CREATE TABLE daily_notes (
    id         bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    note_date  date        NOT NULL,
    content    text        NOT NULL,
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT daily_notes_user_date_key UNIQUE (user_id, note_date),
    CONSTRAINT daily_notes_content_length CHECK (char_length(content) BETWEEN 1 AND 2000)
);

ALTER TABLE weight_measurements ENABLE ROW LEVEL SECURITY;
ALTER TABLE daily_notes         ENABLE ROW LEVEL SECURITY;
