# Feature screenshot evidence

Captured on 21 November 2026 from the running Java application with synthetic local data and local Qwen2.5 7B. These are application captures, not mockups. The report embeds one screenshot for each feature and a standalone CLI example. Existing GUI/CLI videos remain in [the demonstration index](demonstration-index.md).

The sequence uses case b080b567-c20d-480c-8efd-d9631f8ef9e6 and dataset screenshot_preview_20261121 v1. Images show successive saved revisions: initial rule-plan analysis, retrieval/import/export, then model replanning and another completed GUI run. Rule collection still invokes real Qwen for analysis. CLI wrappers decode the actual JSON envelope for display.

| Feature | Screenshot | Observed result |
| --- | --- | --- |
| F01 Natural language planning | [Open image](screenshots/F01-gui.png) | Accepted MODEL plan at dataset v1, inspected after the completed GUI run. The scoped logSearch step and MODEL origin remain visible. |
| F02 Validated dataset import | [Open image](screenshots/F02-gui.png) | Reimport of account-takeover.json succeeded: v1; accepted=0; duplicates=6. The original import accepted six events. History records both outcomes. |
| F03 Filtered security log search | [Open image](screenshots/F03-gui.png) | A GUI logSearch query returns scoped login records with evidence UUIDs, source event IDs, dataset version and inline provenance. The query returned source-linked evidence. |
| F04 Threat indicator enrichment | [Open image](screenshots/F04-gui.png) | indicatorLookup resolves observed IP 192.0.2.10 in demo-feed-v1. The returned payload contains its MALICIOUS verdict, local source and observation date. |
| F05 Account activity investigation | [Open image](screenshots/F05-cli.png) | The CLI userActivity result shows all six events: one success, five failures and one distinct host. Returned coverage is six, and truncated is false. |
| F06 Timeline correlation | [Open image](screenshots/F06-gui.png) | Run produces the UTC timeline. The visible first records retain event IDs, timestamps, target account, host, source position and dataset version. |
| F07 Grounded hypothesis analysis | [Open image](screenshots/F07-gui.png) | Accepted live Qwen hypothesis with a supporting evidence UUID, HIGH confidence and a limitation. Reference validation does not establish semantic correctness. |
| F08 Explainable severity | [Open image](screenshots/F08-gui.png) | The deterministic assessment is COMPLETE / 7 HIGH with contributing rules R1-R3. Unknown criticality remains disclosed; R4 contributes zero. |
| F09 Response recommendations | [Open image](screenshots/F09-gui.png) | The Assessment tab shows a HIGH REVIEW recommendation with a rationale, evidence reference, prerequisites and the analyst-approval marker. |
| F10 Contextual follow up | [Open image](screenshots/F10-gui.png) | Conversation retains an earlier unavailable answer and the successful retried answer citing four evidence UUIDs. Failed outcomes remain visible in saved history. |
| F11 Persistent cases and history | [Open image](screenshots/F11-gui.png) | A saved case is reopened as COMPLETED with its original UUID and audit history. The same snapshot is available to the standalone CLI. |
| F12 Report export | [Open image](screenshots/F12-gui.png) | Report preview shows case revision, COMPLETED status, scope, model, prompt, policy and feed versions. Export Markdown wrote the verified gui-export.md file. |

[Standalone CLI screenshot](screenshots/standalone-cli.png) shows the actual JAR command and accepted model hypothesis. [GUI activity retrieval](screenshots/F05-gui.png) supplements the CLI count panel. F08 and F09 deliberately share the Assessment capture, which shows both outputs.

Original requirements come from Sentinel_Stage_1_Design_Report_V3.docx, Section 3. Every feature comparison is in [feature implementation mapping](feature-implementation-mapping.md) and the updated [Word report](stage2-report.docx) / [PDF report](stage2-report.pdf). Image hashes and capture dimensions are recorded in [the manifest](screenshots/capture-manifest.json).

The first GUI answer was unavailable before its session reloaded the externally imported dataset. The retried CLI answer succeeded with four citations and was restored in Conversation; both outcomes remain visible. Restart/reopen with the same storage and use one writer per dataset. Citation validity does not establish that a model interpretation is correct.

All 14 screenshot assets were retaken with the pointer parked below the captured frame. GUI images frame the scope/tool controls and result area; CLI images frame the actual console output. The pointer and its halo remain outside the chosen frames. Displayed evidence and text were not retouched.
