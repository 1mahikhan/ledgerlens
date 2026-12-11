# LedgerLens

A REST API for tracking personal spending: accounts, transactions, monthly budgets, CSV import
from bank exports, spending reports and flags for unusual charges.

Built with Java 21, Spring Boot and Spring Security (JWT). Uses an in-memory H2 database locally and
PostgreSQL in production.

## Demo

**Live API docs:** https://ledgerlens-api-vb0w.onrender.com/swagger-ui.html

The live API is on Render's free plan, which sleeps after 15 minutes without traffic. The first
request after that takes about a minute while it wakes up.

### Try it in 2 minutes (Swagger UI, nothing to install)

1. Open the live `/swagger-ui.html` (or http://localhost:8080/swagger-ui.html locally).
2. **POST /api/auth/register** with any email and a password of 8+ characters. Copy the `token`.
3. Click **Authorize**, paste the token, click **Authorize** again.
4. **POST /api/accounts** with `{"name": "Chase card", "type": "CREDIT_CARD"}`. Note the `id`.
5. Download [demo/chase-demo.csv](demo/chase-demo.csv), a made-up statement in Chase's export
   format (some September and October shopping, then November), and upload it with
   **POST /api/accounts/{accountId}/import**. The classifier sorts the rows into categories.
6. **GET /api/reports/unusual** flags the $480 Best Buy charge as high for its category and the
   second Netflix charge as a possible duplicate.
7. **GET /api/reports/monthly** with `from=2026-09` and `to=2026-11` shows the spending per month.
   Uploading the same file again imports 0 rows, since nothing is counted twice.

8. **GET /api/reports/categories?month=2026-11** splits November by category. Fix a wrong guess
   with **PUT /api/transactions/{id}**.

The live classifier is trained on made-up rows (see "The data" below), so it knows common
merchants only. If it is asleep and doesn't wake within a minute, the import still works and the
rows get `OTHER`.

### Deploy your own

[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/1mahikhan/ledgerlens)

1. Click the button. Render reads `render.yaml`, which makes the API service and a free Render
   Postgres database, generates `JWT_SECRET` and fills in the database settings. There is
   nothing to paste.
2. Wait for the Docker build (a few minutes), then open `<your Render URL>/swagger-ui.html`.
   Tables are created on the first start.

A free Render database expires 30 days after it is made. To keep the demo running past that,
make a free database at [neon.tech](https://neon.tech) and set `DATABASE_URL`
(`jdbc:postgresql://<host>/<database>?sslmode=require`), `DATABASE_USERNAME` and
`DATABASE_PASSWORD` on the service. `DATABASE_URL` wins over the Render database when it is set.

## Run it

```
./mvnw spring-boot:run
```

The API runs on http://localhost:8080. The H2 console is at http://localhost:8080/h2-console
(JDBC URL `jdbc:h2:mem:ledgerlens`, user `sa`, no password).

In production set `JWT_SECRET` to a random string of at least 32 characters. Locally a dev default
is used.

## Run the tests

```
./mvnw test
```

`./mvnw verify` also writes a JaCoCo coverage report to `target/site/jacoco/index.html` and fails
the build if line coverage drops below 80%. Measured on 2026-12-05: **89.5% line coverage**
(459 of 513 lines) over 58 tests.

GitHub Actions (`.github/workflows/ci.yml`) runs `./mvnw verify` on Java 21 for every push and pull
request and uploads the coverage report as the `jacoco-report` artifact.

## Run it with Docker

`docker-compose.yml` starts the API with the `prod` profile and a PostgreSQL database:

```
JWT_SECRET=some-random-string-at-least-32-characters docker compose up --build
```

The API is on http://localhost:8080 as before. The database password defaults to `ledgerlens`,
set `DATABASE_PASSWORD` to change it. It also starts the classifier on port 8000. Its image trains the
model while it is built (see below). The API and classifier images run on Render; the compose file
itself hasn't been run yet (no Docker on the machine it was written on).

## API docs

Swagger UI is at http://localhost:8080/swagger-ui.html and the raw OpenAPI spec at
http://localhost:8080/v3/api-docs. To try the protected endpoints from the page, call
`/api/auth/login` (or `register`), copy the `token`, click **Authorize** and paste it in (without
the word `Bearer`).

## Logging in

Everything except `/api/auth/*` and the API docs needs a token. Register or log in to get one:

```
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email": "me@example.com", "password": "password123"}'
```

Then send it on every request:

```
curl localhost:8080/api/accounts -H "Authorization: Bearer <token>"
```

Each user only sees their own accounts, transactions and budgets. Asking for someone else's
account gives a 404, the same as an account that doesn't exist.

## Importing a bank CSV

Upload a CSV export as the `file` field:

```
curl -X POST localhost:8080/api/accounts/1/import -H "Authorization: Bearer <token>" \
  -F "file=@statement.csv"
```

Supported formats (picked from the header row):

| Bank | Header starts with |
|---|---|
| Chase credit card | `Transaction Date,Post Date,Description` |
| Bank of America checking | `Date,Description,Amount` (the summary block above it is skipped) |

Dates become `yyyy-MM-dd`, amounts lose `$` and commas (`(12.00)` means -12.00), and merchant names
are cleaned up, for example `CHECKCARD 1101 CHIPOTLE 1234 NEW YORK NY` becomes `Chipotle`.
Rows that are already saved on the account (same date, amount and description) are skipped, so
uploading the same file twice doesn't double count. Imported rows get a category from the
classifier when it is running, otherwise `OTHER` (see below).

## Categorizing with the classifier

`classifier/` is a small Python service that guesses a category from a transaction description:
TF-IDF features (word and character n-grams) and a logistic regression model from scikit-learn,
served with FastAPI.

### The data

Training data goes in `classifier/data/transactions.csv` (not included, you add it):

```
description,category
TRADER JOE'S #552 QPS,GROCERIES
UBER   *TRIP,TRANSPORT
```

`category` must be one of the names in `transaction/Category.java`: `GROCERIES`, `DINING`,
`TRANSPORT`, `RENT`, `UTILITIES`, `SHOPPING`, `ENTERTAINMENT`, `HEALTH`, `EDUCATION`, `INCOME`,
`TRANSFER`, `OTHER`. The goal is 3,000+ rows: a public dataset of labeled bank or card
transactions (Kaggle and similar sites have some, check the license before committing it) mapped
onto these categories, plus your own labeled rows from your own statements. Each category needs at
least 5 rows or training stops with an error.

`classifier/data/sample.csv` is a small hand-written **sample** (72 rows, 6 per category). It only
exists so the tests and the demo below can run. It is far too small to say anything about accuracy.

`classifier/make_demo_data.py` writes 1,200 **made-up** rows (100 per category) in the style of
real card exports, built from about 130 common merchant names with random store numbers, cities
and prefixes like `SQ *`. The Docker image trains on it when there is no `data/transactions.csv`,
so the live demo has a model that knows common merchants. The same merchants end up in both the
train and test split, so the accuracy printed after training on it is meaningless: it says
nothing about real statements.

### Train

```
cd classifier
python -m venv .venv
.venv\Scripts\activate          # macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
python train.py                         # uses data/transactions.csv
python train.py --data data/sample.csv  # the sample, just to try it
```

`train.py` holds out 20% of the rows as a test set (stratified by category, fixed seed so the split
is the same every run), trains on the rest, then prints the row counts, a per-category
precision/recall report and the held-out accuracy. It saves the model to `model/model.joblib` and
the same numbers to `model/metrics.json` (both git-ignored).

**Measured accuracy:** not measured yet. After training on the real `transactions.csv`, write the
held-out accuracy and row count from `model/metrics.json` here, with the date.

### Run

```
uvicorn app:app --port 8000
```

```
curl -X POST localhost:8000/predict -H "Content-Type: application/json" \
  -d '{"descriptions": ["NETFLIX.COM", "UBER   *TRIP"]}'
```

The answer has one `{"category": ..., "confidence": ...}` per description, in the same order, where
`confidence` is the model's probability (0 to 1) for the category it picked. `GET /health` returns
`{"status": "ok"}`. A request can have at most 1000 descriptions of at most 500 characters each,
anything else gives a 422. The model is loaded once when the server starts.

Tests: `pytest` in `classifier/` (trains on the sample into a temp folder, nothing else needed).

### How the import uses it

Set `CLASSIFIER_URL` (for example `http://localhost:8000`) before starting the API. On every CSV
import the new rows' descriptions are sent to `/predict` in one request (batches of 500 for big
files). A row takes the predicted category only if the confidence is at least
`ledgerlens.classifier.min-confidence` (0.6), otherwise it gets `OTHER`. If `CLASSIFIER_URL` is
empty, the service is down, answers with an error or takes longer than 2 seconds
(`ledgerlens.classifier.timeout-ms`), every row gets `OTHER` and the import still succeeds.

## Reports

Spending by category for one month, biggest first:

```
curl "localhost:8080/api/reports/categories?month=2026-11" -H "Authorization: Bearer <token>"
```

Spending per month over a range (both ends included, at most 24 months). Months with no spending
show up as 0:

```
curl "localhost:8080/api/reports/monthly?from=2026-06&to=2026-11" -H "Authorization: Bearer <token>"
```

Each of your budgets for a month next to what you actually spent:

```
curl "localhost:8080/api/reports/budgets?month=2026-11" -H "Authorization: Bearer <token>"
```

```
[{"budgetId": 1, "category": "DINING", "budget": 150.00, "spent": 55.50, "remaining": 94.50, "overBudget": false}]
```

Amounts are stored negative for money out and positive for money in. Reports only count money out,
shown as a positive number, and leave out `TRANSFER` rows since moving money between your own
accounts isn't spending. Only your own transactions and budgets are used. Months must look like
`2026-11`, anything else (or a backwards or too long range) gives a 400.

## Unusual charges

```
curl localhost:8080/api/reports/unusual -H "Authorization: Bearer <token>"
```

```
[{"transactionId": 7, "date": "2026-11-11", "merchant": "Netflix", "amount": 15.49, "category": "ENTERTAINMENT",
  "type": "POSSIBLE_DUPLICATE", "reason": "Same merchant and amount as a charge on 2026-11-10 (1 day earlier)"},
 {"transactionId": 6, "date": "2026-11-05", "merchant": "Steakhouse", "amount": 60.00, "category": "DINING",
  "type": "HIGH_FOR_CATEGORY", "reason": "$60.00 is 9.6 standard deviations above your average DINING charge of $24.00"}]
```

Two checks run over all of your charges (money out, not transfers), newest flags first:

- **High for its category.** Each charge is compared to the average and standard deviation of your
  *other* charges in the same category (so one huge charge can't raise the average and hide itself).
  It is flagged when its z-score, `(amount - average) / standard deviation`, is 3 or more. A
  category needs at least 5 other charges first, so a category with 2 charges never flags. The
  standard deviation is never taken as less than 10% of the average, so rent that is the same every
  month doesn't flag a small change.
- **Possible duplicate.** Same merchant (ignoring case) and same amount within 3 days of each other.
  The later charge is the one flagged.

Only your own transactions are looked at.

## Endpoints so far

| Method | Path | What it does |
|---|---|---|
| POST | `/api/auth/register` | create a user, returns a token |
| POST | `/api/auth/login` | log in, returns a token |
| GET | `/api/accounts` | list your accounts |
| POST | `/api/accounts` | create an account |
| GET/PUT/DELETE | `/api/accounts/{id}` | read, update or delete one account |
| GET | `/api/accounts/{id}/transactions` | list an account's transactions, newest first |
| POST | `/api/accounts/{id}/transactions` | add a transaction |
| POST | `/api/accounts/{id}/import` | import a Chase or Bank of America CSV |
| PUT/DELETE | `/api/transactions/{id}` | update or delete a transaction |
| GET | `/api/budgets?month=2026-11` | your budgets for a month |
| PUT | `/api/budgets` | set a category's budget for a month |
| DELETE | `/api/budgets/{id}` | delete a budget |
| GET | `/api/reports/categories?month=2026-11` | spending by category for a month |
| GET | `/api/reports/monthly?from=2026-06&to=2026-11` | spending per month |
| GET | `/api/reports/budgets?month=2026-11` | budget vs actual for a month |
| GET | `/api/reports/unusual` | charges that look unusual, with the reason |

## Next steps

- Integration tests against a real PostgreSQL with Testcontainers (the tests use H2 for now)
- Train the classifier on the full labeled dataset and record the accuracy above
