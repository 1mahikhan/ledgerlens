# LedgerLens

A REST API for tracking personal spending: accounts, transactions and monthly budgets.

Built with Java 21 and Spring Boot. Uses an in-memory H2 database locally and PostgreSQL in production.

## Run it

```
./mvnw spring-boot:run
```

The API runs on http://localhost:8080. The H2 console is at http://localhost:8080/h2-console
(JDBC URL `jdbc:h2:mem:ledgerlens`, user `sa`, no password).

## Run the tests

```
./mvnw test
```

## Endpoints so far

| Method | Path | What it does |
|---|---|---|
| GET | `/api/accounts` | list accounts |
| POST | `/api/accounts` | create an account |
| GET/PUT/DELETE | `/api/accounts/{id}` | read, update or delete one account |
| GET | `/api/accounts/{id}/transactions` | list an account's transactions, newest first |
| POST | `/api/accounts/{id}/transactions` | add a transaction |
| PUT/DELETE | `/api/transactions/{id}` | update or delete a transaction |
| GET | `/api/budgets?month=2026-11` | budgets for a month |
| PUT | `/api/budgets` | set a category's budget for a month |
| DELETE | `/api/budgets/{id}` | delete a budget |
