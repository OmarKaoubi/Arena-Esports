-- Native broadcasting: OBS publishes to our own media server, so there is no external URL.
ALTER TABLE stream DROP CONSTRAINT stream_platform_check;
ALTER TABLE stream ADD CONSTRAINT stream_platform_check CHECK (platform IN ('TWITCH', 'YOUTUBE_LIVE', 'NATIVE'));
ALTER TABLE stream ALTER COLUMN stream_url DROP NOT NULL;
ALTER TABLE stream ALTER COLUMN external_ref DROP NOT NULL;
ALTER TABLE stream ADD CONSTRAINT stream_source_check
    CHECK ((platform = 'NATIVE') = (stream_url IS NULL) AND (platform = 'NATIVE') = (external_ref IS NULL));

ALTER TABLE stream ADD COLUMN recording_enabled boolean NOT NULL DEFAULT false;
-- What the media server reports: NULL for external streams
ALTER TABLE stream ADD COLUMN media_state varchar(12) CHECK (media_state IN ('WAITING', 'ONLINE', 'INTERRUPTED', 'OFFLINE'));
ALTER TABLE stream ADD COLUMN interrupted_at timestamptz;
-- PENDING until the recording has been turned into replays
ALTER TABLE stream ADD COLUMN recording_state varchar(10) CHECK (recording_state IN ('PENDING', 'READY', 'NONE'));
CREATE INDEX idx_stream_recording_pending ON stream (ended_at) WHERE recording_state = 'PENDING';

-- Kept out of the stream table so that no stream query ever loads it. Only a hash is stored.
CREATE TABLE stream_credential (
    stream_id  uuid PRIMARY KEY REFERENCES stream (id) ON DELETE CASCADE,
    owner_id   uuid        NOT NULL,
    key_hash   char(64)    NOT NULL,
    created_at timestamptz NOT NULL
);

-- A native replay is a file on disk; the database only knows its name.
ALTER TABLE replay DROP CONSTRAINT replay_platform_check;
ALTER TABLE replay ADD CONSTRAINT replay_platform_check CHECK (platform IN ('TWITCH', 'YOUTUBE_LIVE', 'NATIVE'));
ALTER TABLE replay ADD COLUMN recorded_at varchar(40);
CREATE UNIQUE INDEX uq_replay_recording ON replay (stream_id, recorded_at) WHERE recorded_at IS NOT NULL;
