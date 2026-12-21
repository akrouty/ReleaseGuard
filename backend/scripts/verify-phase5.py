"""Local integration check. Creates temporary Keycloak users and persistent business demo data."""
import concurrent.futures
import json
import os
import secrets
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

KC = os.environ.get("KC_URL", "http://localhost:8080").rstrip("/")
GATEWAY = os.environ.get("GATEWAY_URL", "http://localhost:8888").rstrip("/")
REALM = "releaseguard"

def call(url, method="GET", body=None, token=None, form=False):
    headers = {}
    data = None
    if body is not None:
        data = (urllib.parse.urlencode(body) if form else json.dumps(body)).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded" if form else "application/json"
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        response = urllib.request.urlopen(req, timeout=20)
    except urllib.error.HTTPError as exc:
        response = exc
    with response:
        raw = response.read()
        try:
            result = json.loads(raw) if raw else None
        except (ValueError, UnicodeError):
            result = None
        return response.status, result, response.headers

def expect(status, url, method="GET", body=None, token=None, form=False):
    actual, result, headers = call(url, method, body, token, form)
    if actual != status:
        raise AssertionError(f"{method} {urllib.parse.urlsplit(url).path}: HTTP {actual}, expected {status}")
    return result, headers

def token(realm, client, username, password):
    result, _ = expect(200, f"{KC}/realms/{realm}/protocol/openid-connect/token", "POST",
        {"grant_type":"password", "client_id":client, "username":username, "password":password}, form=True)
    return result["access_token"]

def main():
    admin = token("master", "admin-cli", os.environ["KC_ADMIN_USERNAME"], os.environ["KC_ADMIN_PASSWORD"])
    api = f"{KC}/admin/realms/{REALM}"
    created = []
    tokens = {}
    suffix = uuid.uuid4().hex[:10]
    try:
        for name, roles in {"admin":["ADMIN"], "dev":["DEVELOPER"], "review":["REVIEWER"],
                            "dual":["DEVELOPER","REVIEWER"]}.items():
            username = f"rg-{suffix}-{name}"
            password = secrets.token_urlsafe(32)
            _, headers = expect(201, api + "/users", "POST",
                {"username":username, "firstName":"Test", "lastName":name,
                 "email":username+"@example.invalid", "enabled":True, "emailVerified":True,
                 "credentials":[{"type":"password","value":password,"temporary":False}]}, admin)
            uid = headers["Location"].rstrip("/").split("/")[-1]
            created.append(uid)
            mappings = [expect(200, api + "/roles/" + role, token=admin)[0] for role in roles]
            expect(204, api + f"/users/{uid}/role-mappings/realm", "POST", mappings, admin)
            tokens[name] = token(REALM, "releaseguard-cli", username, password)
        a = GATEWAY + "/application-service/api"
        r = GATEWAY + "/release-service/api"
        e = GATEWAY + "/evaluation-service/api"
        for url in [a+"/applications", r+"/releases", e+"/evaluations"]:
            expect(401, url)
            expect(401, url, token="invalid")
        for env, path in [("APPLICATION_URL","/api/applications"), ("RELEASE_URL","/api/releases"),
                          ("EVALUATION_URL","/api/evaluations")]:
            url = os.environ.get(env, {"APPLICATION_URL":"http://localhost:8081",
                "RELEASE_URL":"http://localhost:8082","EVALUATION_URL":"http://localhost:8083"}[env]) + path
            expect(401, url)
            expect(200, url, token=tokens["dev"])
        expect(403, a+"/applications", "POST", {"code":"denied","name":"Denied"}, tokens["dev"])
        expect(403, r+"/releases", "POST", {}, tokens["admin"])
        expect(403, r+"/releases", "POST", {}, tokens["review"])
        for service in [r, e]:
            expect(403, service+"/outbox/missing/retry", "POST", token=tokens["review"])
            expect(200, service+"/outbox/missing/retry", "POST", token=tokens["admin"])
        direct = os.environ.get("APPLICATION_URL","http://localhost:8081")
        expect(403, direct+"/api/applications", "POST", {"code":"denied","name":"Denied"}, tokens["dev"])
        print("401, 403, roles, outbox ADMIN et accès directs vérifiés")
        app, _ = expect(201, a+"/applications", "POST", {"code":"phase5-"+suffix,"name":"Phase 5"}, tokens["admin"])
        env, _ = expect(201, a+f"/applications/{app['id']}/environments", "POST",
                        {"code":"PROD","name":"Production"}, tokens["admin"])
        policy, _ = expect(201, a+f"/environments/{env['id']}/policies", "POST",
            {"manualApprovalRequired":True,"rules":[{"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":85}]}, tokens["admin"])
        expect(200, a+f"/policies/{policy['id']}/activate", "POST", token=tokens["admin"])
        sha = "0123456789abcdef0123456789abcdef01234567"
        rel, _ = expect(201, r+"/releases", "POST",
            {"applicationId":app["id"],"versionLabel":"phase5-"+suffix,"commitSha":sha}, tokens["dual"])
        for index, coverage in enumerate([90,90,80]):
            run = f"phase5-{suffix}-{index}"
            bundle, _ = expect(201, r+f"/releases/{rel['id']}/evidence-bundles", "POST",
                {"pipelineProvider":"DEMO","pipelineRunId":run,"commitSha":sha,"reports":[{
                    "reportType":"CODE_QUALITY","pipelineRunId":run,"commitSha":sha,
                    "producedAt":"2026-01-01T00:00:00Z","data":{"coveragePercent":coverage}}]}, tokens["dual"])
            sub, _ = expect(202, r+f"/releases/{rel['id']}/submissions", "POST",
                {"environmentId":env["id"],"evidenceBundleId":bundle["id"]}, tokens["dual"])
            deadline = time.monotonic()+150
            while time.monotonic()<deadline:
                state, _ = expect(200, r+f"/submissions/{sub['id']}", token=tokens["dual"])
                if state["workflowStatus"] != "PENDING": break
                time.sleep(2)
            else: raise AssertionError("Evaluation remained pending")
            approval = r+f"/submissions/{sub['id']}/approval"
            if coverage == 80:
                assert state["workflowStatus"] == "BLOCKED"
                expect(409, approval, "POST", {"decision":"APPROVE","comment":"Blocked"}, tokens["review"])
            else:
                assert state["workflowStatus"] == "AWAITING_APPROVAL"
                expect(403, approval, "POST", {"decision":"APPROVE","comment":"Self"}, tokens["dual"])
                decision = "APPROVE" if index == 0 else "REJECT"
                if index == 0:
                    def concurrent_review(_):
                        return call(approval, "POST", {"decision":decision,"comment":"Review"}, tokens["review"])[0]
                    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
                        assert sorted(pool.map(concurrent_review, range(2))) == [200, 409]
                else:
                    expect(200, approval, "POST", {"decision":decision,"comment":"Review"}, tokens["review"])
                expect(409, approval, "POST", {"decision":decision,"comment":"Repeat"}, tokens["review"])
                final, _ = expect(200, r+f"/submissions/{sub['id']}", token=tokens["review"])
                assert final["workflowStatus"] == ("AUTHORIZED" if index == 0 else "REJECTED")
        print("OpenFeign JWT, RabbitMQ, approbation, refus, auto-approbation et blocage vérifiés")
        print("Données métier de démonstration conservées sous le préfixe phase5-" + suffix)
    finally:
        for uid in created:
            expect(204, api + "/users/" + uid, "DELETE", token=admin)

if __name__ == "__main__":
    main()
