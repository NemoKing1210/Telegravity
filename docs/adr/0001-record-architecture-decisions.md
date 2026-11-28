# ADR-0001: Record architecture decisions

- Status: Accepted
- Date: 2026-11-28

## Context

Telegravity makes decisions that are expensive to reverse: the Telegram integration
surface, playback architecture, minimum Android version, native ABIs, license and
distribution model. Future contributors and agents need the reasoning, not only the result.

## Decision

Record every architecturally significant decision as a numbered ADR in `docs/adr/` using
Context / Decision / Consequences / Alternatives. `PLAN.md` remains the product and
engineering source of truth; ADRs explain and supersede individual decisions. A change that
alters product scope also updates `PLAN.md`, not only an ADR.

## Consequences

- Decisions are reviewable in pull requests and survive contributor turnover.
- Each ADR must state evidence (versions, commands, revisions), not assumptions.
- Superseded ADRs stay in place and point to their replacement.

## Alternatives considered

- A single growing `ARCHITECTURE.md`: rejected because decisions and rationale become
  entangled and hard to supersede.
- No written decisions: rejected because the project targets public distribution and must
  justify security, license and credential choices.
