# Bank Yanki Service

Reactive mobile-wallet microservice that is not restricted to existing bank customers.

## Features

- Registration with document, phone, IMEI and email.
- Phone-to-phone transfers.
- Optional debit-card and primary-account association.
- JWT authorization and Redis document-type catalog.
- Kafka transfer events without REST calls to other microservices.
- RxJava 3, MongoDB reactive, OpenAPI, Checkstyle and JaCoCo.

## Run

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
