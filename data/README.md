# Synthetic example data

Use [scenarios/account-takeover.json](scenarios/account-takeover.json) for the complete GUI/CLI walkthrough. It contains five failed logins followed by one success for demo-analyst from the feed-matched example IP 192.0.2.10. The fixed severity is 7 HIGH, or 8 when workstation-1 is explicitly declared critical for the run. [The task file](scenarios/account-takeover-task.txt) supplies the natural-language goal used in the [README example](../README.md). [scenarios/benign.json](scenarios/benign.json) supplies a sparse success-only alternative; sparse evidence is not a general safety guarantee.

## Import validation fixtures

- [samples/import-valid.json](samples/import-valid.json): two unique login events and one identical duplicate with an equivalent UTC timestamp.
- [samples/import-conflict.json](samples/import-conflict.json): a new event followed by conflicting content for demo-1. Import after the valid sample to check whole-batch rejection.
- [samples/import-invalid.json](samples/import-invalid.json): timestamp without a UTC offset; expected validation failure.
- [samples/import-additional.json](samples/import-additional.json): a third event, advancing the valid sample dataset to v2 and invalidating its old plan/session.

After packaging, run `jshell --class-path target/sentinel-0.1.0-SNAPSHOT.jar demos/import-demo.jsh` from the project root.

## Indicator feed and empty fixtures

[indicators/threat-feed.json](indicators/threat-feed.json) contains versioned synthetic IPv4, domain and IPv6 records with source observation dates. Freshness is date-dependent. The packaged `demos/indicator-demo.jsh` uses a fixed clock for repeatable fresh/stale/unknown/error checks. See the [GUI guide](../docs/gui-user-guide.md#indicatorlookup) and [CLI guide](../docs/cli-user-guide.md#enrich-an-observed-indicator) for arguments and result interpretation.

The older `samples/account-takeover.json`, `samples/benign-activity.json` and `samples/incomplete-evidence.json` contain empty arrays. They provide no investigation evidence; use the populated scenarios above for demonstrations. `inventory/assets.json` is also empty and is not loaded as critical-host inventory. Supply critical hosts in the GUI Run field or CLI `run --criticalHosts workstation-1` instead.

All fixtures use synthetic accounts, example domains and reserved example IPs. Preserve source positions and dataset versions. Runtime storage belongs under `runtime/`; no SQL database is required.
