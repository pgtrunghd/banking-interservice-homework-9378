# Banking Inter-service Communication — Bài tập 4

This repository contains both service implementations in one Spring Boot project. Docker Compose runs two containers from the same image: `account-service` enables the account API and database support, while `transaction-service` enables the transfer API and calls `account-service` over Docker internal DNS. The transfer endpoint verifies that the source account exists before accepting the request.

## Architecture

- `core-db`: PostgreSQL database on the internal `banking-network` network.
- `account-service`: REST API on port 8080.
- `transaction-service`: a second container from the same project image, REST API on port 8081; calls `http://account-service:8080` using `RestTemplate`.
- `pg-data`: named volume reused from Bài 3.

The Compose network and data volume are external so this assignment can share the same network and persistent database as the previous homework. When setting up from a clean machine, create them first:

```bash
docker network create banking-network
docker volume create pg-data
docker compose up -d --build
docker compose ps
```

Both Compose services build from the root project and use the same Java 17 multi-stage Dockerfile. Conditional Spring configuration enables only the API needed in each container.

## Transfer request

Send a request to:

```http
POST http://localhost:8081/api/transfers
Content-Type: application/json
```

```json
{
  "sourceAccountId": 1,
  "destinationAccountNumber": "ACC-DEST-001",
  "amount": 250.00
}
```

A valid source account returns `200 OK` and a response with status `ACCEPTED`. The service queries `GET http://account-service:8080/api/accounts/{sourceAccountId}` from inside the Docker network. An unknown source returns `404 Not Found`; invalid input returns `400 Bad Request`; a network failure returns `502 Bad Gateway`.

This homework implements the inter-service source-account verification and transfer-request acceptance flow. It does not debit or credit account balances.

## Port override for local conflicts

By default the host API is `localhost:8081`, as required. If another local project already uses that port, override only the host side while keeping the container port 8081:

```bash
TRANSACTION_HOST_PORT=28081 docker compose up -d --build
```

Then use `http://localhost:28081/api/transfers` for local testing.

## Evidence

- `evidence/bai-4-interservice-logs.txt` contains the successful request logs from both services, including the DNS URL and account-service response.
- `evidence/bai-4-verification.txt` records the successful and not-found API checks.
- The inter-service call is implemented in `src/main/java/com/banking/TransactionController.java`.

Stop containers without deleting the persistent data:

```bash
docker compose down
```
