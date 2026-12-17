# AI working journal

**Tool:** Claude. **Date:** 17 December 2026.

AI generated the bulk of the code, as the brief expects. Section 1 is what I asked for. Section 2 lists the choices the AI proposed. Section 3 lists problems the AI found in its own work. Section 4 is my own review.

## 1. What I asked

| Time | Request |
|---|---|
| 09:35 | Gave the AI the brief and guidelines. Asked it to build the project in Java, guide me through setup from an empty laptop, and help me understand and explain all of it. |
| 10:38 | Asked Claude Code to compile and test the backend for the first time. All 14 tests passed with no fixes. |
| 11:57 | Asked Claude Code to add the maker-checker rule. 20 tests passed. |

## 2. What the AI proposed

| Topic | Proposal | Alternative it set aside | Reason given |
|---|---|---|---|
| Services | One service with clear packages | Microservices | One team, one transaction boundary, limited time |
| Kafka | Outbox, Kafka behind a profile, in-process by default | Kafka always required | Must start locally without Docker |
| Database | H2 with Flyway | SQL Server or Oracle | No installation needed |
| Status changes | One endpoint per business action | A generic "update status" endpoint | Each action has its own rules and permissions |
| Exposure | Approved, else reserve, else estimate, per currency | One regional total | Adding different currencies is meaningless |
| Spring Boot | 3.5 | 4.x | Widely used and lower risk for a sprint |

## 3. Problems the AI found while building

| Problem | Fix |
|---|---|
| "Pick up" and "claimant answered" both lead to *Under review*. Checking only the status move would let another officer take over a claim with an open question. | Pick-up now requires *Submitted*. Covered by a test. |
| The login failure message would not have appeared in the response. | Added a handler for it. |
| After switching users, the previous user's notifications stayed visible for up to three seconds. Seen while reviewing the browser run. | Cleared when the session changes, and late responses are dropped. |

## 4. My review

_To be completed by Ali: what I accepted, challenged or overrode, and why._

| Time | What I looked at | Accepted, challenged or overrode | Why |
|---|---|---|---|
| 11:57 | Separation of duties. The AI listed it as left out and offered me three possible changes. | Chose this one: the person who approved a claim cannot also settle it. | This is the company's money, so one person's approval is not enough. A second person must check it before it is paid. |
