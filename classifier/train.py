import argparse
import csv
import json
import sys
from collections import Counter
from pathlib import Path

import joblib
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, classification_report
from sklearn.model_selection import train_test_split
from sklearn.pipeline import make_pipeline, make_union

# same names as the Category enum in the Java API
CATEGORIES = [
    "GROCERIES", "DINING", "TRANSPORT", "RENT", "UTILITIES", "SHOPPING",
    "ENTERTAINMENT", "HEALTH", "EDUCATION", "INCOME", "TRANSFER", "OTHER",
]
MIN_ROWS_PER_CATEGORY = 5
TEST_SIZE = 0.2
SEED = 42

HERE = Path(__file__).parent


def load_rows(path):
    descriptions = []
    labels = []
    with open(path, newline="", encoding="utf-8-sig") as f:
        reader = csv.DictReader(f)
        if reader.fieldnames is None or "description" not in reader.fieldnames or "category" not in reader.fieldnames:
            raise ValueError(f"{path} needs a header row with description,category")
        for line, row in enumerate(reader, start=2):
            description = (row["description"] or "").strip()
            category = (row["category"] or "").strip().upper()
            if not description:
                raise ValueError(f"line {line}: description is empty")
            if category not in CATEGORIES:
                raise ValueError(f"line {line}: unknown category {category!r}")
            descriptions.append(description)
            labels.append(category)
    return descriptions, labels


def check_counts(labels):
    counts = Counter(labels)
    if len(counts) < 2:
        raise ValueError("need at least 2 categories to train")
    too_few = sorted(c for c, n in counts.items() if n < MIN_ROWS_PER_CATEGORY)
    if too_few:
        raise ValueError(f"these categories have fewer than {MIN_ROWS_PER_CATEGORY} rows: {', '.join(too_few)}")
    return counts


# word n-grams catch merchant names, character n-grams catch messy spellings like AMZN or STARBUCKS #1234
def build_model():
    features = make_union(
        TfidfVectorizer(analyzer="word", ngram_range=(1, 2), token_pattern=r"(?u)\b[a-zA-Z][a-zA-Z]+\b"),
        TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5)),
    )
    return make_pipeline(features, LogisticRegression(max_iter=1000, class_weight="balanced"))


def train(data_path, model_dir):
    descriptions, labels = load_rows(data_path)
    counts = check_counts(labels)

    x_train, x_test, y_train, y_test = train_test_split(
        descriptions, labels, test_size=TEST_SIZE, stratify=labels, random_state=SEED)

    model = build_model()
    model.fit(x_train, y_train)
    predicted = model.predict(x_test)

    metrics = {
        "data": str(data_path),
        "rows": len(descriptions),
        "train_rows": len(x_train),
        "test_rows": len(x_test),
        "rows_per_category": dict(sorted(counts.items())),
        "accuracy": round(accuracy_score(y_test, predicted), 4),
        "report": classification_report(y_test, predicted, output_dict=True, zero_division=0),
    }

    model_dir.mkdir(parents=True, exist_ok=True)
    joblib.dump(model, model_dir / "model.joblib")
    with open(model_dir / "metrics.json", "w", encoding="utf-8") as f:
        json.dump(metrics, f, indent=2)

    return metrics, classification_report(y_test, predicted, zero_division=0)


def main():
    parser = argparse.ArgumentParser(description="Train the transaction category classifier")
    parser.add_argument("--data", type=Path, default=HERE / "data" / "transactions.csv")
    parser.add_argument("--model-dir", type=Path, default=HERE / "model")
    args = parser.parse_args()

    if not args.data.exists():
        print(f"error: {args.data} not found, see the README for the format (or try --data data/sample.csv)")
        sys.exit(1)

    try:
        metrics, report = train(args.data, args.model_dir)
    except ValueError as e:
        print(f"error: {e}")
        sys.exit(1)

    print(f"data: {metrics['data']}")
    print(f"rows: {metrics['rows']} (train {metrics['train_rows']}, test {metrics['test_rows']})")
    for category, count in metrics["rows_per_category"].items():
        print(f"  {category}: {count}")
    print()
    print(report)
    print(f"held-out accuracy: {metrics['accuracy']:.1%}")
    print(f"saved {args.model_dir / 'model.joblib'} and {args.model_dir / 'metrics.json'}")


if __name__ == "__main__":
    main()
