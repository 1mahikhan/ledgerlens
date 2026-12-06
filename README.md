# LedgerLens

A REST API for tracking personal spending: accounts, transactions, monthly budgets and CSV import
from bank exports.

Built with Java 21, Spring Boot and Spring Security (JWT). Uses an in-memory H2 database locally and
PostgreSQL in production.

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

## Logging in

Everything except `/api/auth/*` needs a token. Register or log in to get one:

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
uploading the same file twice doesn't double count. Imported rows get the category `OTHER` for now.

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
