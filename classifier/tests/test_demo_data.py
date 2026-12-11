from collections import Counter

import make_demo_data
import train


def test_every_category_gets_the_same_number_of_rows():
    rows = make_demo_data.make_rows(rows_per_category=20)
    counts = Counter(category for _, category in rows)

    assert set(counts) == set(train.CATEGORIES)
    assert set(counts.values()) == {20}


def test_rows_are_the_same_every_run():
    assert make_demo_data.make_rows(rows_per_category=5) == make_demo_data.make_rows(rows_per_category=5)


def test_written_file_trains(tmp_path):
    rows = make_demo_data.make_rows(rows_per_category=10)
    data = tmp_path / "demo.csv"
    data.write_text("description,category\n" + "".join(f'"{d}",{c}\n' for d, c in rows), encoding="utf-8")

    metrics, _ = train.train(data, tmp_path / "model")
    assert metrics["rows"] == 120
