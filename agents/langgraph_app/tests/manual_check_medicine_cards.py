from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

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


def main():
    assert CampusAssistantAgent.classify_intent("购买药品") == "medicine_only"
    assert CampusAssistantAgent.classify_intent("我要买药") == "medicine_only"
    assert CampusAssistantAgent.classify_intent("买布洛芬") == "medicine_only"
    assert CampusAssistantAgent.classify_intent("买阿莫西林胶囊") == "medicine_only"

    generic_db = FakeDb(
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
    generic_cards = _query_medicines(generic_db, "购买药品")
    assert len(generic_cards) == 2
    assert generic_db.last_params["like_keyword"] == ""

    keyword_db = FakeDb(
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
    keyword_cards = _query_medicines(keyword_db, "我想买布洛芬")
    assert len(keyword_cards) == 1
    assert keyword_db.last_params["like_keyword"] == "%布洛芬%"

    print("manual_check_medicine_cards: ok")


if __name__ == "__main__":
    main()
