---
description: Drive the roadmap one item at a time (plan, test-first implementation, verification, commit) and stop after each item.
argument-hint: "[start|continue|status]"
---

# /dev-loop

Sequences existing skills and implements nothing itself. Requires the [superpowers](https://github.com/obra/superpowers) skills and `planning-with-files`. State lives in files, so the work survives context resets.

Argument `$ARGUMENTS`:
- `start` begins the next roadmap phase.
- `status` reports where the work stands and stops.
- Empty or `continue` resumes the active phase.

## Sources of truth

| Level | File | Owner |
|---|---|---|
| Phase | `docs/ROADMAP.md` (status table) | the user |
| Sub-items of the active phase | `.planning/<phase>/task_plan.md` | `planning-with-files` |
| Plan for one sub-item | `docs/superpowers/plans/<date>-<item>.md` | `writing-plans` |

## Start a phase (`start`)
1. Take the first pending phase in `docs/ROADMAP.md`.
2. Audit before trusting the table: look in `git log` and the code for work already done. If you find any, report the mismatch and stop.
3. Confirm the phase with the user.
4. Run `brainstorming`, scoped to this phase. Settle its open decisions and split it into 3–7 ordered sub-items. Spike unfamiliar libraries in a throwaway copy first.
5. Create `.planning/<phase>/task_plan.md` with one section per sub-item, each `Status: pending`.

## Work on the next sub-item (default)
1. Take the first sub-item that is `pending` or `in_progress` and mark it `in_progress`. If none is left, close the phase.
2. Write its plan with `writing-plans`: exact files, code and commands, tests first. Wait for the user's approval.
3. Execute it with `executing-plans`, applying `test-driven-development` (see every test fail first) and `verification-before-completion`.
4. Run `./mvnw verify`, which covers every gate. Prove that each new test or rule can fail by injecting the bug it guards against, then revert.
5. Self-review the diff against the definition of done in `CLAUDE.md`.
6. Show the commit message and wait for approval. Commit with Conventional Commits, without an AI co-author trailer.
7. Mark the sub-item `complete`, log it in `progress.md`, report, and stop.

## Close a phase
1. Mark the phase done in `docs/ROADMAP.md`, in a separate `docs:` commit that the user approves.
2. Summarise the phase.
3. Offer to archive `.planning/<phase>/` to `.planning/_done/`.
4. Stop.

## Rules
- Never start the next item on your own. The user runs `/dev-loop` again.
- Ask instead of guessing when the roadmap or a skill lacks information.
- Commits go straight to `main` of the personal fork. Pushing needs the user's explicit approval. Never push to `upstream`.
