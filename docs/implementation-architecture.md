# Current implementation architecture

For operating instructions, see the [GUI user guide and behaviour reference](gui-user-guide.md) and [CLI user guide and command reference](cli-user-guide.md). These describe the current interface contracts separately from the service architecture below.

The single-user composition is ApplicationSession -> shared ActionDispatcher/AgentController -> AgentEngine and Investigation. Both views use the same controller. DatasetStore supplies immutable retained source versions, JsonCaseRepository saves aggregate snapshots and ReportService exports accepted values.

AgentEngine.run independently validates a READY plan, opens one scoped executor session and shares the planning ModelBudget with analysis. Eight tool attempts, six model calls, two plan revisions and provider/tool deadlines bound execution. Accepted event indicators may extend the visible plan; counters and duplicate history remain in the same session. Failures preserve accepted evidence and deterministic analysis as PARTIAL; fatal application errors are explicit FAILED. Stop is cooperative after the current operation.

AnalysisService derives timeline and policy-v1 Facts from canonical sources. R1/R2/R3/R4 contribute 2/3/2/1 once. Compact model refs map to canonical evidence UUIDs, including optional contradictions. Both compact and full structured synthesis receive schema/citation checks and one bounded repair. No model score or executable response action is accepted. Model context is capped at 24 source items, candidate relationships at 1000 pairs.

Persistence uses closed record JSON, duplicate-key/trailing/type rejection, bounded UTF-8 reads and atomic writes. Dataset snapshots retain all historical versions and source-dated feed provenance. Case locks reject competing/stale writes; restored RUNNING becomes PAUSED. Source availability is checked before retrieval, while unavailable archived cases remain inspectable. Use one dataset writer at a time; case and dataset files are separately atomic.

Swing renders saved values in Plan, Evidence, Timeline, Hypotheses, Assessment, Conversation, History and Report tabs. Background workers route Actions through the same dispatcher as CLI. CLI emits JSON Result envelopes and stderr progress; successful mutations and failed follow-up records save automatically. Critical-host inventory is explicit per run/process.

Updated UML: [class model](uml/implemented-system.puml), [runtime sequences](uml/runtime-sequences.puml), and the three PNG class views. The Stage 1 use-case actors/goals are retained; no features or patterns are replaced.

## Application boundaries

| Boundary | Responsibility | Verification |
| --- | --- | --- |
| MVC | ApplicationSession composes both views; ActionDispatcher routes actions to AgentController; Investigation guards accepted state. | ApplicationFlowTest and shared CLI/Swing checks |
| Strategy | LLMPlanningStrategy and explicitly approved RulePlanningStrategy implement PlanningStrategy.createPlan(context, budget). PlanValidator independently checks scope, registry tools and dependencies. SeverityPolicy fixes the score independently of synthesis. | PlanningTest, ModelPlanningTest and analysis checks |
| Command | ToolExecutor.Session validates and dispatches LogSearchCommand, UserActivityCommand and IndicatorLookupCommand against DatasetStore. | ToolExecutorTest and evidence integration checks |
| Observer | EventBus delivers immutable progress to isolated ProgressListener callbacks; audit entries remain durable case data. | EvidenceIntegrationTest and Swing checks |
| Adapter | ModelGatewayFactory selects OllamaAdapter or OpenAICompatibleAdapter through LLMGateway; ModelHttpTransport bounds requests and sanitizes failures. | Adapter fixtures and separately recorded live Qwen checks |

## Import and retrieval

AgentController preflights state before LogImporter validates the entire batch. DatasetStore publishes an immutable version atomically; Investigation records the summary. A changed version invalidates the plan and old sessions, marks analysis stale and preserves historical evidence. Rejected batches and unchanged duplicate imports preserve the previous version.

Retrieval sessions bind case identity, immutable scope, attempt counters and duplicate-call history. ResultVerifier checks source identity, canonical payload, provenance, filters and metadata before Investigation attaches unique evidence. CaseEvidence authorizes indicator enrichment only from accepted in-scope event records. A manual query starts a separate operation budget; an autonomous run retains one session.

## Planning and model requests

Complete scope is required for planning. Missing scope remains DRAFT. Explicit rule approval selects a labeled RULE plan; model failure never silently selects it. PlanValidator enforces allowed tools, unique calls, revisions 0-2 and prerequisites on earlier steps. Planning itself does not retrieve evidence.

Planning uses the bundled planning-v1 template and JSON-encoded context. ModelPlanParser rejects unsupported fields and assigns application-owned IDs, revisions and origin. One repair and one transient retry share ModelBudget with subsequent run analysis. Saved PAUSED cases use AgentController.resume and AgentEngine.revalidate to validate the unchanged plan without a model call or revision reset.

Adapters issue one bounded HTTP attempt with strict response parsing, no redirects and an end-to-end body deadline. The application owns retries. Successful plans record available model/prompt identifiers. Deterministic transport fixtures and live Qwen measurements are distinguished in the [verification record](verification-log.md).

## Persistence and presentation

JsonCaseRepository validates snapshot identity, references and monotonic revisions before AtomicFiles replaces the case file. DatasetStore persists retained event and feed versions separately. A case snapshot does not replace its source store. Keep both in backups and avoid concurrent writers. An archived case can remain inspectable even when its source dataset is unavailable for new retrieval.

ReportService formats accepted snapshot values without inference. GUI preview and CLI preview/export use the same service. Existing exports require GUI confirmation or the CLI overwrite switch. See the [feature mapping](feature-implementation-mapping.md) for each workflow's classes, methods and original requirement.
