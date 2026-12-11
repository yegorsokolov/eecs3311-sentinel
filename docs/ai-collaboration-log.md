# AI-human collaboration log

These representative requests are paraphrases, not verbatim quotations. Entries group related increments; the [weekly commit summary](weekly-commit-summary.md) links the substantive published changes. The [tool and cost record](ai-tools-and-costs.md) identifies models, usage estimates and their limits.

The student supplied the accepted Stage 1 design, directed incremental development, confirmed review/testing through Step 21 and authorized publication. Codex assisted with implementation, integration, automated checks and documentation. Later assistant-run regression checks are distinguished from those confirmed human reviews; publication authorization alone does not establish additional manual testing.

## Design, configuration and domain contracts — October 20-21

**Request:** Implement the accepted design in small, reviewable Java increments. Preserve MVC, Investigation lifecycle ownership and the planned Strategy, Command, Observer and Adapter boundaries.

**AI contribution:** Mapped Stage 1 classes into packages; added Maven Wrapper, AppConfig/startup diagnostics, validated Request/CaseScope/Event contracts, defensive copies, guarded transitions and immutable snapshots. Corrected snapshot retention of the original analyst goal and RUNNING-to-PAUSED restoration.

**Human contribution:** Supplied the design, chose the scope, reviewed/tested the increments against Stage 1 and approved publication.

**Result:** The configuration, domain and lifecycle milestones passed 17, 40 and 65 cumulative automated tests respectively. Subsequent increments added the connected application behavior.

## Atomic import and scoped retrieval — October 22-28

**Request:** Add complete-batch validation, filtered log search, account activity and threat-feed lookup with reproducible synthetic examples. Enforce approved case scope before dispatch.

**AI contribution:** Implemented LogImporter, immutable DatasetStore versions, duplicate/conflict handling and UTC normalization; added LogSearchCommand, UserActivityCommand, IndicatorLookupCommand and ToolExecutor.Session. Added provenance, result limits, attempt accounting, timeout/cancellation and duplicate-call checks.

**Human contribution:** Reviewed/tested the individual increments, compared them with Stage 1 and authorized publication. Requested explicit commands and expected outcomes for review.

**Result:** Import accepted unique records and counted identical duplicates; invalid/conflicting batches preserved the old dataset. Retrieval verified SUCCESS, PARTIAL, EMPTY, UNKNOWN, stale-feed and invalid/out-of-scope outcomes. The executor milestone passed 212 cumulative tests.

## Evidence integration and planning — October 29

**Request:** Connect validated tool results to the case, then implement inspectable rule/model plans without silently falling back when the model fails.

**AI contribution:** Added canonical ResultVerifier/CaseEvidence checks and atomic evidence attachment; implemented PlanValidator, RulePlanningStrategy and LLMPlanningStrategy, dependency/scope checks, ModelBudget and bounded retry/repair. Integrated Ollama through LLMGateway with strict transport tests and separate live checks.

**Human contribution:** Confirmed review/testing of Steps 9-12 and approved their publication. Provided model failures and requested a working local Qwen connection.

**Result:** The isolated Step 9 publication snapshot passed 245 tests. Published plans retain explicit origin, scope and dependencies; planning does not collect evidence. Real Qwen results and earlier failures are recorded separately in the [verification summary](verification-log.md).

## Timeline, severity and grounded synthesis — October 29-November 3

**Request:** Complete F06-F09 with fixed explainable scoring, canonical timelines, cited hypotheses and analyst-reviewed response proposals.

**AI contribution:** Implemented TimelineBuilder, RuleSeverityPolicy and AnalysisService. R1-R4 have fixed weights 2/3/2/1; model output cannot change the score. Compact prompt references resolve to accepted evidence UUIDs. Added citation/schema checks, bounded repair, context limits and explicit partial results when model synthesis fails.

**Human contribution:** Confirmed review/testing of the severity and analysis increments and authorized publication. Subsequent regression corrections and automated checks were performed by Codex.

**Result:** Deterministic facts survive unavailable synthesis; accepted hypotheses and proposals retain citations and limitations. Reference validation is not a guarantee of semantic accuracy.

## Orchestration, persistence, follow-up and export — November 3

**Request:** Connect bounded plan-act-observe execution, recoverable cases, grounded follow-up and deterministic Markdown export.

**AI contribution:** Implemented AgentEngine.run/cancel with a retained scoped session and shared model budget; added atomic JSON snapshots, revision/lock checks, strict restoration, explicit paused-plan revalidation, cited conversation history and ReportService preview/export. Corrected null-answer repair and recovery edge cases with regression checks.

**Human contribution:** Confirmed review/testing of Steps 16-18 and approved publication. Requested preservation of evidence on partial failures and explicit overwrite behavior.

**Result:** Eight tool attempts, six model calls and two plan revisions bound a run. RUNNING restores as PAUSED; failed answers remain in history. Export uses accepted values without new inference. Dataset and case writes remain separately atomic.

## Shared CLI, Swing and scenario replay — November 4

**Request:** Expose the existing application services through both terminal and GUI workflows, and verify the full synthetic investigation. Replace the Evidence display with the latest query's results while retaining case evidence.

