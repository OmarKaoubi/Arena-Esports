from types import SimpleNamespace
from unittest.mock import Mock

from app.db import SessionLocal, TrainingPlan
from app.events import _handle


def plans():
    with SessionLocal() as s:
        s.add_all([TrainingPlan(player_id=p, player_name=p.upper(), game_id=g, content={}) for p, g in
                   (("p-1", 1), ("p-1", 2), ("p-2", 1), ("p-3", 1))])
        s.commit()


def state(field):
    with SessionLocal() as s:
        return [getattr(p, field) for p in s.query(TrainingPlan).order_by(TrainingPlan.id)]


def receive(key, body):
    channel = Mock()
    _handle(channel, SimpleNamespace(routing_key=key, delivery_tag=5), None, body)
    return channel


def test_a_finished_match_outdates_the_plans_of_both_players_for_that_game():
    plans()
    for _ in range(2):      # le message peut arriver deux fois
        channel = receive("match.finished", b'{"gameId": 1, "firstPlayerId": "p-1", "secondPlayerId": "p-2"}')
        channel.basic_ack.assert_called_once_with(5)
        assert state("outdated") == [True, False, True, False]


def test_the_name_of_a_deleted_account_disappears():
    plans()
    receive("player.deleted", b'{"playerId": "p-1", "occurredAt": "2026-12-29T02:15:27Z"}')
    assert state("player_name") == ["Joueur supprimé", "Joueur supprimé", "P-2", "P-3"]


def test_unreadable_messages_are_set_aside():
    for key, body in (("match.finished", b"pas du json"), ("match.finished", b"{}"), ("player.deleted", b"{}")):
        channel = receive(key, body)
        channel.basic_nack.assert_called_once_with(5, requeue=False)
        channel.basic_ack.assert_not_called()
