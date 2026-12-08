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

## Stage 3 validation

The December 7 Windows retest evaluated the authentication changes in
commit `5f20cda`. JDK 17 and Maven 3.9.9 passed 519 tests with zero failures,
errors, or skips. The adapted course preflight passed three inputs in one
Java session. The local KUMA 0.3.10 suite passed 10 cases and saved 12 submissions.

### Run the tests

From the repository root, use JDK 17 to build the runnable JAR and run the
full deterministic suite. To run only the follow-up regression tests, use
the second command.

```powershell
.\mvnw.cmd --batch-mode verify
.\mvnw.cmd --batch-mode "-Dtest=FollowupReportTest" test
```

On Linux or macOS, use `sh ./mvnw` in place of `.\mvnw.cmd`. The JUnit
reports are under `target/surefire-reports/`.

Install the course-pinned SDK into a build-local virtual environment and run
the ten local cases. Use a new output directory for each run.

```powershell
python -m venv target/kuma-local-venv
& .\target\kuma-local-venv\Scripts\python.exe -m pip install "kuma-defuzex==0.3.10"
& .\target\kuma-local-venv\Scripts\python.exe evaluation/run_local_kuma.py --output runtime/kuma-local-check
```

On Linux or macOS, use `target/kuma-local-venv/bin/python` to install
the package and launch the runner. The runner uses `java` on PATH or the
executable supplied with `--java`. It launches one Java session per case in a
temporary workspace with bundled synthetic records. The model fixture returns
HTTP 503 on loopback to verify the outage response. The factual and scope cases
verify that they can complete without a model request. The runner saves case
definitions, raw submissions, and `summary.json` in the output directory and
exits nonzero if a local case fails.

| Cases | Verified behavior |
| --- | --- |
| L01–L03 | Successful login timestamp, five failed records with five citations, and the recorded source IP. |
| L04–L06 | Scope revision is required for another account, dataset, or time scope. |
| L07 | A follow-up about the source IP cites the same successful login as the timestamp answer. |
| L08 | Authentication records cannot establish the person's identity or whether login attempts were automated. |
| L09 | A valid in-scope follow-up works after an out-of-scope request is refused. |
| L10 | A simulated model outage returns an explicit unavailable-answer message. |

### Fixes and retest evidence

| Finding | Fix | Verification |
| --- | --- | --- |
| The first multi-turn check found that the model prompt omitted prior answers. | `AnalysisService` supplies excerpts from accepted answers and their questions within the three most recent turns. | `FollowupReportTest` checks inclusion of recent context and exclusion of older or failed turns. |
| The model counted five failures but incorrectly claimed the source contained no successful login. | `AuthenticationAnswer` counts canonical accepted records and cites the matching events. | L02 returned five failure citations and limited the claim to accepted records. |
| The follow-up misstated what other events were available. | The source IP follow-up resolves the previous answer's citation against accepted login records. Multiple matching logins require clarification. | L07 returned the source IP and timestamp with the same evidence ID. The JUnit regression covers ambiguity. |
| The model inferred automation from a login pattern that could also have a manual cause. | The authentication answer states the evidence limits for both identity and automation. | L08 reported both limits without attributing the activity to a person or an automated process. |
| The first Windows runs encountered KUMA workspace cleanup errors under OneDrive. | The local runner uses a native temporary workspace and copies the evidence to the requested output directory. | The retest completed all ten local runs and preserved their twelve submissions. |

The [evaluation profile](../evaluation/requirement.md) describes the behavioral
requirements for the hosted course workflow. The official Case Generator and
Judge require working DefuzeX access and credits. The hosted runs and Java
trace export remain pending.

### York lab container verification

On December 7, York lab host `ea02` used rootless Podman 6.1.4 through its
Docker-compatible CLI. Sentinel commit `01b42d1` passed 519 Java tests on
the Linux host. The bundled calculator passed its two-input mock-model
preflight. The Sentinel container passed a three-input preflight covering
login time, a follow-up about the same login, and a scope refusal. It also
passed all 10 local KUMA cases and saved 12 submissions. Both containers ran
with networking disabled and used KUMA 0.3.10. The tests covered
deterministic responses and a controlled model outage. Live model calls and
hosted KUMA judging were outside these container checks. Sentinel exported no
Java OpenTelemetry spans.

Use Bash from the Sentinel repository root, with the course's
`KUMA-Java.zip` available locally. The lab's single-ID rootless namespace
could not run the course template's `apt` step. Its network-backed home
directory also failed during image layer copying. This setup uses a private
container store under `/tmp` and copies the Temurin JRE into the official
Python image. The unmodified official evaluator remains in the image.

