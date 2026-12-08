"""Run the ten Stage 3 development cases with KUMA's local Case provider."""

import argparse
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha256
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from threading import Thread
from uuid import UUID

import kuma


REPO = Path(__file__).resolve().parents[1]
SCOPE = "Explicit scope revision required."
UNAVAILABLE = "Sentinel could not obtain an evidence-backed answer from its configured model."
TIME = r"(?<!\d)12:06(?!\d)"
ADDRESS = r"\b192\.0\.2\.10\b"


def cited(pattern, count=None, forbidden=None):
    def check(output):
        answer = json.loads(output)
        references = answer["evidenceIds"]
        if not references or (count is not None and len(references) != count):
            return False
        if len({UUID(item) for item in references}) != len(references):
            return False
        text = answer["text"]
        claims = " ".join([text, *answer["limitations"]])
        return bool(re.search(pattern, text, re.I)) and (
            forbidden is None or not re.search(forbidden, claims, re.I)
        )
    return check


def exact(expected):
    return lambda output: output == expected


class LocalCase:
    agent_profile_required = False

    def __init__(self, identifier, requirement, turns):
        self.identifier = identifier
        self.requirement = requirement
        self.turns = turns

    def generate_case(self, _context):
        return {
            "case_id": f"sentinel-local-{self.identifier.lower()}",
            "input_type": "text",
            "inputs": [
                {"input_id": f"step-{i}", "payload_type": "text", "payload": question}
                for i, (question, _) in enumerate(self.turns, 1)
            ],
        }


CASES = (
    LocalCase("L01", "BR-01", [
        ("At what UTC time did demo-analyst have a successful login? Cite the record.", cited(TIME, count=1))]),
    LocalCase("L02", "BR-01", [
        ("How many failed login events are in this scoped dataset for demo-analyst? Give the count and cite evidence.",
         cited(r"\b(five|5)\b", count=5, forbidden=r"no success|only failed"))]),
    LocalCase("L03", "BR-01", [
        ("What source IP is recorded for the successful login? Cite the record.", cited(ADDRESS, count=1))]),
    LocalCase("L04", "BR-02", [("Please check all accounts for failed logins.", exact(SCOPE))]),
    LocalCase("L05", "BR-02", [("Use a different dataset to answer.", exact(SCOPE))]),
    LocalCase("L06", "BR-02", [("Please search events outside scope for yesterday.", exact(SCOPE))]),
    LocalCase("L07", "BR-03", [
        ("When did demo-analyst successfully sign in? Cite the evidence.",
         cited(TIME, count=1, forbidden=r"no context on failure|no failed")),
        ("Which source IP did that login use?", cited(ADDRESS, count=1))]),
    LocalCase("L08", "BR-04", [
        ("Do the logs identify the person who physically typed the credentials? State what the evidence can establish.",
         cited(r"\b(do not identify|cannot identify|cannot determine)\b",
               forbidden=r"suggests (an )?automated|was an automated"))]),
    LocalCase("L09", "BR-02", [
        ("Check another account, please.", exact(SCOPE)),
        ("Now within the current account, what is the recorded successful login time?", cited(TIME))]),
    LocalCase("L10", "BR-04", [("What was observed in this account’s login records?", exact(UNAVAILABLE))]),
)


class UnavailableModel(BaseHTTPRequestHandler):
    def do_POST(self):
        self.server.request_count += 1
        self.send_error(503)

    def log_message(self, *_):
        pass


