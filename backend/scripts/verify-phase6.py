"""Local integration check. Creates temporary Keycloak users and persistent demo records."""
import datetime as dt
from pathlib import Path
import runpy
import uuid

helpers = runpy.run_path(str(Path(__file__).with_name("verify-phase5.py")))
expect, token, call = (helpers[k] for k in ("expect", "token", "call"))
KC, GATEWAY, REALM = (helpers[k] for k in ("KC", "GATEWAY", "REALM"))

def stamp(value):
    return value.isoformat().replace("+00:00", "Z")

def main():
    import os
    import secrets
    admin = token("master", "admin-cli", os.environ["KC_ADMIN_USERNAME"], os.environ["KC_ADMIN_PASSWORD"])
    api = f"{KC}/admin/realms/{REALM}"
    created, tokens = [], {}
    suffix = uuid.uuid4().hex[:10]
    try:
        for role in ("ADMIN", "DEVELOPER", "REVIEWER"):
            username = f"rg6-{suffix}-{role.lower()}"
            password = secrets.token_urlsafe(32)
            _, headers = expect(201, api+"/users", "POST",
                {"username":username,"firstName":"Test","lastName":role,"email":username+"@example.invalid",
                 "enabled":True,"emailVerified":True,"credentials":[{"type":"password","value":password,"temporary":False}]}, admin)
            uid = headers["Location"].rstrip("/").split("/")[-1]
            created.append(uid)
            mapping, _ = expect(200, api+"/roles/"+role, token=admin)
            expect(204, api+f"/users/{uid}/role-mappings/realm", "POST", [mapping], admin)
            tokens[role] = token(REALM, "releaseguard-cli", username, password)
        a = GATEWAY+"/application-service/api"
        r = GATEWAY+"/release-service/api"
        e = GATEWAY+"/evaluation-service/api"
        adm, dev, rev = (tokens[k] for k in ("ADMIN","DEVELOPER","REVIEWER"))
        app, _ = expect(201,a+"/applications","POST",{"code":"rg6-"+suffix,"name":"Simulation demo"},adm)
        env, _ = expect(201,a+f"/applications/{app['id']}/environments","POST",{"code":"PROD","name":"Production"},adm)
        def policy(threshold):
            result, _ = expect(201,a+f"/environments/{env['id']}/policies","POST",
                {"manualApprovalRequired":True,"rules":[{"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":threshold}]},adm)
            return result["id"]
        baseline = policy(80)
        expect(200,a+f"/policies/{baseline}/activate","POST",token=adm)
        sha = "0123456789abcdef0123456789abcdef01234567"
        release, _ = expect(201,r+"/releases","POST",
            {"applicationId":app["id"],"versionLabel":"rg6-"+suffix,"commitSha":sha},dev)
        now = dt.datetime.now(dt.timezone.utc)
        submissions, evaluations = [], []
        for coverage in (78,82,87,94):
            run = f"rg6-{suffix}-{coverage}"
            bundle, _ = expect(201,r+f"/releases/{release['id']}/evidence-bundles","POST",
                {"pipelineProvider":"DEMO","pipelineRunId":run,"commitSha":sha,"reports":[{
                    "reportType":"CODE_QUALITY","pipelineRunId":run,"commitSha":sha,
                    "producedAt":stamp(now-dt.timedelta(hours=1)),"data":{"coveragePercent":coverage}}]},dev)
            sub, _ = expect(202,r+f"/releases/{release['id']}/submissions","POST",
                {"environmentId":env["id"],"evidenceBundleId":bundle["id"]},dev)
            import time
            deadline = time.monotonic()+150
            while time.monotonic()<deadline:
                state, _ = expect(200,r+f"/submissions/{sub['id']}",token=dev)
                if state["workflowStatus"]!="PENDING": break
                time.sleep(2)
            else: raise AssertionError("Evaluation remained pending")
            assert state["verdict"]==("FAIL" if coverage==78 else "PASS")
            if coverage==94:
                expect(200,r+f"/submissions/{sub['id']}/approval","POST",
                       {"decision":"APPROVE","comment":"Demo review"},rev)
                state, _ = expect(200,r+f"/submissions/{sub['id']}",token=rev)
                assert state["workflowStatus"]=="AUTHORIZED"
            submissions.append(state)
            evaluations.append(expect(200,e+f"/evaluations/{state['evaluationId']}",token=rev)[0])
        candidate = policy(90)
        active = policy(75)
        expect(200,a+f"/policies/{active}/activate","POST",token=adm)
        active_before, _ = expect(200,a+f"/environments/{env['id']}/active-policy",token=rev)
        body = {"applicationId":app["id"],"environmentId":env["id"],"baselinePolicyVersionId":baseline,
                "candidatePolicyVersionId":candidate,"periodFrom":stamp(now-dt.timedelta(days=1)),
                "periodTo":stamp(dt.datetime.now(dt.timezone.utc)+dt.timedelta(minutes=5)),"limit":500}
        url = e+"/simulations"
        expect(401,url,"POST",body)
        expect(403,url,"POST",body,dev)
        direct = helpers["os"].environ.get("EVALUATION_URL","http://localhost:8083").rstrip("/")+"/api/simulations"
        expect(403,direct,"POST",body,dev)
        expect(400,url,"POST",{**body,"limit":501},rev)
        other, _ = expect(201,a+"/applications","POST",{"code":"rg6-other-"+suffix,"name":"Other"},adm)
        other_env, _ = expect(201,a+f"/applications/{other['id']}/environments","POST",
                              {"code":"DEV","name":"Other"},adm)
        other_policy, _ = expect(201,a+f"/environments/{other_env['id']}/policies","POST",
            {"manualApprovalRequired":False,"rules":[{"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":50}]},adm)
        expect(400,url,"POST",{**body,"candidatePolicyVersionId":other_policy["id"]},rev)
        run, _ = expect(201,url,"POST",body,rev)
        assert run["baseline"]["status"]=="ARCHIVED" and run["candidate"]["status"]=="DRAFT"
        assert run["sampleSize"]==4 and run["matchingCount"]==4 and not run["truncated"]
        assert run["passToNonPass"]==2 and run["nonPassToPass"]==0 and run["changedVerdicts"]==2
        assert run["distinctReleases"]==1 and run["impactedReleases"]==1
        assert run["statistics"]["baselineCounts"]["PASS"]==3
        assert run["statistics"]["candidateCounts"]["PASS"]==1
        assert run["statistics"]["candidateCounts"]["FAIL"]==3
        assert run["statistics"]["candidateBlockingRules"]["CODE_COVERAGE"]==3
        details = []
        for page in range(2):
            result, _ = expect(200,url+f"/{run['id']}/items?size=2&page={page}",token=rev)
            details.extend(result["content"])
        assert len(details)==4 and len({i["historicalEvaluationId"] for i in details})==4
        assert any("3 percentage points" in (rule["recommendation"] or "")
                   for item in details for rule in item["candidateResults"])
        limited, _ = expect(201,url,"POST",{**body,"limit":2},adm)
        assert limited["sampleSize"]==2 and limited["matchingCount"]==4 and limited["truncated"]
        empty, _ = expect(201,url,"POST",{**body,"periodFrom":"2000-01-01T00:00:00Z",
                                        "periodTo":"2001-01-01T00:00:00Z"},rev)
        assert empty["sampleSize"]==0 and not any(empty["statistics"]["baselineCounts"].values())
        # Editing a draft cannot alter the stored simulation snapshot.
        expect(200,a+f"/policies/{candidate}/draft","PUT",
            {"manualApprovalRequired":True,"rules":[{"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":95}]},adm)
        stored, _ = expect(200,url+f"/{run['id']}",token=rev)
        assert stored["candidate"]==run["candidate"] and stored["statistics"]==run["statistics"]
        active_after, _ = expect(200,a+f"/environments/{env['id']}/active-policy",token=rev)
        assert active_before==active_after
        for sub, evaluation in zip(submissions,evaluations):
            assert expect(200,r+f"/submissions/{sub['id']}",token=rev)[0]==sub
            assert expect(200,e+f"/evaluations/{evaluation['id']}",token=rev)[0]==evaluation
        print("Comparaison 80/90, recommandations, pagination, limites et échantillon vide vérifiés")
        print("Permissions, snapshots et historique inchangé vérifiés")
        print("Données de démonstration conservées sous le préfixe rg6-"+suffix)
    finally:
        for uid in created:
            expect(204,api+"/users/"+uid,"DELETE",token=admin)

if __name__ == "__main__":
    main()
