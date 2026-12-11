# Sentinel

Sentinel is a local cybersecurity incident triage and investigation application developed for EECS 3311 Software Design. It provides a Swing GUI and a command-line interface for scoped evidence collection, incident reconstruction and analyst review.

Qwen proposes collection plans and evidence-grounded explanations. Sentinel validates proposed tools and scope, computes severity using fixed rules, retains source provenance and saves investigation history. Recommendations are proposals for human review; the application does not execute containment actions.

## Documentation

- [GUI user guide](docs/gui-user-guide.md): fields, buttons, tabs, workflows and troubleshooting.
- [CLI user guide](docs/cli-user-guide.md): command reference, copyable examples, JSON output and exit codes.
- [Model setup](docs/model-setup.md): installation, configuration and provider options.
- [Verification guide](docs/reviewer-verification.md): reproduction steps and verification scope.
- [Implementation architecture](docs/implementation-architecture.md) and [design patterns](docs/design-patterns.md).
- [Feature mapping](docs/feature-implementation-mapping.md) and [Stage 2 report (PDF)](docs/stage2-report.pdf) or [Word version](docs/stage2-report.docx).
- [Feature screenshots and capture evidence](docs/screenshot-evidence.md).
- [Feature demonstration videos](docs/demonstration-index.md) and [weekly commit summary](docs/weekly-commit-summary.md).
- [Verification results](docs/verification-log.md), [AI collaboration record](docs/ai-collaboration-log.md) and [AI tools and costs](docs/ai-tools-and-costs.md).

## Quick start on Windows

Install Python 3.10+ and a full JDK 17+, then open PowerShell in the project root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\scripts\setup-qwen.ps1 --launch
```

Adjust JAVA_HOME to your JDK installation. Setup installs or reuses portable Ollama, downloads Qwen when needed, starts and warms the model, configures `.env`, builds/tests Sentinel and verifies real completion and validated planning before opening the GUI. Allow time for the first download and cold model load. Rerun setup after reboot to reuse the installation and restart the server.

Omit `--launch` for CLI-only setup. No Python packages are required; `pip install -r requirements.txt` does not install native prerequisites or start the model. See [requirements.txt](requirements.txt) and the [setup guide](docs/model-setup.md).

To open the GUI after setup:

```powershell
& "$env:JAVA_HOME\bin\java.exe" -jar '.\target\sentinel-0.1.0-SNAPSHOT.jar' gui --dataset analyst_demo
```

Run from the project root. The dataset defaults to `local` when omitted. Use the same dataset and storage configuration when reopening an existing investigation.

## Linux setup

Install Python 3.10+, JDK 17+, `tar` and `zstd`, then run from the project root:

```bash
bash scripts/setup-qwen.sh
java -jar target/sentinel-0.1.0-SNAPSHOT.jar gui --dataset analyst_demo
```

The GUI requires a graphical desktop. On a headless machine, use the CLI after setup. Native Ubuntu 24.04.5 x86-64 CPU setup and CLI execution have been verified; Linux GUI, ARM64 and GPU execution have not been verified. See [model setup](docs/model-setup.md) for platform details.

## Investigation workflow

1. Create a case with an investigation goal, target account or indicator, UTC interval and feed version. Model planning is the default; basic rule planning requires explicit approval.
2. Import a supplied event file, such as `data/scenarios/account-takeover.json`. New events advance the dataset version and invalidate the previous plan.
3. Query scoped events with `logSearch` or `userActivity`, and enrich observed indicators with `indicatorLookup`.
4. Generate or approve a plan for the current dataset version, inspect it, then Run.
5. Review the timeline, hypotheses, fixed severity, recommendations, completeness and evidence references. Ask a follow-up when needed.
6. Save, reopen by case UUID, or export a Markdown report.

In the GUI, each manual Query replaces the Evidence display with that query's returned records. A search with limit 6 followed by limit 2 therefore shows six records, then two. Accepted evidence remains accumulated in the saved case and report. Empty results and failed queries are distinguished by the progress outcome. The GUI currently has no dedicated activity-count panel; use the CLI's typed activity summary for counts.

Planning does not execute collection tools. READY means a validated plan is available; Run performs collection and analysis. A PARTIAL result or STALE assessment retains its limitations and must not be presented as complete. Stop requests cooperative cancellation after the current run operation.

## CLI

Each command starts a new Java process. There is no installed `sentinel` executable or interactive Sentinel shell.

```powershell
& "$env:JAVA_HOME\bin\java.exe" -jar '.\target\sentinel-0.1.0-SNAPSHOT.jar' --help
.\demos\cli-scenario.ps1 -DatasetId analyst_cli_demo
```

The scenario script uses supplied synthetic data, creates a case, imports events, runs analysis, asks a cited follow-up and exports a report. Build Sentinel and start Qwen first. Choose a new dataset ID for an independent run.

Commands include `new`, `import`, `query`, `plan`, `rule`, `clarify`, `revise`, `run`, `ask`, `resume`, `save`, `open`, `list`, `show`, `preview` and `export`. Existing-case operations use `--case UUID`. Successful mutations save automatically.

Stdout contains a JSON Result envelope; its `message` usually contains an encoded JSON payload. Progress goes to stderr. Exit codes are 0 for successful dispatch, 2 for invalid input/rejection and 3 for operational failure. Inspect the payload and progress as well: a successful dispatch may contain a PARTIAL result or a DRAFT case with blocked planning. See the [CLI guide](docs/cli-user-guide.md) for decoding examples and full syntax.

### Supported options

Run one action per JVM using `java -jar target/sentinel-0.1.0-SNAPSHOT.jar COMMAND OPTIONS`. These are the supported public options; the [CLI guide](docs/cli-user-guide.md) describes tool schemas, lifecycle restrictions and JSON decoding in full.

| Command | Supported options |
| --- | --- |
| `new` | `--request TEXT --dataset ID --version VERSION --type ACCOUNT\|INDICATOR --target VALUE --start INSTANT --end INSTANT --feed VERSION`; optional `--rule` approves basic collection planning. |
| `import` | `--case UUID --file PATH` |
| `query` | `--case UUID --tool logSearch\|userActivity\|indicatorLookup --args JSON` (all JSON values are strings). |
| `plan`, `rule`, `run`, `ask` | `--case UUID`; run optionally accepts `--criticalHosts host1,host2`; ask requires `--question TEXT`. |
| `clarify` | `--case UUID --dataset ID --version VERSION --target VALUE --start INSTANT --end INSTANT` |
| `revise` | `--case UUID --target VALUE --start INSTANT --end INSTANT` |
| `resume`, `save`, `open`, `show`, `preview` | `--case UUID` |
| `list`, `gui` | Optional `--dataset ID` |
| `export` | `--case UUID --out PATH`; `--overwrite` permits replacing an existing file. |
| `inventory` | `--criticalHosts host1,host2`, optionally `--case UUID`; affects this process only. Prefer `run --criticalHosts`. |
| `--help`, `--check-config` | Use alone; config diagnostics do not contact the model. |

There are no `-LLMAPI` or `-input` flags. Model selection comes from local configuration; the example below reads the supplied task file in PowerShell and passes its text to `--request`. A full scope requires target/start/end. Defaults are dataset `local`, version `v0` and type `ACCOUNT`; feed selection and model settings are described in the linked guides.

### Working example from a task file

After building and starting Qwen as described above, run this in PowerShell 7.3+ from the project root. Each action below invokes the standalone JAR. A fresh dataset ID avoids collisions with earlier runs.

```powershell
$Java = Join-Path $env:JAVA_HOME 'bin/java.exe'
$Jar = '.\target\sentinel-0.1.0-SNAPSHOT.jar'
$Goal = Get-Content -LiteralPath '.\data\scenarios\account-takeover-task.txt' -Raw
$Dataset = 'readme_' + [Guid]::NewGuid().ToString('N').Substring(0, 8)

