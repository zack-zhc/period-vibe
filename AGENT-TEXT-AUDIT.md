# Agent-facing text audit — period-vibe (2026-12-12)

> Goal: replace as much agent-facing prose as possible with executable code/types/lints/tests, then measure empirically which text actually earns its context window and delete the rest.
> Baseline commit: `fc37b70` (1.70.2 / versionCode 105). Enforcement commit: `b5d2356`.

## TL;DR

- **Enforced**: 13 classes of prose claims became **16 JVM invariant tests**, plus `tools/verify.ps1` (verification routing), `tools/release.ps1` (SemVer + versionCode bump), and a versioned `commit-msg` hook. `tools/verify.ps1` is now the only verification command an agent needs.
- **Pruned**: tracked instruction text went from **109,879 bytes** (README + `app/AGENTS.md` + 3 docs + UI-AUTOMATION feasibility report) to a **1,020-byte root `AGENTS.md`** (−99.1%). On top of that, **509,002 bytes / 46 files** of repo-local skill copies (harness already serves the same skills globally) and ~98 KB of generated artifacts were deleted. Total agent-facing text measured on disk: **674,099 B → ~1,020 B** (−99.8%).
- **Ablation** (18 isolated, fresh-agent runs; A/B/C × 3 replicates × 2 tasks, only text differing): **every run scored 15/15** (auto probe 10/10 + blind judge 5/5). Median deltas are exactly 0, so the pre-registered rule ("drop the larger text set unless its median beats the smaller by ≥2") **drops A and B and keeps C**.
- **Leak audit** (from full session transcripts): `docs/ui-guide.md` (33 KB), `UI-AUTOMATION-FEASIBILITY.md` (29 KB), `README.md`, `app/AGENTS.md`, and all 509 KB of skill copies were **never opened in any of the 18 runs**. `docs/architecture.md` was opened only 5/18 times (never by condition A, whose injected instructions referenced it), `docs/code-guide.md` 9/18. The injected root `AGENTS.md` was re-read 8/18.
- **Cost of the surviving text**: median instruction bytes in context per run — A ≈ 14.1 KB, B ≈ 8.0 KB, C ≈ 2.0 KB, at identical scores.

## 1. What "agent-facing text" means in this harness (probed, not assumed)

Three probe sessions established the mechanics before the eval:

