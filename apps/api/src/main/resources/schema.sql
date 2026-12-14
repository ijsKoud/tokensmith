CREATE TABLE IF NOT EXISTS history (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username   VARCHAR(255)  NOT NULL,
    app        VARCHAR(255)  NOT NULL,
    type       VARCHAR(10)   NOT NULL,
    scopes     VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX IF NOT EXISTS history_app_created_at ON history (app, created_at);