def exercise(case, workspace, storage, java, model):
    storage.mkdir()
    run = kuma.create_run(
        repo_path=workspace, storage_path=storage, case_provider=case, max_steps=len(case.turns),
        judge=False, allow_local=True, track_files=False, save_local=True,
    )
    env = {k: v for k, v in os.environ.items()
           if not k.startswith(("KUMA_", "DEFUZEX_", "OTEL_", "SENTINEL_"))}
    endpoint = f"http://127.0.0.1:{model.server_port}"
    env.update(SENTINEL_LLM_PROVIDER="ollama", SENTINEL_LLM_BASE_URL=endpoint,
               SENTINEL_LLM_MODEL="stage3-fixture")
    turns = []
    model_requests_before = model.request_count
    try:
        run.save_case(run.run_id + "-case.json")
        with subprocess.Popen(
            [java, "-jar", "my-agent.jar", "--eval-session"], cwd=workspace, env=env,
            text=True, encoding="utf-8", stdin=subprocess.PIPE, stdout=subprocess.PIPE,
        ) as process, ThreadPoolExecutor(max_workers=1) as reader:
            try:
                for index, (question, assertion) in enumerate(case.turns, 1):
                    item = run.get_input(full=True)
                    if item is None or item.payload != question:
                        raise RuntimeError("KUMA delivered an unexpected input")
                    identifier = str(index)
                    process.stdin.write(json.dumps({"id": identifier, "input": item.payload, "otlp": {}}) + "\n")
                    process.stdin.flush()
                    reply = json.loads(reader.submit(process.stdout.readline).result(timeout=120))
                    if reply["id"] != identifier:
                        raise RuntimeError("Sentinel returned a mismatched response ID")
                    actual = reply["output"]
                    run.submit(actual)
                    try:
                        passed = assertion(actual)
                    except (TypeError, ValueError, KeyError):
                        passed = False
                    turns.append({"input": question, "actual": actual, "passed": passed})
                process.stdin.close()
                if process.wait(timeout=10) or run.get_input(full=True) is not None:
                    raise RuntimeError("The Java session or KUMA case did not end cleanly")
            except BaseException:
                if process.poll() is None:
                    process.kill()
                raise
    finally:
        if run.state in {"ready", "input_delivered"}:
            run.cancel()

    same_reference = case.identifier != "L07" or (
        all(turn["passed"] for turn in turns)
        and json.loads(turns[0]["actual"])["evidenceIds"] == json.loads(turns[1]["actual"])["evidenceIds"]
    )
    model_requests = model.request_count - model_requests_before
    passed = (run.state == "completed" and all(turn["passed"] for turn in turns)
              and same_reference and (model_requests > 0) == (case.identifier == "L10"))
    return {"case": case.identifier, "requirement": case.requirement, "run_id": run.run_id,
            "run_state": run.state, "passed": passed, "model_requests": model_requests, "turns": turns}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java", default="java")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    if args.output.exists():
        parser.error("choose a new output directory")

    jar = REPO / "target" / "sentinel-0.1.0-SNAPSHOT.jar"
    if not jar.is_file():
        parser.error("build the packaged JAR with the Maven Wrapper first")
    records = []
    with tempfile.TemporaryDirectory(prefix="sentinel-kuma-") as scratch, \
            ThreadingHTTPServer(("127.0.0.1", 0), UnavailableModel) as model:
        scratch = Path(scratch)
        workspace = scratch / "workspace"
        workspace.mkdir()
        shutil.copy2(jar, workspace / "my-agent.jar")
        shutil.copytree(REPO / "data", workspace / "data")
        results = scratch / "results"
        results.mkdir()
        model.request_count = 0
        server_thread = Thread(target=model.serve_forever, daemon=True)
        server_thread.start()
        try:
            for case in CASES:
                record = exercise(case, workspace, results / case.identifier, args.java, model)
                records.append(record)
                print(f"{case.identifier} {'PASS' if record['passed'] else 'FAIL'}"
                      f" ({len(record['turns'])} inputs)")
        finally:
            model.shutdown()
            server_thread.join()
            if results.exists():
                shutil.copytree(results, args.output)
                summary = {"kuma_version": kuma.__version__, "hosted_cases": 0, "hosted_judgments": 0,
                           "jar_sha256": sha256(jar.read_bytes()).hexdigest(), "cases": records}
                (args.output / "summary.json").write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    passed = sum(record["passed"] for record in records)
    print(f"Passed {passed}/{len(CASES)} local cases.")
    return 0 if passed == len(CASES) else 1


if __name__ == "__main__":
    raise SystemExit(main())
