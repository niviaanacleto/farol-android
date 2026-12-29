CREATE TABLE IF NOT EXISTS envelopes (box TEXT PRIMARY KEY, payload TEXT NOT NULL, expires INTEGER NOT NULL);
CREATE INDEX IF NOT EXISTS by_expiry ON envelopes(expires);
