from pathlib import Path

import pytest

import train

SAMPLE = Path(__file__).parent.parent / "data" / "sample.csv"


@pytest.fixture(scope="session")
def trained(tmp_path_factory):
    model_dir = tmp_path_factory.mktemp("model")
    metrics, _ = train.train(SAMPLE, model_dir)
    return model_dir, metrics
