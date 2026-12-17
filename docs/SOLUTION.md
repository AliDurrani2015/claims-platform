# Solution write-up

## Approach

Most of the time went into the backend, as the brief asks. I built one complete path first: submit, pick up, ask for information, decide, settle. Workload, exposure and the Angular screens came after it.

## Architecture

```mermaid
flowchart LR
  UI["Angular app<br/>claimant area + staff area"] -->|REST + JWT| API[Controllers]
  API --> SVC[ClaimService]
  SVC -->|one transaction| DB[("claim<br/>claim_activity<br/>outbox_event")]
  RELAY[Outbox relay] --> DB
  RELAY -->|claims.events.v1| K{{"Kafka, or in-process by default"}}
  K --> N[Notification handler]
  N --> NDB[(notification)]
  UI -->|polls| API
```

| Package | Responsibility |
|---|---|
| `claim` | Lifecycle, rules, use cases, REST endpoints |
| `workload` | Read-only queries for workload, performance and exposure |
| `messaging` | Event contract, outbox, relay, Kafka adapter |
| `notification` | Consumes events, stores notifications |
| `security` | Login, token, roles |

## Claim lifecycle

```mermaid
stateDiagram-v2
  [*] --> SUBMITTED
  SUBMITTED --> UNDER_REVIEW: officer picks up
  UNDER_REVIEW --> INFORMATION_REQUESTED: officer asks
  INFORMATION_REQUESTED --> UNDER_REVIEW: claimant answers
  UNDER_REVIEW --> APPROVED
  UNDER_REVIEW --> REJECTED
  APPROVED --> SETTLED
```

Allowed moves are listed once, in `ClaimStatus`. `Claim` has no setters, so state changes only through business actions.

## Key decisions

| Decision | Why | What it costs |
|---|---|---|
| One service, split into packages | One team and one transaction boundary. Splitting now adds network failures and deployment work with no benefit. | Modules share a database. Notifications would be the first to split out, because it depends only on events. |
| REST for commands and queries | The user is waiting and needs an immediate yes or no. | Caller and service must both be up. |
| Kafka for what happens afterwards | Notifications, and later fraud checks, payments or reporting, should not slow down or break a claim action. | Those effects arrive slightly later. |
| Transactional outbox | Saving to the database and sending to Kafka are two systems. Without the outbox, a crash between them loses an event. | One more table, and about a second of delay. |
| At-least-once delivery, duplicates ignored | The relay can crash after sending but before marking the row. A unique `event_id` makes the repeat harmless. | Every consumer must do the same. |
| Claim id as the Kafka key | Keeps events for one claim in order. | A very busy claim cannot be spread out, which is not a concern here. |
| In-process delivery by default | The reviewer can run it with only Java and Node. The same outbox and handler are used in both modes. | The default demo does not use a broker. `KafkaRoundTripTest` covers that path. |
| Optimistic locking | Two officers can click "Pick up" together. One wins and the other gets a 409. | The loser must reload. |
| Separate claimant and staff responses | The reserve and officer names must not reach a claimant. Hiding them in the UI would not be enough. | Some repeated fields. |
| Officer approval limit | Large payments need a manager. | Limits are in code for now. |
| Maker-checker on payment | Whoever approved a claim cannot settle it. Another officer of the same market, or a manager, must. `Claim` enforces this, so the API refuses it too, not only the screen. | Every payment needs a second person, so a market needs at least two people who can act on it. |
| One Angular app, two lazy-loaded areas | Shared login, models and components. Claimants do not download staff screens. | Both areas are released together. |
| Polling for updates | Simple and reliable for a sprint. | Extra requests. Server-sent events would be next. |

## Liability exposure

For each open claim we count the best figure available: **approved amount, else reserve, else the claimant's estimate**. Rejected and settled claims count as zero. Totals are per currency and never added together, because adding SGD to VND gives a meaningless number.

## API contract

The backend owns the contract and publishes it as OpenAPI at `/v3/api-docs`. The TypeScript models were written by hand to match. Generating them in the build would be the next step. Errors use problem details (RFC 9457), so the UI can show the `detail` text.

## Assumptions

- The brief does not name the six markets. I used SG, MY, TH, ID, VN and PH.
- A "team" is the officers of one market. Managers see every market.
- Approval limits per market are invented.
- A claim's currency is the currency of its market.
- "Settled" records that payment was made. No payment system is connected.

## Left out on purpose

| Left out | What I would do |
|---|---|
| File uploads | Object storage with signed links and virus scanning |
| Policy check | Call the policy system and handle it being slow or down |
| Real identity provider | Azure AD or similar. The API already accepts standard JWTs. |
| Production database | Oracle or SQL Server. Flyway is in place; the scripts need checking on that database. |
| Reassigning claims | A manager action, needed when an officer is away |
| Running several copies | The relay could send duplicates or out of order. Lock rows (`SKIP LOCKED`) or use change data capture. |
| Outbox clean-up, metrics, tracing | Scheduled purge, and an alert on the oldest unsent event |
| Frontend tests | Start with the role guard and the decision form |
