from agent.core import CampusAssistantAgent
from agent.tools import _query_medicines


class FakeResult:
    def __init__(self, rows):
        self._rows = rows

    def mappings(self):
        return self

    def all(self):
        return self._rows


class FakeDb:
    def __init__(self, rows):
        self.rows = rows
        self.last_params = None

    def execute(self, _query, params):
        self.last_params = params
        return FakeResult(self.rows)


def test_classify_intent_treats_buying_medicine_as_medicine_only():
    assert CampusAssistantAgent.classify_intent("购买药品") == "medicine_only"
    assert CampusAssistantAgent.classify_intent("我要买药") == "medicine_only"
    assert CampusAssistantAgent.classify_intent("买布洛芬") == "medicine_only"


def test_query_medicines_returns_cards_for_generic_purchase_request():
    db = FakeDb(
        [
            {
                "id": 1,
                "name": "布洛芬缓释胶囊",
                "category": "解热镇痛",
                "spec": "0.3g*24粒",
                "unit": "盒",
                "stock": 24,
                "price": 16.0,
            },
            {
                "id": 2,
                "name": "蒙脱石散",
                "category": "肠胃用药",
                "spec": "3g*10袋",
                "unit": "盒",
                "stock": 10,
                "price": 12.5,
            },
        ]
    )

    cards = _query_medicines(db, "购买药品")

    assert len(cards) == 2
    assert cards[0]["name"] == "布洛芬缓释胶囊"
    assert cards[0]["default_quantity"] == 1
    assert cards[0]["max_quantity"] == 24
    assert db.last_params["like_keyword"] == ""


def test_query_medicines_extracts_keyword_for_specific_medicine_name():
    db = FakeDb(
        [
            {
                "id": 1,
                "name": "布洛芬缓释胶囊",
                "category": "解热镇痛",
                "spec": "0.3g*24粒",
                "unit": "盒",
                "stock": 24,
                "price": 16.0,
            }
        ]
    )

    cards = _query_medicines(db, "我想买布洛芬")

    assert len(cards) == 1
    assert db.last_params["like_keyword"] == "%布洛芬%"
