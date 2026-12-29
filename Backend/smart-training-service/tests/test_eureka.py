import httpx

from app import eureka


def test_registers_when_eureka_does_not_know_the_instance(monkeypatch):
    calls = []

    def answer(method, code):
        def send(url, **kwargs):
            calls.append((method, url, kwargs.get("json")))
            return httpx.Response(code, request=httpx.Request(method, url))
        return send

    monkeypatch.setattr(eureka, "EUREKA_URL", "http://eureka/eureka")
    monkeypatch.setattr(httpx, "put", answer("PUT", 404))
    monkeypatch.setattr(httpx, "post", answer("POST", 204))
    eureka.heartbeat()
    assert [c[0] for c in calls] == ["PUT", "POST"]
    assert calls[1][1] == "http://eureka/eureka/apps/SMART-TRAINING-SERVICE"
    assert calls[1][2]["instance"]["vipAddress"] == "smart-training-service"      # le nom utilisé par lb://

    calls.clear()
    monkeypatch.setattr(httpx, "put", answer("PUT", 200))
    eureka.heartbeat()
    assert [c[0] for c in calls] == ["PUT"]                                        # déjà inscrit : un simple battement


def test_disabled_without_an_address():
    assert eureka.start()() is None
