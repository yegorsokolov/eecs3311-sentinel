# Verification summary

Verification dates below distinguish automated fixtures, live model observations and documentation review. Historical counts describe the source snapshot tested on that date.

## Recorded checks

| Date (Toronto, 2026) | Check | Recorded result |
| --- | --- | --- |
| November 4 | JDK 17, Maven Wrapper verify on Windows | 516 Java tests; zero failures, errors or skips. Includes domain, import/retrieval, planning, providers, provenance, analysis/citations, budgets/cancellation, persistence, CLI processes and seven Swing checks. |
| November 4 | Setup and replay helpers | 18 setup-helper tests and four replay-helper tests passed with deterministic fixtures. Replay rejects incomplete analysis instead of accepting a successful dispatch alone. |
| October 29 | Fresh Ubuntu 24.04.5 x86-64 CPU verification | 404 Java tests and 18 setup tests passed; real completion, validated model planning, synthetic investigation, cited follow-up, export and case reopening passed. |
| November 4 | Fresh Windows checkout at 13329b5, cached model setup | Real Qwen planning and both GUI/CLI workflows reached COMPLETE / 7 HIGH; cited follow-up, export and reopening verified. A full dependency-download attempt was stopped for slow transfer. |
| November 21 | Live GUI/standalone CLI screenshot session | Synthetic case reached COMPLETE / 7 HIGH. GUI queries, duplicate import, MODEL planning, Run, cited follow-up, persistence and export verified. Fourteen screenshot assets support twelve feature placements and a standalone CLI placement. |
| November 21 | Exact README task-file example | Separate fresh CLI case reached COMPLETE / 7 HIGH and exported Markdown using real local Qwen analysis. |

The November 21 documentation work did not rerun the Java suite. See [screenshot evidence](screenshot-evidence.md) for the observed revisions and outputs, and [weekly commit summary](weekly-commit-summary.md) for published implementation milestones.

## Live model measurements

On October 29, Windows setup reused local Ollama/Qwen: diagnostic completion took 2.50 seconds and validated model planning took 25.03 seconds with one request. A separate Windows synthetic investigation completed a cited 7 HIGH assessment in 30.54 seconds and follow-up in 26.14 seconds. Measurements include the applicable launcher overhead and are single-case observations.

The fresh Linux check used Ubuntu 24.04.5, four shared vCPUs and 12 GiB RAM. Real completion took 2.13 seconds; planning took 45.03 seconds across two requests. The investigation reached COMPLETE / 7 HIGH with one hypothesis in 36.05 seconds; follow-up took 32.96 seconds. The full command took 283.91 seconds excluding provisioning and prerequisite installation. It exited zero. This configuration is an observed test environment, not a minimum specification.

An earlier November 4 Windows run fell back to CPU: a warm completion passed in 25.97 seconds, while planning and analysis hit the 60-second request deadline. The later successful replay does not eliminate that performance limitation. Model availability, hardware, prompt size and cold loading affect results.

## Reproduce

From the repository root with Python 3.10+ and a full JDK 17+:

```powershell
.\mvnw.cmd --batch-mode verify
python -m unittest discover -s scripts -p test_model_setup.py
```

On Linux, use `sh mvnw --batch-mode verify`. For setup and live model verification use `bash scripts/test-linux.sh`; this downloads model/runtime assets when needed and creates isolated synthetic storage under `runtime/test-runs/`. See [reviewer verification](reviewer-verification.md) for prerequisites and [README](../README.md#working-example-from-a-task-file) for the standalone example. Ordinary Java tests use local fixtures/fake providers and do not require live Qwen.

## Defects corrected and remaining limits

Regression checks cover strict JSON/null handling, canonical provenance and citation validation, shared budgets, cancellation, restore/revision conflicts, CLI invalid-input classification, and latest-query GUI display replacement. Accepted evidence remains accumulated in the case even when the latest query displays fewer records. Strict replay checks reject missing hypotheses, incomplete analysis or invalid citations.

Use one writer per dataset and avoid simultaneous GUI/CLI mutations of a case. Case and dataset writes are separately atomic; case locks do not create a cross-file transaction. A GUI session must reload externally changed datasets before using them. RUNNING snapshots restore as PAUSED and require explicit revalidation.

Analysis context is bounded to 24 accepted evidence items and candidate relationships to 1,000 pairs. Unknown asset criticality contributes zero and is disclosed. Valid references do not prove semantic correctness; natural-language scope checks are conservative. Hosted paid inference, native Linux GUI, ARM64 hardware and Linux GPU inference were not verified. Full Stage 3 deterministic expansion and KUMA behavioral evaluation remain outside the completed Stage 2 verification scope.