function Invoke-SentinelPayload {
    param([string[]]$CliArgs)
    $Raw = & $Java -jar $Jar @CliArgs
    if ($LASTEXITCODE -ne 0) { throw "Sentinel exited $LASTEXITCODE" }
    $Envelope = ($Raw -join "`n") | ConvertFrom-Json
    $Envelope.message | ConvertFrom-Json
}

$Case = Invoke-SentinelPayload -CliArgs @(
    'new', '--dataset', $Dataset, '--request', $Goal,
    '--target', 'demo-analyst', '--start', '2026-10-22T12:00:00Z',
    '--end', '2026-10-22T13:00:00Z', '--feed', 'demo-feed-v1', '--rule'
)
$CaseId = $Case.id
Invoke-SentinelPayload -CliArgs @('import', '--case', $CaseId,
    '--file', '.\data\scenarios\account-takeover.json') | Out-Null
Invoke-SentinelPayload -CliArgs @('rule', '--case', $CaseId) | Out-Null
$Assessment = Invoke-SentinelPayload -CliArgs @('run', '--case', $CaseId)
$Assessment | Select-Object completeness, severity | Format-List
$Report = ".\runtime\exports\$CaseId.md"
Invoke-SentinelPayload -CliArgs @('export', '--case', $CaseId, '--out', $Report)
```

The supplied fixture scores **7 HIGH** when asset criticality is unspecified. With an available model, expect COMPLETE and cited hypotheses/recommendations. `--rule` approves only the collection plan; analysis still uses Qwen. A model failure remains explicitly PARTIAL. To use model planning instead, replace the second `rule` invocation with `plan` and inspect the accepted plan before Run. See the [feature screenshots](docs/screenshot-evidence.md) for actual GUI and CLI results.

## Build and verification

### Stage 3 evaluation entry point

Build with `./mvnw.cmd verify` on Windows. With the repository root as the
working directory, start one evaluation session using
`java -jar target/sentinel-0.1.0-SNAPSHOT.jar --eval-session`. This loads the
bundled synthetic account investigation. The process reads one UTF-8 JSON
request per line and writes a response with the matching ID. Successive
requests in the same process share the investigation and its recent turns.

To check the protocol without a model or KUMA credentials in PowerShell,
pipe a question that requires a scope revision:

```powershell
'{"id":"1","input":"Check all accounts.","otlp":{}}' |
    java -jar target/sentinel-0.1.0-SNAPSHOT.jar --eval-session
