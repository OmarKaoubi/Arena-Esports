INSERT INTO stream (id, streamer_id, streamer_name, title, description, game_code, game_name, platform,
                    stream_url, external_ref, status, created_at, started_at, ended_at, version)
VALUES ('11111111-1111-1111-1111-111111111111', '99999999-9999-9999-9999-999999999999', 'demo',
        'Demo ranked session', 'Sample data for local development', 'valorant', 'Valorant', 'TWITCH',
        'https://www.twitch.tv/twitch', 'twitch', 'ENDED',
        now() - interval '2 hours', now() - interval '2 hours', now() - interval '1 hour', 0)
ON CONFLICT (id) DO NOTHING;
