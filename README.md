# Equb Manager

A system for running a rotating savings group (equb). Every member pays the
same amount each round, and one member receives the full pot. The equb ends
when every member has received it once.

## Roles

- **ADMIN:** creates and starts an equb, confirms payments and pays out a round
- **USER:** joins an equb, submits payments and sees their own payments and turn

## Main rules

1. Members can join only while the equb is open and has space.
2. Each member makes one payment per round.
3. A round is paid out only when every payment is confirmed.
4. Each member receives the pot once.

## How it works

- An equb moves from DRAFT to OPEN, ACTIVE and COMPLETED.
- A payment moves from SUBMITTED to CONFIRMED or REJECTED.
- Before a payout, equb-service asks payment-service whether every member's
  payment is confirmed.

## Services

Running now:

| Service | What it does | Database |
|---|---|---|
| config-server | Gives the other services their settings from the config repository | none |
| eureka-server | Keeps the list of running services, so they can find each other | none |
| api-gateway | The only way in from outside, on port 8080 | none |
| auth-user-service | Registers users, logs them in and signs their tokens | auth_db |
| equb-service | Manages equbs, members, rounds and payouts | equb_db |
| payment-service | Records payments, which an ADMIN confirms or rejects | payment_db |
| frontend | The website for members and ADMINs, on port 3000 | none |

Planned:

- ai-service

## Design choices

- **Any ADMIN can manage any equb.** In this version an ADMIN can open, start
  or cancel every equb, not only their own. This keeps the rules simple.
- **`created_by` records who made it.** It holds the user id of the ADMIN who
  created the equb. It is only information and does not limit who can manage it.
- **The payout order is shuffled only once,** when the ADMIN starts the equb,
  and then saved. Every member then knows their turn from the start. A second
  shuffle could move a member who was already paid, or let someone repeat it
  until they like the result.

## Status

In development.