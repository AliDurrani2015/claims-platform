# Claims Platform

Claimants report and track motor and property claims. Claims staff pick them up, assess them, decide, and see workload and exposure.

- **Backend:** Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, H2 (in memory)
- **Frontend:** Angular 21
- **Messaging:** transactional outbox, with Kafka behind a profile

Read [docs/SOLUTION.md](docs/SOLUTION.md) for decisions and trade-offs, and [docs/AI_JOURNAL.md](docs/AI_JOURNAL.md) for how AI was used.

## Run it

You need JDK 21 and Node 22.22+ or 24.15+. No database, broker or Maven install is needed.

**Windows (PowerShell), two windows:**

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
```powershell
cd frontend
npm.cmd ci
npm.cmd start
```

**Mac or Linux:** use `./mvnw spring-boot:run`, then `npm ci` and `npm start`.

- App: http://localhost:4200
- API explorer: http://localhost:8080/swagger-ui.html

Data is in memory, so restarting the backend resets it to the sample claims.

## Demo users (password `demo123`)

| User | Role | Sees |
|---|---|---|
| alice, bob | Claimant | Their own claims |
| officer.sg, officer2.sg | Claims officer | Singapore |
| officer.my | Claims officer | Malaysia |
| manager | Manager | All markets |

## Tests

`.\mvnw.cmd verify` in `backend`. One test starts a real Kafka broker inside the test, so Docker is not needed.

## Run with Kafka (optional, needs Docker)

```powershell
docker compose up -d
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=kafka"
```
