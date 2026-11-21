# Follow-up contract

The implemented follow-up contract is documented in [answer.md](answer.md). AnalysisService.answer constructs the operational prompt from canonical evidence and the accepted case scope; this file is a contract reference, not a separately loaded template.

Ordinary questions reuse accepted evidence. An explicit refresh: prefix requests bounded, scope-validated collection before answering. Answers require validated evidence references; unavailable or invalid model output is recorded as a failed conversation entry. Scope changes require explicit analyst input.
