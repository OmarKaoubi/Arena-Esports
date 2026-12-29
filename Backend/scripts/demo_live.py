#!/usr/bin/env python3
"""Ouvre un vrai direct sur Arena Live sans installer OBS : le compte « player » crée le direct, obtient sa clé et une
mire animée est envoyée en RTMP depuis le conteneur mediamtx, exactement comme le ferait OBS.

    python Backend/scripts/demo_live.py              (10 minutes, Ctrl+C pour arrêter avant)
    python Backend/scripts/demo_live.py 60           (durée en secondes)

La clé de diffusion n'est jamais affichée.
"""
import os
import pathlib
import subprocess
import sys

from demo_data import GW, http, token

COMPOSE = ["docker", "compose", "-f", str(pathlib.Path(__file__).resolve().parent.parent / "docker-compose.yml")]
VIDEO = ("ffmpeg -nostdin -loglevel error -re -f lavfi -i testsrc2=size=1280x720:rate=30 -f lavfi -i sine=frequency=330:sample_rate=48000 "
         "-t $DURATION -c:v libx264 -preset ultrafast -tune zerolatency -profile:v baseline -pix_fmt yuv420p -g 60 -b:v 2000k "
         "-af volume=0.05 -c:a aac -b:a 96k -f flv \"$TARGET\" 2>&1 | sed 's/pass=[^ :]*/pass=***/g'")


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    duration = sys.argv[1] if len(sys.argv) > 1 else "600"

    def api(method, path, body=None):
        status, b = http(method, GW + path, body, token("player"))
        if status >= 400:
            sys.exit(f"{method} {path} -> {status} {b}")
        return b

    stream = api("POST", "/api/streams", {"title": "Finale de la Carthage Cup : mon point de vue", "description": "Direct de démonstration NexusPlay.",
                                          "gameCode": "league-of-legends", "gameName": "League of Legends", "platform": "NATIVE", "recordingEnabled": True})
    info = api("POST", f"/api/streams/{stream['id']}/broadcast/key")
    page = f"http://localhost:4300/streams/{stream['id']}"
    print(f"Direct en cours pendant {duration} s : {page}", flush=True)
    env = {**os.environ, "TARGET": f"{info['serverUrl']}/{info['streamKey']}", "DURATION": duration}
    try:
        result = subprocess.run(COMPOSE + ["exec", "-T", "-e", "TARGET", "-e", "DURATION", "mediamtx", "sh", "-c", VIDEO], env=env)
        print("Diffusion terminée." if result.returncode == 0 else f"ffmpeg s'est arrêté (code {result.returncode}).")
    except KeyboardInterrupt:
        print("Diffusion interrompue.")
    http("POST", f"{GW}/api/streams/{stream['id']}/stop", None, token("player"))


if __name__ == "__main__":
    if len(sys.argv) > 1 and not sys.argv[1].isdigit():
        sys.exit(__doc__)
    main()
