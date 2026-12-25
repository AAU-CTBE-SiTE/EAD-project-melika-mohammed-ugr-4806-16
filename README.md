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

## Planned services

- auth-user-service
- equb-service
- payment-service
- ai-service

## Status

In development.