"""Écoute l'événement MatchFinished de la plateforme : les plans des deux joueurs deviennent « à actualiser ».

Contrat : échange topic « esport.exchange », clé « match.finished », corps JSON
{matchId, gameId, firstPlayerId, secondPlayerId, ...}. Traitement idempotent (livraison « au moins une fois »).
"""
import json
import logging
import threading
import time

import pika
from sqlalchemy import update

from .config import RABBIT_URL
from .db import SessionLocal, TrainingPlan

log = logging.getLogger("uvicorn.error")
EXCHANGE = "esport.exchange"
QUEUE = "smart-training.match-finished"
DLQ = QUEUE + ".dlq"


def on_match_finished(event: dict) -> int:
    players = [str(event["firstPlayerId"]), str(event["secondPlayerId"])]
    with SessionLocal() as s:
        result = s.execute(update(TrainingPlan)
                           .where(TrainingPlan.player_id.in_(players), TrainingPlan.game_id == int(event["gameId"]))
                           .values(outdated=True))
        s.commit()
        return result.rowcount


def _handle(channel, method, _properties, body):
    try:
        count = on_match_finished(json.loads(body))
    except (ValueError, KeyError, TypeError):
        log.exception("Message MatchFinished illisible : envoyé dans %s", DLQ)
        channel.basic_nack(method.delivery_tag, requeue=False)
        return
    channel.basic_ack(method.delivery_tag)
    log.info("MatchFinished reçu : %d plan(s) à actualiser", count)


def _consume_forever():
    while True:  # le broker ou la base peuvent être indisponibles : on se reconnecte
        try:
            connection = pika.BlockingConnection(pika.URLParameters(RABBIT_URL))
            channel = connection.channel()
            channel.exchange_declare(EXCHANGE, exchange_type="topic", durable=True)
            channel.queue_declare(DLQ, durable=True)
            channel.queue_declare(QUEUE, durable=True,
                                  arguments={"x-dead-letter-exchange": "", "x-dead-letter-routing-key": DLQ})
            channel.queue_bind(QUEUE, EXCHANGE, routing_key="match.finished")
            channel.basic_qos(prefetch_count=10)
            channel.basic_consume(QUEUE, _handle)
            log.info("Écoute de %s", QUEUE)
            channel.start_consuming()
        except Exception as e:
            log.warning("RabbitMQ indisponible (%s), nouvel essai dans 5 s", type(e).__name__)
            time.sleep(5)


def start_consumer():
    threading.Thread(target=_consume_forever, name="rabbitmq-consumer", daemon=True).start()
