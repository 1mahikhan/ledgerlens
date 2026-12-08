import json

import pytest

import train


def write_csv(path, rows):
    path.write_text("description,category\n" + "".join(f"{d},{c}\n" for d, c in rows), encoding="utf-8")


def test_training_on_sample_saves_model_and_metrics(trained):
    model_dir, metrics = trained

    assert (model_dir / "model.joblib").exists()
    saved = json.loads((model_dir / "metrics.json").read_text(encoding="utf-8"))
    assert saved["rows"] == 72
    assert saved["train_rows"] + saved["test_rows"] == 72
    assert len(saved["rows_per_category"]) == 12
    assert 0 <= saved["accuracy"] <= 1
    assert saved == metrics


def test_split_is_the_same_every_run(trained, tmp_path):
    _, first = trained
    second, _ = train.train(train.HERE / "data" / "sample.csv", tmp_path)

    assert second["accuracy"] == first["accuracy"]


def test_unknown_category_is_rejected(tmp_path):
    data = tmp_path / "bad.csv"
    write_csv(data, [("NETFLIX.COM", "STREAMING")])

    with pytest.raises(ValueError, match="unknown category"):
        train.train(data, tmp_path / "model")


def test_category_with_too_few_rows_is_rejected(tmp_path):
    data = tmp_path / "small.csv"
    rows = [(f"NETFLIX {i}", "ENTERTAINMENT") for i in range(10)]
    rows += [("CON ED BILL", "UTILITIES")]
    write_csv(data, rows)

    with pytest.raises(ValueError, match="UTILITIES"):
        train.train(data, tmp_path / "model")
    assert not (tmp_path / "model").exists()


def test_missing_header_is_rejected(tmp_path):
    data = tmp_path / "noheader.csv"
    data.write_text("NETFLIX.COM,ENTERTAINMENT\n", encoding="utf-8")

    with pytest.raises(ValueError, match="header"):
        train.train(data, tmp_path / "model")