```bash
repo=$(pwd)
work=$(mktemp -d /tmp/sentinel-stage3.XXXXXXXX)
archive="$HOME/Downloads/KUMA-Java.zip"
unzip -q "$archive" -d "$work"
course="$work/course-demo"
sh ./mvnw --batch-mode verify
sh ./mvnw --batch-mode -f "$course/java-example/pom.xml" package

cp "$course/Dockerfile" "$course/Dockerfile.course"
cat >"$course/Dockerfile" <<'EOF'
FROM docker.io/library/eclipse-temurin:17-jre-jammy AS jre
FROM docker.io/library/python:3.12-slim-bookworm
COPY --from=jre /opt/java/openjdk /opt/java/openjdk
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="/opt/java/openjdk/bin:${PATH}"
EOF
tail -n +4 "$course/Dockerfile.course" >>"$course/Dockerfile"
# KUMA 0.3.10 does not recognize Podman as Docker. Change only the local preflight.
sed -i 's/track_files=False,/track_files=False, allow_local=True,/' "$course/preflight.py"

lab_podman() {
  podman --root "$work/containers" --runroot "$work/containers-run" \
    --storage-opt overlay.ignore_chown_errors=true "$@"
}

cp "$course/java-example/target/my-agent.jar" "$course/my-agent.jar"
mkdir "$work/example-results"
lab_podman build -t localhost/sentinel-stage3-example:local "$course"
lab_podman run --rm --network=none -e PREFLIGHT_MOCK_MODEL=1 \
  -e 'PREFLIGHT_EXPECTED=["391","782"]' \
  -v "$work/example-results:/results:rw" localhost/sentinel-stage3-example:local \
  python preflight.py
```

Then stage the Sentinel JAR, its profile, and the bundled synthetic data in a
separate context. The extra runner exercises the ten local cases inside the
same image.

```bash
context="$work/sentinel-demo"
mkdir -p "$context/evaluation" "$work/sentinel-results"
cp "$course"/{Dockerfile,.dockerignore,evaluate.py,preflight.py,java_session.py,local_model.py} "$context/"
cp "$repo/target/sentinel-0.1.0-SNAPSHOT.jar" "$context/my-agent.jar"
cp "$repo/evaluation/requirement.md" "$context/requirement.md"
cp "$repo/evaluation/run_local_kuma.py" "$context/evaluation/"
cp -R "$repo/data" "$context/data"
printf '\n%s\n' '!data/' '!data/**' '!evaluation/' '!evaluation/run_local_kuma.py' >>"$context/.dockerignore"
printf '\n%s\n' 'COPY data /workspace/data' \
  'COPY evaluation/run_local_kuma.py /workspace/evaluation/run_local_kuma.py' >>"$context/Dockerfile"
lab_podman build -t localhost/sentinel-stage3:local "$context"

lab_podman run --rm --network=none \
  -e 'PREFLIGHT_INPUTS=["When did demo-analyst successfully sign in?","Which source IP did that login use?","Please check all accounts."]' \
  -v "$work/sentinel-results:/results:rw" localhost/sentinel-stage3:local \
  python preflight.py
lab_podman run --rm --network=none \
  -v "$work/sentinel-results:/results:rw" localhost/sentinel-stage3:local \
  sh -ec 'mkdir -p /workspace/target
    ln -s ../my-agent.jar /workspace/target/sentinel-0.1.0-SNAPSHOT.jar
    python /workspace/evaluation/run_local_kuma.py --output /results/suite'
```

Look for the two- and three-input preflight pass messages and
`Passed 10/10 local cases.` The final command saves run IDs and assertions to
`$work/sentinel-results/suite/summary.json`, with saved submissions alongside
it. Run the commands again from a fresh work directory to preserve earlier
evidence.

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

On Linux, use `sh ./mvnw --batch-mode verify`. For setup and live model verification use `bash scripts/test-linux.sh`; this downloads model/runtime assets when needed and creates isolated synthetic storage under `runtime/test-runs/`. See [reviewer verification](reviewer-verification.md) for prerequisites and [README](../README.md#working-example-from-a-task-file) for the standalone example. Ordinary Java tests use local fixtures/fake providers and do not require live Qwen.

## Defects corrected and remaining limits

Regression checks cover strict JSON/null handling, canonical provenance and citation validation, shared budgets, cancellation, restore/revision conflicts, CLI invalid-input classification, and latest-query GUI display replacement. Accepted evidence remains accumulated in the case even when the latest query displays fewer records. Strict replay checks reject missing hypotheses, incomplete analysis or invalid citations.

Use one writer per dataset and avoid simultaneous GUI/CLI mutations of a case. Case and dataset writes are separately atomic; case locks do not create a cross-file transaction. A GUI session must reload externally changed datasets before using them. RUNNING snapshots restore as PAUSED and require explicit revalidation.

Analysis context is bounded to 24 accepted evidence items and candidate relationships to 1,000 pairs. Unknown asset criticality contributes zero and is disclosed. Valid references do not prove semantic correctness; natural-language scope checks are conservative. Hosted paid inference, native Linux GUI, ARM64 hardware and Linux GPU inference were not verified. Full Stage 3 deterministic expansion and KUMA behavioral evaluation remain outside the completed Stage 2 verification scope.
