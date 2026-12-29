"""Inscription de ce service Python dans Eureka, par son API REST (comme le client Java des autres microservices).

La gateway le trouve donc par son nom (lb://smart-training-service), sans adresse écrite en dur.
"""
import logging
import threading

import httpx

from .config import EUREKA_URL, INSTANCE_HOST, INSTANCE_PORT

log = logging.getLogger("uvicorn.error")
APP = "SMART-TRAINING-SERVICE"
INSTANCE_ID = f"{INSTANCE_HOST}:smart-training-service:{INSTANCE_PORT}"
HEARTBEAT = 5       # secondes ; le bail expire après 3 battements manqués


def instance() -> dict:
    base = f"http://{INSTANCE_HOST}:{INSTANCE_PORT}"
    return {"instance": {
        "instanceId": INSTANCE_ID, "app": APP, "hostName": INSTANCE_HOST, "ipAddr": INSTANCE_HOST,
        "vipAddress": "smart-training-service", "secureVipAddress": "smart-training-service", "status": "UP",
        "port": {"$": INSTANCE_PORT, "@enabled": "true"}, "securePort": {"$": 443, "@enabled": "false"},
        "homePageUrl": base + "/", "statusPageUrl": base + "/api/training/health", "healthCheckUrl": base + "/api/training/health",
        "dataCenterInfo": {"@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo", "name": "MyOwn"},
        "leaseInfo": {"renewalIntervalInSecs": HEARTBEAT, "durationInSecs": 3 * HEARTBEAT},
    }}


def register() -> None:
    httpx.post(f"{EUREKA_URL}/apps/{APP}", json=instance(), timeout=3).raise_for_status()
    log.info("Inscrit dans Eureka : %s", INSTANCE_ID)


def heartbeat() -> None:
    """404 : Eureka ne nous connaît pas (premier passage, ou il a redémarré) → on s'inscrit."""
    r = httpx.put(f"{EUREKA_URL}/apps/{APP}/{INSTANCE_ID}", timeout=3)
    if r.status_code == 404:
        register()
    else:
        r.raise_for_status()


def start():
    """Démarre les battements ; renvoie la fonction qui quitte le registre."""
    if not EUREKA_URL:
        return lambda: None
    stopped = threading.Event()

    def beat():
        while not stopped.is_set():
            try:
                heartbeat()
            except httpx.HTTPError as e:
                log.warning("Eureka indisponible (%s), nouvel essai dans %d s", type(e).__name__, HEARTBEAT)
            stopped.wait(HEARTBEAT)

    threading.Thread(target=beat, name="eureka-heartbeat", daemon=True).start()

    def stop():
        stopped.set()
        try:
            httpx.delete(f"{EUREKA_URL}/apps/{APP}/{INSTANCE_ID}", timeout=2)
        except httpx.HTTPError:
            pass

    return stop
