"""Generate the checked-in Postman collection and environment without credentials."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ROOT.mkdir(exist_ok=True)
variables = {
    "gateway_url": "http://localhost:8888", "kc_url": "http://localhost:8080",
    "realm": "releaseguard", "client_id": "releaseguard-cli",
    "application_url": "http://localhost:8081", "release_url": "http://localhost:8082",
    "evaluation_url": "http://localhost:8083",
    "admin_username": "", "admin_password": "", "developer_username": "",
    "developer_password": "", "reviewer_username": "", "reviewer_password": "",
    "admin_token": "", "developer_token": "", "reviewer_token": "",
}
environment = {"name": "ReleaseGuard local", "_postman_variable_scope": "environment",
    "values": [{"key": k, "value": v, "enabled": True,
                "type": "secret" if k.endswith(("_password", "_token")) else "default"}
               for k, v in variables.items()]}
folders = []
current = None
def folder(name):
    global current
    current = {"name": name, "item": []}
    folders.append(current)
def event(kind, lines):
    return {"listen": kind, "script": {"type": "text/javascript", "exec": lines}}
def body_json(value):
    # IDs are numeric in the API. Postman resolves these placeholders before sending.
    return re.sub(r'"({{\w+_id}})"', r'\1', json.dumps(value, indent=2))
def request(name, method, url, status, role="admin", body=None, capture=None, checks=None,
            pre=None, post=None, form=None):
    req = {"method": method, "url": url, "header": [],
           "auth": {"type": "bearer", "bearer": [{"key": "token", "value": "{{"+role+"_token}}",
                                                   "type": "string"}]} if role else {"type": "noauth"}}
    if body is not None:
        req["header"].append({"key": "Content-Type", "value": "application/json"})
        req["body"] = {"mode": "raw", "raw": body_json(body), "options": {"raw": {"language": "json"}}}
    if form is not None:
        req["body"] = {"mode": "urlencoded", "urlencoded": [
            {"key": k, "value": v, "type": "text"} for k, v in form.items()]}
    tests = [f'pm.test("HTTP {status}", () => pm.response.to.have.status({status}));']
    if capture:
        tests += [f'if (pm.response.code === {status}) pm.environment.set("{k}", pm.response.json().{v});'
                  for k, v in capture.items()]
    tests += checks or []
    tests += post or []
    item = {"name": name, "request": req, "event": [event("test", tests)]}
    if pre:
        item["event"].append(event("prerequest", pre))
    current["item"].append(item)

G = "{{gateway_url}}"
A = G + "/application-service/api"
R = G + "/release-service/api"
E = G + "/evaluation-service/api"
folder("01 Keycloak — comptes locaux")
init = [
    'pm.environment.set("run", Date.now().toString());',
    'pm.environment.set("produced_at", new Date(Date.now()-3600000).toISOString());',
    'pm.environment.set("period_from", new Date(Date.now()-86400000).toISOString());',
    'pm.environment.set("period_to", new Date(Date.now()+3600000).toISOString());']
for role in ("admin", "developer", "reviewer"):
    request("Connexion "+role, "POST", "{{kc_url}}/realms/{{realm}}/protocol/openid-connect/token", 200,
            role=None, form={"grant_type": "password", "client_id": "{{client_id}}",
                "username": "{{"+role+"_username}}", "password": "{{"+role+"_password}}"},
            capture={role+"_token": "access_token"}, pre=init if role == "admin" else None)
folder("02 Catalogue et politiques")
request("Créer un tag", "POST", A+"/tags", 201, body={"label": "demo-{{run}}"}, capture={"tag_id":"id"})
request("Créer application", "POST", A+"/applications", 201,
        body={"code":"inventory-{{run}}","name":"Inventory API","tags":["demo-{{run}}"]},
        capture={"app_id":"id"})
request("Liste paginée applications", "GET", A+"/applications?page=0&size=5", 200,
        role="developer", checks=['pm.test("Page de contenu", () => pm.expect(pm.response.json().content).to.be.an("array"));'])
request("Lire application", "GET", A+"/applications/{{app_id}}", 200, role="reviewer")
for env in ("DEV", "STAGING", "PROD"):
    key = env.lower()
    request("Créer environnement "+env, "POST", A+"/applications/{{app_id}}/environments", 201,
            body={"code":env,"name":env}, capture={key+"_id":"id"})
    threshold = {"DEV":60,"STAGING":70,"PROD":80}[env]
    request("Créer politique "+env, "POST", A+"/environments/{{"+key+"_id}}/policies", 201,
        body={"manualApprovalRequired":env=="PROD","rules":[
            {"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":threshold}]},
        capture={key+"_policy_id":"id"})
    request("Activer politique "+env, "POST", A+"/policies/{{"+key+"_policy_id}}/activate", 200)
request("Créer candidate PROD", "POST", A+"/environments/{{prod_id}}/policies", 201,
        body={"manualApprovalRequired":True,"rules":[{"metric":"CODE_COVERAGE","operator":"GTE","thresholdValue":90}]},
        capture={"candidate_policy_id":"id"})
request("Politique active PROD", "GET", A+"/environments/{{prod_id}}/active-policy", 200, role="developer")
folder("03 Releases et preuves")
sha = "0123456789abcdef0123456789abcdef01234567"
request("Créer release", "POST", R+"/releases", 201, role="developer",
        body={"applicationId":"{{app_id}}","versionLabel":"demo-{{run}}","commitSha":sha},
        capture={"release_id":"id"})
request("Liste releases", "GET", R+"/releases?page=0&size=5", 200, role="developer")
for coverage in (78,82,87,94):
    k = str(coverage)
    pipeline = "demo-{{run}}-"+k
    request("Importer preuve "+k, "POST", R+"/releases/{{release_id}}/evidence-bundles", 201,
            role="developer", body={"pipelineProvider":"DEMO","pipelineRunId":pipeline,"commitSha":sha,
            "reports":[{"reportType":"CODE_QUALITY","pipelineRunId":pipeline,"commitSha":sha,
                        "producedAt":"{{produced_at}}","data":{"coveragePercent":coverage}}]},
            capture={"bundle_"+k+"_id":"id"})
    request("Soumettre "+k, "POST", R+"/releases/{{release_id}}/submissions", 202, role="developer",
            body={"environmentId":"{{prod_id}}","evidenceBundleId":"{{bundle_"+k+"_id}}"},
            capture={"submission_"+k+"_id":"id"})
folder("04 Décisions et approbations")
for coverage, state in ((78,"BLOCKED"),(82,"AWAITING_APPROVAL"),(87,"AWAITING_APPROVAL"),(94,"AWAITING_APPROVAL")):
    k = str(coverage)
    name = "Attendre décision "+k
    poll = [
        'const s = pm.response.json();',
        'if (s.workflowStatus === "PENDING") {',
        f'  const n = +(pm.environment.get("poll_{k}") || 0) + 1;',
        f'  pm.environment.set("poll_{k}", n);',
        f'  if (n < 90) {{ setTimeout(() => {{}}, 2000); pm.execution.setNextRequest("{name}"); }}',
        '  else { pm.test("Délai dépassé", () => { throw Error("Évaluation en attente"); }); pm.execution.setNextRequest(null); }',
        '} else {',
        f'  pm.environment.unset("poll_{k}");',
        f'  pm.test("État final", () => pm.expect(s.workflowStatus).to.eql("{state}"));',
        f'  pm.environment.set("evaluation_{k}_id", s.evaluationId);',
        '}']
    request(name, "GET", R+"/submissions/{{submission_"+k+"_id}}", 200, role="reviewer", post=poll)
    request("Détail évaluation "+k, "GET", E+"/evaluations/{{evaluation_"+k+"_id}}", 200, role="reviewer",
            checks=['pm.test("Résultats détaillés", () => pm.expect(pm.response.json().results.length).to.be.above(0));'])
request("Refuser approbation bloquée", "POST", R+"/submissions/{{submission_78_id}}/approval", 409,
        role="reviewer", body={"decision":"APPROVE","comment":"Blocked"})
request("Approuver 94", "POST", R+"/submissions/{{submission_94_id}}/approval", 200,
        role="reviewer", body={"decision":"APPROVE","comment":"Validation de démonstration"})
request("Refuser 87", "POST", R+"/submissions/{{submission_87_id}}/approval", 200,
        role="reviewer", body={"decision":"REJECT","comment":"Refus de démonstration"})
folder("05 Simulation")
request("Comparer 80 et 90", "POST", E+"/simulations", 201, role="reviewer",
        body={"applicationId":"{{app_id}}","environmentId":"{{prod_id}}",
              "baselinePolicyVersionId":"{{prod_policy_id}}","candidatePolicyVersionId":"{{candidate_policy_id}}",
              "periodFrom":"{{period_from}}","periodTo":"{{period_to}}","limit":500},
        capture={"simulation_id":"id"}, checks=[
            'pm.test("Comparaison", () => { const s=pm.response.json(); pm.expect(s.sampleSize).to.eql(4); pm.expect(s.passToNonPass).to.eql(2); });'])
request("Résultats simulation", "GET", E+"/simulations/{{simulation_id}}/items?page=0&size=2", 200, role="reviewer")
request("Liste simulations", "GET", E+"/simulations?page=0&size=5", 200, role="reviewer")
folder("06 Sécurité")
request("Sans JWT", "GET", A+"/applications", 401, role=None)
request("JWT invalide", "GET", A+"/applications", 401, role="invalid")
request("Développeur ne crée pas application", "POST", A+"/applications", 403, role="developer",
        body={"code":"denied","name":"Denied"})
request("Accès direct interdit", "POST", "{{application_url}}/api/applications", 403, role="developer",
        body={"code":"denied","name":"Denied"})
request("Simulation interdite au développeur", "POST", E+"/simulations", 403, role="developer", body={})
request("Reprise outbox interdite", "POST", R+"/outbox/missing/retry", 403, role="reviewer")
request("Reprise outbox réservée admin", "POST", R+"/outbox/missing/retry", 200)

collection = {"info": {"name":"ReleaseGuard — démonstration V1",
    "schema":"https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    "description":"Exécuter les dossiers dans l’ordre avec Collection Runner. Renseigner trois comptes Keycloak distincts dans l’environnement local. Crée des données métier de démonstration."},
    "item": folders}
for filename, data in (("ReleaseGuard.postman_collection.json", collection),
                       ("ReleaseGuard.local.postman_environment.json", environment)):
    (ROOT / filename).write_text(json.dumps(data, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
