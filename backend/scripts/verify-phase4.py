"""Exercise the running local services through Gateway. Creates demonstration records."""
import json
import os
import time
import urllib.error
import urllib.request
import uuid

BASE = os.environ.get("GATEWAY_URL", "http://localhost:8888").rstrip("/")

def request(path, body=None, role="DEVELOPER"):
    req = urllib.request.Request(BASE + path,
        data=json.dumps(body).encode() if body is not None else None,
        headers={"Content-Type": "application/json", "Authorization": "Bearer " + os.environ[role + "_ACCESS_TOKEN"]})
    with urllib.request.urlopen(req, timeout=15) as response:
        return response.status, json.load(response)

def main():
    code = "phase4-" + uuid.uuid4().hex[:12]
    catalog = "/application-service/api"
    release = "/release-service/api"
    _, app = request(catalog + "/applications", {"code": code, "name": "Phase 4 demo"}, "ADMIN")
    _, env = request(catalog + f"/applications/{app['id']}/environments", {"code": "PROD", "name": "Production"}, "ADMIN")
    rules = [{"metric": "CODE_COVERAGE", "operator": "GTE", "thresholdValue": 85},
             {"metric": "BUILD_SUCCESS", "operator": "EQ", "thresholdValue": 1}]
    _, policy = request(catalog + f"/environments/{env['id']}/policies",
                        {"manualApprovalRequired": True, "rules": rules}, "ADMIN")
    request(catalog + f"/policies/{policy['id']}/activate", {}, "ADMIN")
    sha = "0123456789abcdef0123456789abcdef01234567"
    _, rel = request(release + "/releases", {"applicationId": app["id"], "versionLabel": code, "commitSha": sha})
    for coverage, verdict, state in [(90, "PASS", "AWAITING_APPROVAL"), (80, "FAIL", "BLOCKED"),
                                     (None, "INCOMPLETE", "BLOCKED")]:
        run = code + "-" + str(coverage)
        def report(kind, data):
            return {"reportType": kind, "pipelineRunId": run, "commitSha": sha,
                    "producedAt": "2026-01-01T00:00:00Z", "data": data}
        reports = [report("BUILD", {"success": True})]
        if coverage is not None:
            reports.append(report("CODE_QUALITY", {"coveragePercent": coverage}))
        _, bundle = request(release + f"/releases/{rel['id']}/evidence-bundles",
                            {"pipelineProvider": "DEMO", "pipelineRunId": run, "commitSha": sha, "reports": reports})
        status, sub = request(release + f"/releases/{rel['id']}/submissions",
                              {"environmentId": env["id"], "evidenceBundleId": bundle["id"]})
        assert status == 202
        deadline = time.monotonic() + 180
        while time.monotonic() < deadline:
            _, current = request(release + f"/submissions/{sub['id']}")
            if current["workflowStatus"] != "PENDING":
                break
            time.sleep(2)
        else:
            raise TimeoutError("Submission remained pending")
        assert current["workflowStatus"] == state, current["workflowStatus"]
        _, result = request("/evaluation-service/api/evaluations/" + str(current["evaluationId"]))
        assert result["verdict"] == verdict, result["verdict"]
        print(verdict, "->", state)
    print("Demonstration records retained with prefix", code)

if __name__ == "__main__":
    main()