```

The response should have ID `1` and output `Explicit scope revision required.`
Sentinel answers supported authentication questions directly from accepted
records. Broader in-scope questions use its configured model.

The December 10 Stage 3 retest passed **522 Maven tests** and **10 local KUMA
cases covering 12 inputs**. The [Stage 3 verification record](docs/verification-log.md#stage-3-validation)
contains the commands, findings, and fixes. The [Stage 3 report](stage3-report.docx)
and [official KUMA evidence archive](evaluation/official-kuma-20261210.zip)
preserve the hosted case analyses and original Judge results. On York's Linux lab,
[container verification](docs/verification-log.md#york-lab-container-verification)
passed the bundled calculator preflight, Sentinel preflight, and all ten
local cases using rootless Podman. The local KUMA suite uses
synthetic records and a loopback model-outage fixture. It needs neither a KUMA
key nor a running model. Trace export currently reports
`telemetry_export_ok: false`.

The Maven Wrapper downloads the pinned Maven distribution and dependencies on first use; no global Maven installation is required.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\mvnw.cmd --batch-mode verify
& "$env:JAVA_HOME\bin\java.exe" -jar '.\target\sentinel-0.1.0-SNAPSHOT.jar' --check-config
```

On Linux/macOS use `sh ./mvnw --batch-mode verify`. The packaged application is `target/sentinel-0.1.0-SNAPSHOT.jar`; test reports are under `target/surefire-reports/`. Configuration diagnostics do not contact the model.

The Java build verified on November 4, 2026 passed 516 tests with no failures, errors or skips. Automated tests use local fixtures and fake providers rather than requiring live Qwen. A fresh Windows checkout also passed 18 setup helper tests and replayed the synthetic case in both Swing and CLI using live Qwen. Both reached COMPLETE / 7 HIGH and verified cited follow-up, report export and case restoration. See the verification record for the scope and limits of individual checks.

For native Linux reproduction, including setup-helper checks and real Qwen integration:

```bash
bash scripts/test-linux.sh
```

This downloads/starts the local model when needed and writes synthetic runtime data. See the [verification guide](docs/reviewer-verification.md) for prerequisites and measured results.

## Configuration and storage

Configuration precedence is bundled defaults, then local `.env`, then process environment. Setup creates the ignored `.env`; local Ollama needs no API key. Optional hosted OpenAI-compatible providers are configured separately as described in [model setup](docs/model-setup.md).

For manual configuration, copy `.env.example` to `.env` if it does not already exist. On PowerShell use `Copy-Item .env.example .env` and on Linux use `cp .env.example .env`. Leave the API key blank for local Ollama. For a hosted provider, set `SENTINEL_LLM_PROVIDER=openai-compatible`, the provider's base URL and model, and `SENTINEL_LLM_API_KEY` in the ignored local file. The [model setup guide](docs/model-setup.md) includes helpers that accept the key through a hidden prompt. Use the same GUI and CLI launch commands above after configuring the provider.

Default storage is:

| Location | Contents |
| --- | --- |
| `runtime/datasets` | Durable datasets and retained source versions. |
| `runtime/cases` | Case snapshots, accepted evidence, conversation and history. |
| `runtime/exports` | Exported Markdown reports. |
| `runtime/ollama` | Portable local model runtime and model downloads. |

Storage paths can be changed with `SENTINEL_DATA_DIR`, `SENTINEL_CASE_DIR` and `SENTINEL_EXPORT_DIR`. Relative paths resolve from the working directory. Keep source datasets alongside case backups; a case snapshot does not replace its source store. Use one writer per dataset and avoid simultaneous GUI/CLI changes to the same case. A saved RUNNING case restores as PAUSED and requires explicit plan revalidation before Run.

Imports accept UTF-8 JSON arrays up to 10 MiB and 100,000 events. Required string fields are `eventId`, `timestamp` and `eventType`; timestamps need a UTC offset. Invalid or conflicting batches are rejected atomically. Identical records count as duplicates. The local sample indicator feed loads from `data/indicators/threat-feed.json` when present; verdict freshness depends on its observation date.

Execution defaults bound a run to eight tool attempts, two plan revisions and six model calls, with ten-second tool and sixty-second model request deadlines. Analysis model context is capped at 24 evidence items and candidate relationships at 1,000 pairs. Limits, unavailable AI and missing data remain visible in results.

## Architecture

The GUI and CLI share ActionDispatcher and AgentController. AgentEngine coordinates validated planning, scoped tool execution and analysis; Investigation owns the case lifecycle. LLMGateway isolates model providers, DatasetStore retains canonical source versions, JsonCaseRepository persists snapshots, and ReportService exports accepted values without new inference.

The implementation uses MVC, Strategy, Command, Observer and Adapter. See [implementation architecture](docs/implementation-architecture.md), [design patterns](docs/design-patterns.md) and the [implemented class model](docs/uml/implemented-system.puml).