**AI contribution:** Implemented ApplicationSession/ActionDispatcher, CLI command parsing and JSON envelopes, SwingWorker/EDT presentation and scenario replay. Added process tests, query-input classification, latest-query display/preflight regressions, strict COMPLETE/citation/export/reopen gates and portable Python replay.

**Human contribution:** Supplied planning/query observations, specified the display behavior, confirmed review/testing through Step 21 and authorized publication. Additional publication-time fixes and checks are attributed to Codex.

**Result:** Both interfaces use the same controller services. Seven automated Swing checks cover dispatch, persistence, responsiveness and query display. Replay refuses incomplete analysis. Later combined verification passed 516 Java tests with zero failures, errors or skips; live model results are separately dated in the verification record.

## Provider configuration and cross-platform setup — October 29-November 4

**Request:** Make local Qwen setup reproducible, verify native Linux execution and permit compatible providers through the existing adapter boundary.

**AI contribution:** Added verified portable Ollama installation, model warmup, hidden-key provider configuration, ModelGatewayFactory/OpenAICompatibleAdapter, setup fixtures and a headless Linux verification flow. Checked actual completion, validated model planning and synthetic CLI execution.

**Human contribution:** Requested Windows/Linux setup and real-model verification and authorized publication of the remaining provider/setup work. That authorization does not imply additional manual review of every subsequent fix.

**Result:** Eighteen setup-helper tests passed. A fresh Ubuntu CPU run passed 404 Java tests plus actual Qwen investigation, cited follow-up, export and reopen. Hosted paid inference and Linux GUI/GPU execution were not verified.

## Submission documentation and application screenshots — November 4-21

**Request:** Check the report against the instructions, retain per-feature GUI/CLI videos, close the standalone CLI/documentation gap and show sample screenshots before using them. Retake screenshots without the cursor and recheck documentation for consistency and internal notes.

**AI contribution:** Maintained feature/class/method/pattern mappings, change rationales, five-pattern UML, weekly commit links, AI disclosure and cost estimates. Added twelve original-requirement comparisons and feature screenshots, a standalone CLI capture, supported options and a working task-file README example. Verified the example with real Qwen and rendered/reviewed the report. Consolidated superseded development notes into current operating and verification guidance.

**Human contribution:** Reviewed and approved the sample screenshots, authorized the remaining captures/report updates and requested cursor-free retakes and the final documentation audit.

**Result:** The report retains seven required sections, all twelve feature mappings and 27 feature-video links. Screenshot evidence records actual synthetic-case behavior. The dated Java test result, live model observations and human review claims remain separate.

## Stage 3 hosted KUMA evaluation and fixes — December 10

**Request.** Use the restored DefuzeX credits to evaluate Sentinel with ten official cases, preserve the original results, and replay the failures after fixing the underlying behavior. Update every report section and document every fix.

**Codex contribution.** Ran the case generator and Judge against the packaged Java evaluation entry point. Compared the replies with the accepted synthetic records and the Judge’s findings, added targeted regressions, and replayed the same signed inputs for before-and-after comparisons. Rebuilt the course container on York’s lab and repeated its preflight and local suite.

**Human contribution.** Provided access to the credited DefuzeX account and the York remote lab, directed the retest, and requested the full fix record.

**Evidence.** The [Stage 3 verification log](verification-log.md#stage-3-validation) lists each observed finding, the corresponding code change, and its regression check. The [Stage 3 report](../stage3-report.docx) records the case reviews and [shareable evidence](../evaluation/official-kuma-20261210.zip).

## Stage 3 follow-up, official retests, and submission review — December 11

**Request.** Use the newly added credits to finish official retesting of the five outstanding cases. Expand the report's collaboration section, show each testing and fixing cycle, and check the submission for internal notes and comments.

**Codex contribution.** Replayed the original signed inputs against the verified Stage 3 JAR. Kept the original verdicts, earlier official retests, and local regression results alongside the new findings. Expanded the report's request and response pairs to cover integration, local and container testing, official KUMA retests, and submission review.

**Human contribution.** Provided the additional credits and directed the wording, traceability, and submission review.

**Result.** The official replays cleared Cases 06 and 08. Case 09 returned insufficient evidence. Cases 05 and 10 retained issues for requested artifacts outside the available evidence or supported operations. The report records all five outcomes and refers to the archived Judge reports.

## Stage 3 follow-up on Cases 05, 09, and 10 — December 11

**Request.** Fix what is still failing in Cases 05, 09, and 10 and rerun the same inputs with the remaining KUMA credits. Record each fix and retest, keep the report's development requests close to the original wording, and push the submission.

**Codex contribution.** Added the requested sampling fields with explicit unknown values, grounded the trace reply in current-case collection records, and implemented read-only configuration fingerprinting and comparison. The first local replay caught a filename being mistaken for a JSON output request. The corrected JAR passed the local and Maven regression suites before the official replays.

**Result.** Cases 05 and 09 passed every official turn. After Case 10's first follow-up, I added a manifest and baseline comparison for the declared synthetic files. The next Judge run still expected deployment operations outside the investigation's scope. Both Case 10 retests and the related local checks are in the report and evidence archive.
