# Bank Yanki Service

Reactive mobile-wallet microservice that is not restricted to existing bank customers.

## Features

- Registration with document, phone, IMEI and email.
- Phone-to-phone transfers.
- Optional debit-card and primary-account association.
- Kafka-backed wallet loads and withdrawals against the linked primary account.
- Asynchronous operation states (`PENDING`, `APPROVED`, `REJECTED`) with balance reservation and release.
- JWT authorization and Redis document-type catalog.
- Kafka events for wallet transfers and account funds movements; no REST calls to other microservices.
- RxJava 3, MongoDB reactive, OpenAPI, Checkstyle and JaCoCo.

## Run

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Fund operations require an associated debit card and primary account. `POST /api/v1/wallets/{id}/funds/load`
debits the account and credits the wallet only after the account-service approval event.
`POST /api/v1/wallets/{id}/funds/withdraw` reserves wallet funds, credits the account through Kafka,
and releases the reservation if the account rejects the request. Poll
`GET /api/v1/wallets/operations/{requestId}` for the final status.