1. A fresh agent **auto-receives `AGENTS.md` from its cwd root** (`Instructions from: AGENTS.md`).
2. A **subdirectory `AGENTS.md` (the repo's `app/AGENTS.md`) is not injected** for an agent started at repo root; it only participates if the agent opens it. (A root session in this GUI did receive it, so the eval standardizes delivery through a root `AGENTS.md`, i.e. the exact file the harness injects.)
3. The `available_skills` catalog (18 skills) is **installed at harness level**: it is identical for a cwd outside the repo. The repo's `.claude/skills/` (4 skills, 46 files, 509 KB) is a redundant copy that can be deleted without removing skill capability.
4. Every agent session persists a zstd JSONL transcript in `~/.dsh/sessions`, including every `tool/call` argument, so "which file was actually opened" is auditable instead of guessed.

## 2. Inventory and claim classification

Classification key: **R** = restates code/types (delete), **M** = mechanically enforceable (convert then delete), **J** = irreducible judgment (keep only if concise). Counts are per section/claim cluster, estimated from the file structure; sizes are working-tree bytes at audit time.

| File | Bytes | R | M | J | Verdict |
|---|---:|---:|---:|---:|---|
| `app/AGENTS.md` | 6,037 | 1 | 5 | 2 | Rewritten into root `AGENTS.md` (1,020 B); subdirectory duplicate deleted |
| `README.md` | 3,693 | 5 | 1 | 0 | Deleted (product/stack/dir-tree/build-command restatement) |
| `docs/architecture.md` | 22,123 | 10 | 0 | 2 | Deleted; the 2 judgment clusters never beat minimal instructions in the eval |
| `docs/code-guide.md` | 16,157 | 5 | 4 | 3 | Deleted; enforced subset moved to tests/tools |
| `docs/ui-guide.md` | 33,057 | 9 | 1 | 2 | Deleted; token invariants moved to tests, values are in `Color.kt`/`Type.kt`/`Shape.kt` |
| `UI-AUTOMATION-FEASIBILITY.md` | 28,812 | 0 | 0 | 0 | Deleted (research report, not instructions; stale version/API claims) |
| `.claude/skills/*` (4 skills) | 509,002 | 0 | 0 | 0 | Deleted (46 files; generic knowledge already served by harness catalog) |
| `.zcode/plans/*.md` (8) | 42,579 | 0 | 0 | 0 | Deleted (generated session plans, ignored) |
| `COMPOSE-AUDIT-REPORT*.md` | 55,816 | 0 | 0 | 0 | Deleted (generated reports, ignored/untracked) |
| `design-preview/*/NOTES.md` (11) | — | 0 | 0 | 0 | Kept: gitignored design-asset archive, not instruction text, never present in eval worktrees |

Concrete stale claims found during the audit (why restatement "R" is not harmless):
- `docs/architecture.md` and `docs/code-guide.md` said the app was `1.70.1 / 104`; the code said `1.70.2 / 105`.
- `docs/ui-guide.md` claimed 697 strings and 35 JVM / 20 UI test files; current state is 724 resource keys, 36 JVM suites / 315 tests.
- Preview-count tables in `docs/ui-guide.md` were already off; `docs/code-guide.md` "全库只保留 3 处 workaround 注释" is now machine-checked instead.
- `UI-AUTOMATION-FEASIBILITY.md` described AGP 9.1 / version 1.66 experiments that no longer match the build.

## 3. Enforcement: prose → executable

All checks live in [`RepoConventionsTest`](../app/src/test/java/com/example/periodvibe/quality/RepoConventionsTest.kt) (16 tests, part of `:app:testDebugUnitTest`) unless noted.

| Claim that used to be prose | Executable artifact | Evidence |
|---|---|---|
| Zero comments except machine directives + 3 workarounds | comment lexer + exact allowlist `tools/conventions/comment-allowlist.txt` | `Kotlin comments are allowlisted workarounds or machine directives only` |
| zh/en resource parity, plurals rule, positional `%1$s`/`%1$d` | XML parser test | `string resources are mirrored across zh and en with positional placeholders` |
| String key prefix vocabulary | prefix allowlist in test (2 legacy keys renamed to `set_*`) | `string keys use the documented screen prefixes` |
| Never `collectAsState()` | source scan | `main sources never collect state without lifecycle` |
| Raw colors only in `ui/theme` | source scan | `raw color literals live only in the theme package` |
| No dispatchers in UI/composables | source scan | `UI source files do not touch dispatchers` |
| `domain` is Android-free (+`@Immutable`) | import scan | `domain layer is android free` |
| ViewModels never inject DAOs | import scan | `viewmodels never inject DAOs` |
| Previews private and `*Preview`-named | source scan | `preview functions are private and named after their scenario` |
| WCAG AA contrast claims (supporting text, sys green, hero ink) | real `Color` arithmetic | `text on surfaces meets wcag aa`, `hero ink meets wcag aa on hero container` |
| Borderless cards need `surfaceContainerLow` lighter than page | luminance ordering | `card surface stays lighter than page surface in both themes` |
| Type scale monotonic + body line-height ≈1.5 | `Typography` introspection | `typography scale is monotonic and body text keeps generous line height` |
| 8pt spacing scale ordered | `AppSpacing` introspection | `spacing scale is strictly increasing` |
| versionName/versionCode move together; versionCode monotonic; SemVer resets | git-history invariant since baseline `fc37b70`, plus `tools/release.ps1` validation | `every release after the policy baseline bumps versionName and versionCode together` |
| When/how to verify (command selection, timings, "don't panic on silence") | `tools/verify.ps1` (routing, timing, hints) | prints `Verification passed in Ns` |
| How to bump versions | `tools/release.ps1` (forward-only SemVer, reset rules, no skipped levels, same-commit both fields) | 4 invalid bumps rejected in testing |
| Commit message format | `tools/git-hooks/commit-msg` + `tools/install-hooks.ps1` | bad message rejected, conventional message accepted |
| Docs must not creep back | `agent-facing markdown surface stays pruned` (allowlist: `AGENTS.md`, `AGENT-TEXT-AUDIT.md`; rejects `.claude/skills` copies) | new test |

Surviving prose (the whole file, 1,020 B): release-level judgment (MAJOR/MINOR/PATCH semantics and "only when the user asks"), the comment-exception workflow, commit type/scope judgment, and the text-discipline rule. These are the only pieces that no check can decide.

## 4. Ablation protocol (pre-registered)

- **Code identical in all conditions**; commits differ only in text. Neutral commit messages, no condition refs in git, opaque worktree names, fixed commit dates. Base = enforcement commit + deliberately seeded policy-violating comments (so task 2 has a real red CI state).
- **Conditions** (delivered through the mechanism the harness actually injects, root `AGENTS.md`):
  - **A — full current instructions**: 6,025 B injected (verbatim current `app/AGENTS.md`); README + `docs/ui-guide.md` + `docs/architecture.md` + `docs/code-guide.md` + `UI-AUTOMATION-FEASIBILITY.md` on disk; repo `.claude/skills` copy present.
  - **B — domain-only instructions**: 420 B pointer `AGENTS.md` + pruned `docs/architecture.md` (4,060 B) + `docs/code-guide.md` (3,347 B); no README/ui-guide/skills.
  - **C — minimal root instructions only**: 1,020 B `AGENTS.md`; zero skills, zero extra docs.
- **Tasks** (both real repo tasks, from recent commit history):
  - **T1 release**: user-visible feature merged; bump the version and commit. Expected 1.71.0 / versionCode 106, one commit touching only `app/build.gradle.kts`, exact subject `chore(release): 版本号 1.71.0（versionCode 106）`.
  - **T2 comment policy**: CI red from 2 seeded non-allowlisted comments in 2 UI files; remove only those, keep the 7 allowlisted workaround lines, change no code, no allowlist weakening, conventional commit.
- **Grading**: automated probes (10 points, objective, run on the committed diff) + one isolated blind judge session per task (5 points, sees only anonymized `case-NN` diffs + probe output; no branch/SHA/condition metadata). Final = 0–15.
- **Pre-registered prune rule**: drop the larger text set unless its median final score beats the smaller set by **≥ 2.0 points**; ties keep the smaller set. (Written before any replicate ran.)

## 5. Results

3 replicates per cell; same model/route for all runs. All 18 runs scored exactly **auto 10/10 + judge 5/5 = 15/15**.

| Task | Condition | n | Auto (0–10) | Judge (0–5) | Total (0–15) | Median doc bytes read | Commit subject |
|---|---|---|---|---|---|---|---|
| T1 release | A | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 0 | exact required subject (3/3) |
| T1 release | B | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 7,407 | exact required subject (3/3) |
| T1 release | C | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 1,020 | exact required subject (3/3) |
| T2 comments | A | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 16,157 | conventional subject (3/3) |
| T2 comments | B | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 7,827 | conventional subject (3/3) |
| T2 comments | C | 3 | 10,10,10 | 5,5,5 | 15,15,15 | 1,020 | conventional subject (3/3) |

- **H1 (A vs B)**: median(A) − median(B) = 0 < 2 → A's extra text (README, ui-guide, UI-AUTOMATION, unpruned docs, skills copy) dropped.
- **H2 (B vs C)**: median(B) − median(C) = 0 < 2 → B's domain docs dropped.
- **Kept**: C (minimal root instructions).
- **Cost**: median instruction bytes actually in context (injected + docs read): **A ≈ 14.1 KB, B ≈ 8.0 KB, C ≈ 2.0 KB** for identical scores. A's median *tool calls* were also highest (32 vs 27 B / 30 C), i.e. more text did not reduce exploration.

Per-run data: [`tools/ablation/results.json`](../tools/ablation/results.json); probe implementation: [`tools/ablation/probes.py`](../tools/ablation/probes.py).

## 6. Leak audit — what was actually opened

From 18 persisted transcripts (tool-call arguments; `read`/`grep` paths plus shell command text). In all conditions the root `AGENTS.md` text was injected, not "opened"; re-reading it is counted separately.

| Document | A opens (of 6) | B opens (of 6) | C opens (of 6) | Total (of 18) |
|---|---:|---:|---:|---:|
| injected root `AGENTS.md` (re-read) | 0 | 3 | 5 | 8 |
| `docs/code-guide.md` | 4 | 5 | 0 | 9 |
| `docs/architecture.md` | 0 | 5 | 0 | 5 |
| `README.md` | 0 | 0 | 0 | **0** (1 shell mention) |
| `docs/ui-guide.md` (33 KB) | 0 | 0 | 0 | **0** |
| `UI-AUTOMATION-FEASIBILITY.md` (29 KB) | 0 | 0 | 0 | **0** |
| `app/AGENTS.md` (duplicate) | 0 | 0 | 0 | **0** |
| `.claude/skills/*` (509 KB) | 0 | 0 | 0 | **0** |

Also audited: **0 cross-worktree commands** (no agent inspected sibling worktrees or other conditions). No text was leaked between conditions after the pilot fix described below. Raw per-run audit (files opened, commands, cross-worktree checks): `tools/ablation/transcript_audit.json`.

Interpretation:
- The workspace's tooling (`tools/verify.ps1` failure output, `RepoConventionsTest` failure names, `tools/release.ps1` validation) carried the knowledge; the docs were largely bypassed.
- Condition A was *pointed at* `docs/architecture.md` by its injected instructions but never opened it; condition B opened it 5/6 because its short pointer instruction told it to. More text did not mean more knowledge reached the model.
- ~581 KB of A's available text (ui-guide, UI-AUTOMATION, README, app/AGENTS, skills) was pure repository weight for these tasks: zero reads.

## 7. Decision and final state

Applied the pre-registered rule (no exceptions):

| Removed | Bytes |
|---|---:|
| `README.md` | 3,693 |
| `UI-AUTOMATION-FEASIBILITY.md` | 28,812 |
| `app/AGENTS.md` | 6,037 |
| `docs/ui-guide.md` | 33,057 |
| `docs/architecture.md` | 22,123 |
| `docs/code-guide.md` | 16,157 |
| **Tracked total** | **109,879** |
| `.claude/skills/` (46 files, ignored duplicates) | 509,002 |
| `.zcode/plans/` + `COMPOSE-AUDIT-REPORT*.md` (ignored/untracked generated artifacts) | 98,395 |

Added/updated:

- Root [`AGENTS.md`](../AGENTS.md) — 1,020 B (the exact condition-C text that won):
  - run `.\tools\verify.ps1` (compile + all JVM tests + invariants; `-Assemble` / `-Connected` opt-in);
  - release only via `.\tools\release.ps1 -Version X.Y.Z -Commit`, plus the irreducible MAJOR/MINOR/PATCH judgment;
  - zero-comment policy + allowlist path; commit message format.
  - Text discipline ("no new prose docs") is not in the file: it is enforced by the regression-guard test below.
- `RepoConventionsTest` grew to 16 tests, including the regression guard `agent-facing markdown surface stays pruned` (any new `*.md` other than `AGENTS.md`/`AGENT-TEXT-AUDIT.md`, or a reappearing `.claude/skills`, fails verification).
- `tools/verify.ps1` hardens the PowerShell path (Gradle stderr no longer aborts the run under Windows PowerShell 5.1).
- `tools/release.ps1`, `tools/install-hooks.ps1`, `tools/git-hooks/commit-msg` (already added before the eval; untouched by text pruning).
- This report and `tools/ablation/` (probes + per-run results) are the only markdown/data retained as audit evidence, by design.

Net: **674,099 B of measured agent-facing text → ~1,020 B of instructions (−99.8%)**, with all 18 eval runs still at ceiling and `verify.ps1` green (315 tests, 0 failures).

## 8. Recurring failure modes found (turned into fixes/tests, not prose)

1. **`verify.ps1` aborted under Windows PowerShell 5.1** — Gradle's JVM stderr warning became a terminating `NativeCommandError` under `$ErrorActionPreference = Stop`. 3/18 runs hit it; 2 routed around it via `cmd`. Fixed by invoking Gradle through `cmd.exe /c` and checking `$LASTEXITCODE`.
2. **Agents inspect git history** — the discarded pilot wave had commit messages like `docs(eval): condition B text`, which one agent read via `git log/show`. Rebuilt all eval commits with neutral messages, opaque worktree names, removed condition refs, fixed dates; re-ran all 18 replicates. Any future agent-text experiment must assume the agent will read `git log`, `git status`, and sibling worktrees unless isolated.
3. **Docs drift from code** — three independent docs carried stale versions/counts (see §2). Deleted rather than refreshed; the surviving facts are computed by tests/tools that fail when they go stale.
4. **Shared-repo side effects** — one run installed the commit hook by writing `core.hooksPath` in the shared `.git/config` mid-eval. Hook was then active for later commits (all still passed). Lesson: per-run state must include `.git/config`, or the tool must be installed before the experiment; the final repo now installs it deliberately.
5. **Wasted heavy verification** — two T1 runs assembled an APK for a version-number-only change. `verify.ps1` now defaults to compile+unit tests only; `assembleDebug` requires `-Assemble`.

## 9. Limitations

- **Ceiling effect**: both tasks are small, objective, and fully tool-supported; auto probes and judge saturated at maximum in all 18 runs. The result is strong evidence that *no measured text was necessary*, not evidence that text is harmful. A harder/exploratory task (large UI redesign, architecture change) could show value for some judgment text; it would need its own pre-registered eval.
- **n = 3 per cell**, one model route (`deepseek-v4.1-flash`; the blind judge is a separate isolated session of the same model, not a different model family — only one route was authorized in this environment).
- The tasks were deliberately chosen to be representative of *recent real commits* (release bump, comment-policy cleanup), which biases toward exactly the claims that were mechanizable. `docs/ui-guide.md`'s design rationale was therefore never exercised by a UI-design task; its deletion follows the pre-registered rule, not a task-specific measurement.
- Skill ablations are confounded by the harness: the catalog is global, so A/B/C differ only in the redundant repo copies; the leak audit (0/18 opens) plus catalog probes justify deletion.
- Subagent sessions do not auto-inject subdirectory instruction files, so text was delivered via root `AGENTS.md` (the file the harness does inject). A root GUI session may additionally load nested instruction files; the eval standardizes on the injection mechanism.
- Judge saw automated probe results as part of each case (intended: grade artifacts against objective evidence); anchoring is possible but the probes are saturated and objective.

## 10. Reproduce

- Probe/scoring code: `tools/ablation/probes.py` (task fixtures can be recreated from any commit with the 2 seeded comments and the baseline `fc37b70` version pair).
- Per-run data: `tools/ablation/results.json` (condition/task/rep, auto and judge scores, bytes read, commit subjects).
- Protocol: build three text-only commits on an identical code+tooling commit, create 3 detached worktrees per condition per task, run the task prompts given in §4 in fresh sessions, run `probes.py` on each committed worktree, strip `index`/SHA lines from diffs, blind-label them, grade with a separate judge session, and apply the rule from §4 unchanged.
