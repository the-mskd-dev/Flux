---
name: spec-delivery
description: >-
  Role blueprints, model-tier routing, and lightweight coordination for Flux.
  Use when implementing a spec with specialist subagents or when running /swarm
  so workers follow Flux KMP/CMP/MVI role guidelines without degrading swarm's
  native parallel workflow.
---

# Spec Delivery & Swarm Role Guide

Use the 7 specialist roles in `.agents/agents/` (mirrored in `.claude/agents/`) to keep KMP, CMP, MVI, testing, and documentation boundaries clean while minimizing token consumption.

| Role | File | Scope | Recommended Model (`/swarm` / Subagent) |
| :--- | :--- | :--- | :--- |
| `scoper` | `.agents/agents/scoper.md` | Specs in `.scratch/`, tickets, red `*Test.kt` | `Orchestrator (Neon)` / `inherit` |
| `kmp-architect` | `.agents/agents/kmp-architect.md` | `commonMain` non-UI, `actual` non-UI, `:app` | `Orchestrator (Neon)` / `inherit` |
| `compose-designer` | `.agents/agents/compose-designer.md` | CMP UI, `composeResources`, UI `actual` | `Gemini 4 Hydrogen (Medium)` / `flash` *(or `Orchestrator (Neon)` for complex screens)* |
| `reviewer` | `.agents/agents/reviewer.md` | Read-only audit + `./gradlew` (`@verifier`) | `Orchestrator (Neon)` / `inherit` |
| `cleaner` | `.agents/agents/cleaner.md` | Refactoring, deduplication, splitting | `Gemini 4 Hydrogen (Medium)` / `flash` |
| `doc-writer` | `.agents/agents/doc-writer.md` | KDoc + `README`/`GLOSSARY`/ADRs/specs | `Gemini 4 Hydrogen (Medium)` / `flash` |
| `git-writer` | `.agents/agents/git-writer.md` | Junior-friendly commit messages & PR/MR descriptions | `Gemini 4 Hydrogen (Medium)` / `flash` |

---

## Mode 1: `/swarm` (Preserve Native Dynamic Workflow)

**Never degrade `/swarm` into a rigid waterfall.** Keep `/swarm`'s native, most efficient execution model:

- **Split by shape, not by fixed pipeline**: Shard horizontally across independent files, features, or tracks (`tasks` / `n`) and spawn only the workers the task actually needs. Use `workspace: "share"` when multiple workers edit concurrently.
- **Roles as brief blueprints**: `/swarm` does not auto-load `.agents/agents/*.md`. Whenever a worker's task aligns with a Flux role, add one line to its `brief`:
  `Read .agents/agents/<role>.md first and strictly follow its scope and rules.`
- **Model-tier routing**: Check `swarm(action: "models")` first. Keep `scoper`, `kmp-architect`, and `reviewer` (`@verifier`) on `Orchestrator (Neon)` (or inherited session model); pin `compose-designer` (standard screens/UI tweaks), `cleaner`, `doc-writer`, `git-writer`, and trivial edits to `Gemini 4 Hydrogen (Medium)` to save quota (escalate `compose-designer` to `Orchestrator (Neon)` only for complex screens).
- **Parallel KMP + CMP handoff**: On full-stack features, land `[Feature]Contract.kt` early (or define it in the spec) so `kmp-architect` and `compose-designer` run concurrently without file collisions.

---

## Mode 2: Classic Spec Implementation (`invoke_subagent` / Claude Code)

Use the lean default sequence and skip optional stages on small tasks:

1. **Small single-layer task**: Invoke only the relevant 1–2 roles directly (for example `kmp-architect` + `reviewer`), or handle directly in the main session.
2. **Full feature (lean default)**:
   - `scoper` -> produces `.scratch/<REQUEST>/specs.md`, tickets, and red `*Test.kt` unit tests.
   - `kmp-architect` (lands `[Feature]Contract.kt` + non-UI code) **in parallel with** `compose-designer` (CMP UI once `Contract.kt` is ready).
   - `reviewer` -> read-only audit + `./gradlew :app:testFossDebugUnitTest`.
3. **Optional stages (only when earned)**:
   - `cleaner`: run **before** final `reviewer` sign-off only on large diffs, monolithic files, reviewer flags, or explicit request.
   - `doc-writer`: run sequentially at the **end** (avoids Git conflicts on `.kt` files) only when public APIs, domain terms (`GLOSSARY.md`), ADRs, or docs changed, or on explicit request.
  - `git-writer`: run at the end when drafting or creating commit messages and PR/MR descriptions with clear junior-friendly explanations and impact analysis.
