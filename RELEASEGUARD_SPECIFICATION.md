# ReleaseGuard — Cahier des charges fonctionnel et technique (V1)

**Projet validé :** plateforme DevSecOps de validation, de simulation et d'aide à la décision pour les déploiements logiciels.  
**Cadre :** mini-projet JEE / Spring Boot, 5ème année Génie Logiciel, EPI Sousse, 2026–2027.  
**Dossier local :** `D:\FA\JEE\projet-JEE`.  
**État initial :** conception V1 ; aucun développement ni test n'est considéré comme réalisé à la seule lecture de ce document.

## 0. Instructions permanentes pour Codex

Ce fichier constitue le contrat fonctionnel et technique du projet. Il s'applique au code, aux tests, aux configurations et à la documentation de tout le dépôt. Le fichier `AGENTS.md` à la racine demande à Codex de le consulter et de respecter ces décisions.

- Lire ce fichier avant toute création ou modification. Lire également `Synthese_JEE_Spring_Boot_Microservices.md` à la racine du dépôt pour retrouver les notions réellement étudiées et les contraintes de l'enseignant.
- Le sujet ReleaseGuard et son périmètre V1 sont validés. NetOptimizer AI est un autre projet et ne doit pas être intégré ici.
- Exécuter les tâches demandées phase par phase. Ne pas anticiper une phase non demandée ni développer des fonctionnalités futures sans validation de l'étudiant.
- Si une demande contredit le cahier des charges, signaler la contradiction et proposer une correction ; ne pas modifier silencieusement le périmètre, le découpage des services, les contrats ou les exigences de l'enseignant.
- Les choix détaillés ci-dessous sont une proposition de conception de référence pour la V1. Une adaptation nécessaire à la compatibilité ou à la simplicité est possible, mais doit être justifiée et validée lorsqu'elle modifie l'architecture ou le comportement métier.
- Éviter la sur-ingénierie : privilégier un code Spring Boot clair, structuré, fonctionnel, conforme au cours et que l'étudiant peut expliquer pendant la soutenance. Ne pas ajouter de framework simplement parce qu'il est moderne.
- Avant toute création de projet, inspecter l'existant et vérifier les versions réelles de Java, Maven, Spring Boot et Spring Cloud ; ne pas écraser un travail existant ni remplacer automatiquement une version imposée par le professeur.
- Les sources doivent contenir des commentaires utiles sur les choix métier et les communications distribuées, sans commentaires redondants. Les identifiants techniques et classes Java seront en anglais ; la documentation de projet peut rester en français.
- Vérifier uniquement ce qui a réellement été implémenté. Exécuter les tests pertinents et rapporter leur résultat réel, les erreurs ou les étapes manuelles nécessaires. Ne jamais annoncer un test réussi sans exécution.
- Ne jamais modifier une migration Flyway déjà appliquée ; ajouter une nouvelle migration. Ne jamais inclure de mots de passe réels, tokens, client secrets ou données privées dans GitHub, les logs ou les exemples.
- Ne pas lancer de déploiement réel, publier un dépôt ou effectuer un commit/push sans demande de l'étudiant. Tenir le README et les exemples de requêtes cohérents avec le code.

## 1. Problématique et positionnement

Dans une équipe de développement, des outils CI/CD exécutent des builds, des tests, des analyses de qualité et des analyses de sécurité. Un résultat individuel favorable ne suffit pas nécessairement à déterminer si une version précise est autorisée à être mise en production. Les critères peuvent dépendre de l'application, de l'environnement cible, des preuves disponibles et des approbations attendues.

ReleaseGuard est une couche de **gouvernance de release**, située entre les résultats des contrôles CI/CD et la décision d'autorisation. Il centralise les preuves, applique des politiques configurables, explique ses décisions, conserve leur traçabilité et simule l'effet d'une modification de politique sur des évaluations historiques.

Il ne remplace pas GitHub Actions, Jenkins, SonarQube, JUnit ou un scanner de vulnérabilités ; il exploite des résultats produits par ces outils, sous un format normalisé. Le principe des quality gates et de la gouvernance existe déjà dans des solutions professionnelles. L'apport du projet est une implémentation propre, pédagogique, autonome et transparente, et non la revendication d'une invention mondiale.

### Objectifs métier de la V1

1. Enregistrer plusieurs applications et leurs environnements.
2. Définir des politiques de validation différentes pour chaque couple application/environnement, sans coder les seuils en dur.
3. Enregistrer une version logicielle et un ensemble cohérent de preuves de contrôles, puis demander son évaluation pour un environnement cible.
4. Évaluer automatiquement les règles applicables et produire un verdict justifié.
5. Calculer des recommandations concrètes indiquant comment satisfaire les critères non respectés.
6. Exiger, si la politique le prévoit, une approbation humaine avant l'autorisation.
7. Conserver l'historique des preuves, politiques, évaluations, décisions et approbations.
8. Comparer deux politiques sur les mêmes données historiques grâce à une simulation sans effet sur les décisions réelles (What-if Analysis).
9. Détecter les preuves manquantes, malformées ou incohérentes avec la version/commit/pipeline évalués.

### Limites honnêtes de la V1

- Une autorisation signifie **éligible au déploiement selon ReleaseGuard**, pas déploiement effectivement effectué. La V1 n'exécute ni déploiement ni rollback et ne bloque pas physiquement une pipeline externe sans intégration qui consulte cette décision.
- Pas de véritable scanner SAST/SCA/DAST, de génération de code ou de moteur CI/CD maison.
- Pas de prétention à une certification, à une conformité réglementaire complète ou à une sécurité absolue.
- Le MVP accepte des rapports normalisés JSON fournis par API (données de démonstration clairement identifiées, ou résultats authentiquement générés si une intégration est ajoutée). Vérifier leur cohérence n'est pas une preuve cryptographique de leur authenticité.
- Pas d'intelligence artificielle nécessaire au fonctionnement V1. Les règles et les recommandations V1 sont déterministes et explicables.
- Projet backend d'abord : API REST, OpenAPI/Swagger, scénario de démonstration Postman. Une interface graphique est hors périmètre initial ; elle pourra être ajoutée uniquement après validation du backend et accord de l'étudiant.

## 2. Acteurs et droits métier

Authentification centralisée par Keycloak et tokens JWT ; autorisation par rôles, appliquée aux opérations métier et vérifiée côté serveur (jamais seulement dans l'interface). Pour la V1, une instance correspond à une seule organisation de démonstration ; pas de gestion multi-tenant ni de droits par équipe complexes.

| Rôle | Actions autorisées |
|---|---|
| `DEVELOPER` | Consulter applications/politiques, créer releases et bundles, demander une évaluation, consulter les résultats/historiques |
| `REVIEWER` | Consulter releases et preuves, approuver/refuser une demande éligible, lancer des simulations |
| `ADMIN` | Gérer applications, environnements, tags et politiques, activer une version de politique, consulter historiques, lancer simulations |

- Tous les rôles authentifiés disposent des lectures utiles dans l'organisation de démonstration. Les droits d'écriture sont séparés ; les rôles peuvent être cumulés si Keycloak les attribue, mais cela ne permet pas de contourner la séparation des responsabilités.
- L'utilisateur qui soumet une demande ne peut pas l'approuver lui-même, même s'il possède aussi le rôle REVIEWER. Comparer l'identité stable `sub` issue d'un JWT validé, pas uniquement un nom affiché ou un identifiant fourni par le client.
- Une approbation n'annule jamais une règle bloquante : un rapport incomplet, une preuve invalide ou un critère non satisfait ne peut pas être transformé en autorisation manuelle.
- L'identité de la personne qui agit et la date UTC sont enregistrées côté serveur pour les opérations importantes ; ne jamais accepter ces champs comme preuve d'identité depuis le corps d'une requête.

## 3. Architecture imposée de la V1

### 3.1. Modules

Il doit exister au minimum les trois microservices fonctionnels suivants, chacun étant une application Spring Boot autonome avec ses propres entités, API, règles métier et base MySQL. Les trois services techniques sont obligatoires.

| Module | Type | Responsabilité | Base logique | Port local indicatif |
|---|---|---|---|---|
| `application-service` | Fonctionnel | Catalogue, environnements et politiques versionnées | `releaseguard_application` | 8081 |
| `release-service` | Fonctionnel | Releases, preuves, demandes d'évaluation, état d'autorisation et approbations | `releaseguard_release` | 8082 |
| `evaluation-service` | Fonctionnel | Moteur de règles, résultats détaillés, recommandations et simulations | `releaseguard_evaluation` | 8083 |
| `gateway-service` | Technique | Entrée API, routage dynamique et sécurité | — | 8888 |
| `discovery-service` | Technique | Enregistrement/découverte Eureka | — | 8761 |
| `config-service` | Technique | Centralisation de la configuration (profil native en local) | — | 9999 |
| Keycloak | Infrastructure IAM externe | Utilisateurs, rôles, émission de JWT | Stockage distinct de métier | 8080 |
| RabbitMQ | Infrastructure externe | Transport asynchrone des événements | — | 5672 / 15672 (gestion locale) |

Les ports sont des choix locaux indicatifs à ajuster en cas de conflit, à condition de mettre à jour la configuration centralisée et le README. Un seul serveur MySQL local peut héberger trois bases distinctes (idéalement trois comptes à privilèges limités). Ne pas partager ni consulter directement les tables d'un autre service, ni créer de clés étrangères SQL inter-bases. Les identifiants distants sont des références logiques.

```mermaid
flowchart TD
    Client[Client / Postman / Swagger] -->|OIDC| K[Keycloak]
    Client -->|HTTPS en production / HTTP local + JWT| G[Gateway]
    G -. registre .-> D[Eureka Discovery]
    C[Config Server] -. paramètres .-> G
    C -. paramètres .-> D
    C -. paramètres .-> A[Application Service]
    C -. paramètres .-> R[Release Service]
    C -. paramètres .-> E[Evaluation Service]
    G --> A
    G --> R
    G --> E
    A --> BA[(DB Application)]
    R --> BR[(DB Release)]
    E --> BE[(DB Evaluation)]
    R -->|OpenFeign : application, environnement, politique| A
    E -->|OpenFeign : politiques pour simulation| A
    R -->|EvaluationRequested| Q[RabbitMQ]
    Q --> E
    E -->|EvaluationCompleted| Q
    Q --> R
```

### 3.2. Flux nominal

1. ADMIN crée une application, ses environnements, une politique et ses règles, puis active la version de cette politique.
2. DEVELOPER enregistre une release et ses rapports. Il soumet une demande pour un environnement donné, en choisissant le bundle à évaluer.
3. `release-service` vérifie à distance l'application, l'environnement et la politique active avec OpenFeign. Il enregistre une demande `PENDING` et fige les références/snapshots nécessaires.
4. Il publie l'événement `EvaluationRequested` via RabbitMQ. Le client reçoit une réponse HTTP `202 Accepted` avec l'identifiant de demande et une possibilité de consulter son état (pas de prétendu résultat immédiat).
5. `evaluation-service` consomme l'événement, exécute le moteur de règles, sauvegarde une évaluation détaillée, puis publie `EvaluationCompleted`.
6. `release-service` reçoit le résultat et met à jour la demande : bloquée, en attente d'approbation ou autorisée selon le verdict et la politique figée.
7. Si nécessaire, un REVIEWER distinct du demandeur approuve ou refuse la demande. Les décisions sont consultables via les API.
8. Une simulation peut être lancée indépendamment sur des évaluations historiques. Elle ne déclenche aucun nouveau déploiement ni aucune modification des autorisations existantes.

## 4. Modèle métier et intégrité des données

Le modèle ci-dessous guide le diagramme de classes et les migrations SQL. Les identifiants de chaque service sont locaux (un type uniforme comme UUID ou Long doit être choisi dès l'initialisation et utilisé dans les contrats). Utiliser dates/heures UTC, enums stockés de façon lisible, `BigDecimal` pour les seuils et pourcentages. Ne pas exposer directement les entités persistantes dans les API.

### 4.1. `application-service`

| Entité | Attributs métier principaux / contraintes |
|---|---|
| `Application` | id, code unique, name, description, repositoryUrl facultative, active, createdAt |
| `Tag` | id, label unique ; classification utile (java, backend, api...), filtrage des applications |
| `DeploymentEnvironment` | id, application (relation locale), code/name unique dans une application, active |
| `PolicyVersion` | id, environment (relation locale), version monotone, status (`DRAFT`, `ACTIVE`, `ARCHIVED`), manualApprovalRequired, maxReportAgeHours facultatif, createdBy, createdAt, activatedAt |
| `PolicyRule` | id, policyVersion (relation locale), metric, operator, thresholdValue typé, identifiant/label explicite |

Relations locales : Application `1..N` DeploymentEnvironment ; DeploymentEnvironment `1..N` PolicyVersion ; PolicyVersion `1..N` PolicyRule ; Application `N..N` Tag. Les tags répondent à un besoin de classification et mettent en pratique l'association du TP2. Utiliser des relations JPA locales (`@ManyToOne`, `@OneToMany` si nécessaire et `@ManyToMany`) avec des contraintes SQL Flyway cohérentes.

Règles :

- `DEV`, `STAGING`, `PROD` sont des exemples d'environnements, non un modèle figé qui empêche d'en créer d'autres.
- Une politique possède au minimum une règle valide. L'environnement et son application doivent être actifs pour une nouvelle demande réelle.
- Une seule version ACTIVE par environnement ; les transitions d'activation sont transactionnelles et protégées contre les activations concurrentes (contrainte ou verrouillage approprié). L'ancienne version devient ARCHIVED.
- Les versions DRAFT sont modifiables ; une version publiée ou archivée, ses règles, son exigence d'approbation et ses options sont immuables. Pour les changer, créer une nouvelle version. Ne jamais supprimer une politique référencée par une demande ; l'archiver.
- Une métrique ne doit pas avoir de règles contradictoires. Pour la V1, une règle au maximum par métrique et par version suffit. Les critères sont configurables et stockés en base, pas inscrits en conditions globales Java.
- Les règles, valeurs et identifiants sont validés à la création/activation d'une politique. L'API de résolution doit pouvoir retourner l'application, l'environnement, la version active et un snapshot complet de ses règles.

### 4.2. `release-service`

| Entité | Attributs métier principaux / contraintes |
|---|---|
| `Release` | id, applicationId distant, versionLabel, commitSha, createdBy, createdAt ; unicité (applicationId, versionLabel) |
| `EvidenceBundle` | id, release locale, pipelineProvider, pipelineRunId, commitSha, source (ex. MANUAL/API), submittedAt ; ensemble figé lorsqu'utilisé |
| `EvidenceReport` | id, bundle local, reportType, rapport normalisé, pipelineRunId/commitSha déclarés, producedAt, artifactDigest facultatif |
| `ReleaseSubmission` | id, release locale, bundle local, environmentId distant, policyVersionId distant, snapshot des critères, requestedBy, requestedAt, workflowStatus, evaluationId distant, verdict résumé |
| `ApprovalDecision` | id, submission locale, reviewerSubject, decision (`APPROVE`, `REJECT`), comment, decidedAt ; une seule décision finale pour une demande |

Relations locales : Release `1..N` EvidenceBundle ; EvidenceBundle `1..N` EvidenceReport ; Release `1..N` ReleaseSubmission ; ReleaseSubmission `0..1` ApprovalDecision. Les références application/env/policy/evaluation demeurent des IDs distants et des snapshots, jamais des associations JPA entre services.

Règles :

- Une release identifie une version et un commit. Une nouvelle version soumise doit respecter l'identité de la release ; dans la V1, ne pas réutiliser un label pour un commit différent. Une nouvelle preuve pour le même commit vient dans un nouveau bundle/révision.
- Un bundle regroupe des rapports d'une même exécution de pipeline et d'un même commit. Un rapport d'un autre run ou commit ne peut pas servir à autoriser cette release. Refuser une incohérence évidente à l'entrée et revérifier lors de l'évaluation. Vérifier aussi la référence release/application, et le digest s'il est fourni de manière comparable. Une métadonnée déclarée n'est pas une signature vérifiée.
- Un seul rapport par type dans un bundle V1 ; valeurs, unités et données obligatoires doivent être validées. Les rapports et le bundle deviennent immuables dès qu'utilisés dans une demande.
- Une demande cible exactement un environnement appartenant à l'application de la release ; elle référence une version de politique précise (celle active lors de la soumission), même si celle-ci est remplacée ensuite.
- La décision concerne **une demande + un environnement + un bundle + une politique**, pas un statut global de la release. Une autorisation en DEV n'autorise pas automatiquement le déploiement en PROD.
- Toute nouvelle évaluation après correction ou changement de politique crée une nouvelle demande ; ne pas écraser la décision précédente. Empêcher la double soumission involontaire d'une même demande par une clé d'idempotence ou un mécanisme d'unicité documenté.
- Une erreur OpenFeign ou l'absence de politique active empêche la soumission valide ; ne jamais fabriquer une politique par défaut silencieuse ni retourner une autorisation de secours.

### 4.3. `evaluation-service`

| Entité | Attributs métier principaux / contraintes |
|---|---|
| `Evaluation` | id, submissionId distant unique, releaseId, applicationId, environmentId, policyVersionId, commitSha, evaluatedAt, verdict, evidenceSnapshot, policySnapshot |
| `RuleResult` | id, evaluation locale, metric, operator, expectedValue, observedValue nullable, status, reason, recommendation |
| `SimulationRun` | id, applicationId, environmentId, baselinePolicyVersionId, candidatePolicyVersionId, periodFrom/To, sampleSize, requestedBy, createdAt, compteurs de résultats |
| `SimulationItem` | id, simulation locale, historicalEvaluationId, baselineVerdict, candidateVerdict, delta/changement et motifs utiles |

Relations locales : Evaluation `1..N` RuleResult ; SimulationRun `1..N` SimulationItem. Les snapshots de preuves/politiques sont immuables et contiennent uniquement les données nécessaires à la reproductibilité, aucun token ni secret. Le moteur déterministe doit être une classe métier testable, sans dépendance HTTP, RabbitMQ ou JPA ; le service orchestre persistance et événements.

## 5. Moteur de décision : règles, preuves et recommandations

### 5.1. Métriques normalisées V1

Le format d'entrée doit permettre de représenter une preuve absente distinctement de la valeur zéro. Les valeurs numériques utilisent une précision décimale stable, les nombres de vulnérabilités/tests sont des entiers non négatifs, les pourcentages sont bornés à `[0, 100]`. Ne pas convertir `null` en `0` ou en succès.

| Métrique | Rapport attendu | Opérateurs autorisés V1 | Exemple de règle configurable |
|---|---|---|---|
| `TEST_PASS_RATE` | `UNIT_TESTS` : total et passed | `GTE` | ≥ 100 % |
| `CODE_COVERAGE` | `CODE_QUALITY` : coveragePercent | `GTE` | ≥ 85 % |
| `CRITICAL_VULNERABILITIES` | `SECURITY_SCAN` : criticalCount | `LTE` | ≤ 0 |
| `HIGH_VULNERABILITIES` | `SECURITY_SCAN` : highCount | `LTE` | ≤ 2 |
| `BUILD_SUCCESS` | `BUILD` : success booléen | `EQ` | = true |
| `DEPENDENCY_SCAN_PRESENT` | `DEPENDENCY_SCAN` : résultat valide présent | `EQ` | = true |

Les métriques sont une liste volontairement limitée pour la V1. Les seuils sont arbitraires et choisis dans l'interface/API par l'organisation ; ce ne sont pas des normes universelles. Une règle de sécurité obligatoire reste bloquante, même si une approbation est disponible.

Le taux de tests est calculé à partir de `passed/total * 100` avec une règle d'arrondi/precision documentée et testée ; `total=0`, `passed>total` ou une valeur négative rendent la mesure invalide et ne sont pas traités comme des tests réussis. Tester les limites exactes, par exemple couverture 85 % pour un seuil ≥85 %.

Le contrôle optionnel de fraîcheur `maxReportAgeHours`, lorsque configuré, compare la date du rapport avec la date de la demande d'évaluation ; un rapport requis trop ancien ne passe pas. Cette date de référence est conservée pour ne pas rendre les simulations historiques artificiellement obsolètes. Une provenance incohérente, un rapport produit après la demande ou une date impossible doit être signalé. Utiliser des timestamps UTC et une règle cohérente de validation documentée.

### 5.2. Évaluation

Pour chaque règle de la politique figée :

1. Identifier le rapport requis et vérifier format, provenance déclarée et fraîcheur applicables.
2. Extraire/calculer la métrique et comparer la valeur réelle au seuil configuré et à son opérateur.
3. Produire un `RuleResult` : `PASS`, `FAIL`, `MISSING` (preuve absente/périmée) ou `INVALID` (preuve incohérente/invalide), avec motif lisible et recommandation si nécessaire.
4. Produire un verdict global déterministe : `INVALID_EVIDENCE` si au moins une preuve requise est invalide (ou incohérence globale du bundle) ; sinon `INCOMPLETE` si une preuve requise manque ; sinon `FAIL` si au moins une règle échoue ; sinon `PASS`.
5. Persister tous les résultats et les snapshots : même lorsqu'une première règle échoue, conserver les autres résultats exploitables.

Une donnée inconnue ou un système indisponible n'est jamais interprété comme un succès. Ne pas ajouter de score IA ou de règles cachées pour changer le verdict V1.

### 5.3. Recommandations explicables

Les recommandations sont calculées, pas inventées par un LLM :

- `GTE` : si couverture réelle 72 % pour 85 % attendus, recommander une augmentation de 13 **points de pourcentage**.
- `LTE` : si 2 vulnérabilités critiques pour un seuil de 0, indiquer qu'il reste 2 constats critiques à résoudre avant la prochaine évaluation.
- `BUILD_SUCCESS` faux : corriger le build et fournir une nouvelle preuve.
- Rapport manquant ou obsolète : exécuter le contrôle concerné et importer un rapport correct.
- Rapport d'un commit/run différent : obtenir une preuve correspondant à la véritable version.

Les recommandations n'affirment pas avoir corrigé le code ni garantir l'absence de risque. Elles décrivent ce qu'il faut faire pour satisfaire la politique.

### 5.4. États du workflow et autorisation

| Situation | État de la demande |
|---|---|
| Évaluation demandée, résultat non encore traité | `PENDING` |
| Verdict `FAIL`, `INCOMPLETE` ou `INVALID_EVIDENCE` | `BLOCKED` |
| Verdict `PASS`, approbation obligatoire | `AWAITING_APPROVAL` |
| Verdict `PASS`, pas d'approbation obligatoire | `AUTHORIZED` |
| Demande en attente, approbation valide par REVIEWER | `AUTHORIZED` |
| Demande en attente, rejet par REVIEWER | `REJECTED` |
| Traitement technique impossible ou message en échec | `EVALUATION_ERROR` si connu, sinon `PENDING` explicitement visible et récupérable ; jamais `AUTHORIZED` |

Les statuts `BLOCKED`, `AUTHORIZED`, `REJECTED` sont terminaux pour la demande. Une correction exige une nouvelle demande et non un changement manuel de son verdict. L'approbation humaine ne remplace ni ne relance le moteur de règles. Interdire les transitions illégales et les approbations concurrentes/dupliquées par transaction, contrainte et contrôle de l'état. Le statut `EVALUATION_ERROR` doit avoir une stratégie de reprise documentée sans doublonner une décision.

## 6. What-if Analysis — fonctionnalité différenciante V1

L'objectif est d'estimer l'impact d'une politique avant son activation, et non de relancer une pipeline ou de modifier des décisions déjà prises.

1. REVIEWER/ADMIN sélectionne application, environnement, politique de référence (version active ou autre version choisie), politique candidate (draft/archived/active du même environnement) et période de simulation.
2. `evaluation-service` appelle `application-service` via OpenFeign pour récupérer les deux politiques et vérifier l'appartenance au même périmètre. Il conserve leurs snapshots.
3. Il sélectionne un échantillon borné d'évaluations historiques de cet environnement (maximum initial proposé : 500, avec ordre stable et limite explicite), en précisant combien ont été prises en compte et si la période a été tronquée. Aucune donnée ne signifie aucun résultat, pas 100 % de succès.
4. Pour chaque évaluation historique, rejouer **le même moteur de règles** sur le même snapshot de preuves, d'abord avec la politique de référence, puis avec la candidate. Utiliser la date historique de demande pour les règles de fraîcheur. Ne pas comparer deux échantillons différents.
5. Sauvegarder les compteurs par verdict (PASS/FAIL/INCOMPLETE/INVALID_EVIDENCE), les transitions `PASS -> non-PASS`, `non-PASS -> PASS` et les résultats par version/demande. L'évaluation technique ne constitue jamais une approbation humaine historique, même si le verdict est PASS.
6. Présenter le nombre de versions/demandes impactées, les règles les plus bloquantes et les résultats détaillés. Pour les demandes multiples d'une même release, compter explicitement les demandes historiques, pas les versions uniques, sauf si un filtre de déduplication documenté est utilisé.

Exemple de données fictives de démonstration : sur 4 demandes historiques ayant une couverture de 78 %, 82 %, 87 %, 94 % et tous les autres contrôles valides, une politique ≥80 % donne 3 PASS et 1 FAIL ; une candidate ≥90 % donne 1 PASS et 3 FAIL ; donc 2 demandes auparavant PASS deviennent FAIL. La simulation ne modifie aucune autorisation, release ou politique active. Les résultats historiques originaux restent distincts des résultats simulés.

## 7. Contrats API REST et communication synchrone

Les chemins ci-dessous sont une base de contrat fonctionnel, à maintenir cohérente dans les contrôleurs et les collections de test. Via Gateway dynamique, ils seront préfixés par le nom logique de service reconnu par Eureka (convention minuscules à configurer), par exemple `http://localhost:8888/application-service/api/applications`. L'Eureka Discovery Locator doit résoudre les instances dynamiquement ; ne pas hardcoder les adresses des services métier dans les routes.

| Service | Endpoint local proposé | Usage |
|---|---|---|
| application | `POST /api/applications` ; `GET /api/applications` ; `GET /api/applications/{id}` | Créer, paginer, consulter ; filtres par tag/code si utiles |
| application | `POST /api/applications/{id}/environments` ; `GET /api/applications/{id}/environments` | Créer et consulter les environnements |
| application | `POST /api/environments/{id}/policies` ; `GET /api/environments/{id}/policies` | Créer une version DRAFT avec ses règles, consulter l'historique |
| application | `PUT /api/policies/{id}/draft` ; `POST /api/policies/{id}/activate` | Modifier un brouillon / l'activer |
| application | `GET /api/policies/{id}` ; `GET /api/environments/{id}/active-policy` | Résoudre un snapshot DTO (utilisé aussi par Feign) |
| release | `POST /api/releases` ; `GET /api/releases` ; `GET /api/releases/{id}` | Enregistrer et consulter les releases |
| release | `POST /api/releases/{id}/evidence-bundles` | Importer un ensemble de rapports normalisés (transaction locale) |
| release | `GET /api/releases/{id}/evidence-bundles` ; `GET /api/evidence-bundles/{id}` | Vérifier les preuves |
| release | `POST /api/releases/{id}/submissions` ; `GET /api/submissions/{id}` ; `GET /api/submissions` | Demander une évaluation `202`, suivre l'état et filtrer l'historique |
| release | `POST /api/submissions/{id}/approval` | Approuver ou refuser avec commentaire, REVIEWER distinct |
| evaluation | `GET /api/evaluations` ; `GET /api/evaluations/{id}` | Historique paginé et détail des règles/recommandations |
| evaluation | `POST /api/simulations` ; `GET /api/simulations/{id}` ; `GET /api/simulations` | Créer/consulter une simulation et son historique |

Compléter les opérations utiles (update/désactivation en respectant l'immuabilité, création/affectation des tags). Ne pas ajouter de `DELETE` destructif pour des données d'audit référencées.

### Exemple de contrat normalisé (données fictives)

Exemple indicatif du JSON d'import d'un bundle, envoyé au `POST /api/releases/{id}/evidence-bundles`. Les valeurs de dates, run, commit et références sont des données de démonstration ; ils devront correspondre à une release réellement enregistrée dans l'instance. Le format exact sera documenté dans OpenAPI en cohérence avec les DTO. `submittedAt` et l'identité de l'utilisateur sont déterminés par le service, pas fournis comme faits de confiance par le client.

```json
{
  "pipelineProvider": "DEMO",
  "pipelineRunId": "demo-042",
  "commitSha": "0123456789abcdef0123456789abcdef01234567",
  "reports": [
    {"reportType":"BUILD","pipelineRunId":"demo-042","commitSha":"0123456789abcdef0123456789abcdef01234567","producedAt":"2026-12-21T10:00:00Z","data":{"success":true}},
    {"reportType":"UNIT_TESTS","pipelineRunId":"demo-042","commitSha":"0123456789abcdef0123456789abcdef01234567","producedAt":"2026-12-21T10:01:00Z","data":{"total":100,"passed":100}},
    {"reportType":"CODE_QUALITY","pipelineRunId":"demo-042","commitSha":"0123456789abcdef0123456789abcdef01234567","producedAt":"2026-12-21T10:02:00Z","data":{"coveragePercent":80}},
    {"reportType":"SECURITY_SCAN","pipelineRunId":"demo-042","commitSha":"0123456789abcdef0123456789abcdef01234567","producedAt":"2026-12-21T10:03:00Z","data":{"criticalCount":0,"highCount":1}},
    {"reportType":"DEPENDENCY_SCAN","pipelineRunId":"demo-042","commitSha":"0123456789abcdef0123456789abcdef01234567","producedAt":"2026-12-21T10:04:00Z","data":{"completed":true}}
  ]
}
```

La présence d'un rapport de dépendances n'est considérée valide que si son format est correct et son exécution déclarée terminée : `completed=false` ne satisfait pas l'exigence. L'API ne fabrique pas un rapport manquant. Pour `POST /api/releases/{id}/submissions`, le client fournit uniquement `environmentId` et `evidenceBundleId`, plus une éventuelle clé d'idempotence ; le service résout la politique active et renvoie la référence de la demande créée. Pour l'approbation, le client fournit `decision` et `comment`, jamais l'identité du reviewer.

Exemple de règle échouée renvoyée par `GET /api/evaluations/{id}` pour une politique PROD exigeant une couverture ≥85 % :

```json
{
  "metric": "CODE_COVERAGE",
  "operator": "GTE",
  "expectedValue": 85,
  "observedValue": 80,
  "status": "FAIL",
  "reason": "Couverture inferieure au seuil configure",
  "recommendation": "Augmenter la couverture d'au moins 5 points de pourcentage"
}
```

### OpenFeign obligatoire

- `release-service` -> `application-service` : vérifier application/env/politique, récupérer la politique figée lorsque l'évaluation est demandée. Sans cette validation la demande n'est pas autorisée : véritable besoin métier immédiat et communication synchrone justifiée.
- `evaluation-service` -> `application-service` : charger les deux politiques d'une simulation lors de la requête du REVIEWER/ADMIN.
- Interfaces `@FeignClient(name="application-service")`, `@EnableFeignClients` et DTO distants simples. Ne pas utiliser les repositories distants ni partager les entités JPA d'un autre module.
- Configurer des timeouts raisonnables. Retourner des erreurs compréhensibles (`503` pour indisponibilité temporaire, `404` pour ressource réellement inexistante selon le contrat). Ne pas convertir tous les échecs distants en `404` ni renvoyer un faux succès.
- Les appels Feign déclenchés par une requête utilisateur transmettent son Bearer token au service cible à partir du contexte authentifié et uniquement vers les clients internes configurés ; le consumer RabbitMQ travaille avec des snapshots et ne dépend pas d'un token utilisateur expiré.

### Conventions HTTP

`200` lecture/simulation consultée, `201` création, `202` demande d'évaluation asynchrone, `400` entrée invalide, `401` non authentifié, `403` droit insuffisant ou auto-approbation interdite, `404` ressource absente, `409` doublon/transition incompatible, `503` dépendance indisponible. Pour les actions synchrones de création de simulation, retourner `201` après traitement borné. Utiliser `ResponseEntity`, Bean Validation, erreurs structurées (message, code, détails utiles ; sans stacktrace ni secrets), Swagger/OpenAPI et documentation des réponses. Ne pas forcer `302` sur une recherche réussie.

## 8. Communication asynchrone — RabbitMQ

Réutiliser le modèle producteur/exchange/binding/queue/consommateur étudié au TP7. Le consommateur accomplit une tâche métier réelle, persiste un résultat et envoie un événement ; aucun consumer ne se limite à un message console.

| Événement | Producteur | Consommateur | Effet |
|---|---|---|---|
| `EvaluationRequested` | release-service | evaluation-service | Calculer et sauvegarder l'évaluation et les résultats des règles |
| `EvaluationCompleted` | evaluation-service | release-service | Enregistrer l'identifiant/résumé de l'évaluation et faire évoluer la demande |

Contrats proposés : exchange durable `releaseguard.events` ; routing keys `release.evaluation.requested.v1` et `release.evaluation.completed.v1` ; une queue dédiée par consommateur, binding correspondant, format JSON indépendant des classes JPA. Utiliser `RabbitTemplate`, convertisseur JSON, `@RabbitListener` et configuration des connexions externalisée. La topologie concrète et les dépendances exactes doivent être compatibles avec la version de Spring utilisée.

- Enveloppe minimale : `eventId`, `schemaVersion`, `occurredAt`, `submissionId`, `correlationId` (traçabilité), type d'événement et contenu métier.
- `EvaluationRequested` contient la référence release/app/env/policy, le commit, **les snapshots immuables** de politique (y compris approbation requise), preuves normalisées et date de soumission. Aucun token utilisateur ou credential dans le message. Pas de rapport brut volumineux ou sensible.
- `EvaluationCompleted` contient `submissionId`, `evaluationId`, `policyVersionId`, verdict et résumé daté. Le détail reste dans la base d'évaluation et est consultable par API.
- Les messages peuvent être délivrés plus d'une fois : idempotence avec identifiants stables, `Evaluation.submissionId` unique et transition de demande contrôlée. Un duplicata ne crée pas une deuxième décision ou une autre approbation ; un résultat obsolète/incohérent qui ne correspond pas à la demande est rejeté et signalé.
- Utiliser des queues durables, messages persistants, acquittement après traitement durable et traitement borné des erreurs (retry et rejet/queue d'erreur documentés). Ne pas promettre une livraison exactly-once.
- **Extension de qualité V1 proposée : outbox transactionnelle simple** côté release et evaluation : écrire la tâche de publication dans la même transaction que les données métier ; un publisher publie après commit, conserve les messages non confirmés et réessaie de façon bornée/observable. Marquer envoyé uniquement après confirmation appropriée du broker. Les consumers restent idempotents. Si l'étudiant décide de simplifier cette extension pour la remise, conserver au minimum une publication après commit avec erreur/reprise observable et documenter explicitement le risque de perte entre commit BD et envoi RabbitMQ. Ne pas implémenter de transaction distribuée fictive.

## 9. Sécurité — choix Keycloak + JWT

Choisir la stratégie du TP5/TP8, et non réimplémenter en parallèle le serveur d'authentification du TP4. Keycloak gère les utilisateurs, credentials, rôles et signature ; Spring Boot agit comme OAuth2 Resource Server. Une preuve de sécurité V1 ne doit pas se limiter à un simple `permitAll`.

- Realm proposé `releaseguard` ; rôles DEVELOPER, REVIEWER, ADMIN. Choisir un mapping explicite des rôles du JWT (realm roles ou client roles, une seule convention documentée) vers les authorities Spring, avec le convertisseur adapté MVC ou réactif selon le service.
- Préparer un client OIDC pour la connexion des utilisateurs. Pour une interface ou Postman interactif privilégier Authorization Code + PKCE lorsque disponible ; un flux de test local correspondant au cours n'est pas une stratégie de production. Une identité machine ne doit jamais être confondue avec un utilisateur capable d'approuver.
- Le rapport devra expliquer sign-up et sign-in : création de compte via Keycloak (auto-inscription si activée avec rôle DEVELOPER minimal, ou création administrative en démo, à expliquer), connexion OIDC puis access token JWT. Seul un administrateur autorisé attribue REVIEWER/ADMIN. Ne jamais exposer de route anonyme attribuant les rôles privilégiés.
- Le gateway utilise le modèle réactif Spring Cloud Gateway/WebFlux et la configuration de sécurité qui lui correspond ; les services métier MVC utilisent Spring Security Resource Server et `SecurityFilterChain` adaptés. Vérifier issuer, signature, expiration, audience lorsque configurée et mapping des autorités. Un JWT signé n'est pas une donnée chiffrée par défaut.
- Validation de l'access token au Gateway **et** protection des endpoints métier dans les services fonctionnels. Un appel direct aux ports locaux ne doit pas contourner les restrictions métier. Passerelles de production et ports infrastructure ne sont pas publics par défaut ; n'exposer que ce qui est utile en environnement de démonstration.
- `@EnableMethodSecurity` et `@PreAuthorize` sur les méthodes métier pertinentes du système MVC. Le gateway filtre/authentifie les requêtes et transmet le Bearer ; pas d'identité simplement dérivée d'un header client non signé.
- Configurer les règles stateless et la protection CSRF selon le mode Bearer (comme en cours pour les API), sans désactiver globalement les protections d'une éventuelle future authentification par cookie. Restreindre CORS aux origins nécessaires.
- Seuls les endpoints strictement nécessaires à la démo/debug/health sont exposés. Actuator ne publie pas les secrets ou toute la configuration. Swagger décrit Bearer JWT ; Postman démontre `401` (sans JWT), `403` (rôle inadéquat) et les autorisations légitimes.
- Config Server, RabbitMQ, MySQL et Keycloak en mode local sont configurés sans versionner de valeurs secrètes. Prévoir `.env.example` avec placeholders, `.gitignore`, comptes de test documentés sans secrets dans le dépôt, et instructions de configuration. Ne jamais loguer un JWT, un mot de passe, un secret, ni fournir un accès d'administration externe non protégé.

## 10. Technologies et notions du cours à réutiliser

Exigence professeur : Spring Boot **4.2.0**, architecture microservices, au minimum trois services fonctionnels ayant chacun au moins une entité, trois services techniques obligatoires, Gateway dynamique, Flyway, communication synchrone, communication RabbitMQ asynchrone, DTO et JWT. Vérifier la disponibilité de la version imposée et la compatibilité officielle de Java, Spring Cloud BOM, Springdoc, Flyway/MySQL et Spring AMQP avant l'initialisation. Si 4.2.0 n'est pas résoluble, ne pas choisir une autre version silencieusement : présenter le constat et demander validation à l'étudiant/enseignant. Choisir une version de Java supportée (JDK 21 proposé si disponible et compatible) et la documenter.

| Support / notion de classe | Application concrète ReleaseGuard |
|---|---|
| TP1 — Maven, Spring Boot, IoC, REST | Modules indépendants, starter adaptés, `pom.xml`, injection constructeur, couches Controller/Service/Repository, CRUD documenté, ResponseEntity |
| TP1 — JPA/Hibernate, MySQL, relations et derived queries | Relations locales, recherches par code/version/status, contraintes d'unicité, recherche historique et filtrage ; pas de jointure SQL entre microservices |
| TP2 — DTO et Mapper, `@ManyToMany` | DTO requête/réponse/Feign dans les services, mapper injecté ; Application/Tag, ne jamais exposer entité persistante ou relation cyclique brute |
| TP3 — Flyway | Migrations `V1__...sql`, `V2__...sql` dans chaque service métier, `ddl-auto=validate`, historique indépendant |
| TP3 — N+1 | Exemple observable : récupérer une politique avec ses règles ou une évaluation avec ses résultats ; utiliser `@EntityGraph` ou `JOIN FETCH` ciblé après mesure SQL. Paginer les listes sans fetch join de collection inadapté ; charger les détails explicitement |
| TP3 — `@Transactional` | Activation d'une politique, import d'un bundle avec ses rapports, enregistrement d'une évaluation/résultats, approbation avec contrôle d'état ; transaction locale, pas multi-base |
| TP3 — Pageable/Page/Sort | Listes d'applications, releases, demandes, évaluations et simulations ; ordre stable, taille maximale documentée, conversion Page<Entity> vers DTO |
| TP4 — Spring Security, JWT/authentication/authorization | Comprendre et réutiliser 401/403, roles/authorities, protection des endpoints, OpenAPI Bearer. Ne pas gérer soi-même passwords/signature puisque Keycloak a été retenu |
| TP5 — Keycloak, OAuth2/OIDC | Realm/client/utilisateurs/roles ; émission JWT et validation Resource Server ; mapping des rôles |
| TP6 partie 1 — microservices, Eureka, Gateway | Trois services métier et bases distinctes, Discovery, Gateway dynamique, Actuator |
| TP6 partie 2 — OpenFeign, Config Server | Résolution distante des politiques, import de configuration depuis Config Server ; références par ID/snapshots, aucun accès direct aux BD d'autrui |
| TP7 — RabbitMQ | EvaluationRequested + EvaluationCompleted, JSON, RabbitTemplate, queue/exchange/binding/listener ; résultat persisté |
| TP8 — sécurité Gateway Keycloak | Resource Server au point d'entrée ; test des tokens et rôles, complété par la protection des services métier |

Conserver le modèle du cours : package `entity`/`entities`, `repository`, `service` (interface et implémentation lorsque cela améliore la lisibilité pédagogique), `controller`, `dto`, `mapper`, `client`, `event`, `config`, `security`, `exception`. Adapter les packages aux services, pas de packages factices. Lombok est utilisable selon le TP ; éviter `@Data` sur les entités si cela provoque égalité/récursivité sur les associations. Utiliser une convention cohérente pour les noms, transactions, mappings et erreurs.

### Éléments nouveaux par rapport aux exercices de classe, dans la V1

- Domaine métier de gouvernance DevSecOps, règles configurables typées, politiques versionnées et snapshots.
- Moteur d'évaluation déterministe, recommandations exactes et prise en compte de données incomplètes/incohérentes.
- What-if Analysis sur preuves historiques, avec sauvegarde de simulation sans effet métier réel.
- Workflow d'approbation, séparation des responsabilités et audit métier, propagation du token lors des appels Feign synchrones.
- Boucle événementielle demande/résultat avec persistance, idempotence et reprise explicite ; outbox simple comme extension de fiabilité proposée.
- Tests automatisés significatifs, README reproductible, éventuellement Docker Compose pour l'infrastructure locale. Ces ajouts complètent les TP ; ne pas en faire plus au détriment de la démonstration obligatoire.

## 11. Perspectives — ne pas développer dans la V1 sans validation

| Évolution | Intention |
|---|---|
| V2 — Machine Learning / intelligence artificielle | Prédire un score de risque à partir d'historiques, incidents, caractéristiques de modifications et résultats. Nécessite des données historiques fiables, labels et évaluation du modèle. L'IA aide à la décision et explique ses facteurs ; ne contourne jamais une politique obligatoire |
| Intégration CI/CD réelle | Connecteurs GitHub Actions/GitLab/Jenkins, authentification machine, import automatique de rapports et consultation du verdict pour bloquer une étape de déploiement. Une petite preuve de concept peut être proposée après le MVP, avec validation explicite |
| Rapports réels multi-outils | Adaptateurs JUnit/JaCoCo, SonarQube, scanners de dépendances/conteneurs ; normalisation et authentification des sources, preuves signées et provenance vérifiée |
| Déploiements et observabilité | Déclenchement réel, suivi post-déploiement, signaux de santé et rollback contrôlé |
| Interface utilisateur | Tableau de bord release, édition visuelle des politiques, visualisation des simulations, workflow d'approbation interactif |
| Gouvernance avancée | Multi-tenant, politiques par équipes, exceptions limitées et auditées, approbations multiples, règles complexes, intégration de référentiels de conformité |
| Industrialisation | Outbox robuste si version simplifiée, orchestration Kubernetes, résilience avancée, télémétrie distribuée, stockage de preuves à grande échelle, audit inviolable |

La V1 doit être indépendante de ces perspectives et fonctionner entièrement sans modèle IA, licence d'un outil tiers, cluster Kubernetes ni service payant. Pas de fausse IA simulant une décision sans modèle ; pas de fonctionnalité présentée comme développée alors qu'elle est seulement en perspective.

## 12. Reproductibilité et organisation du dépôt

Structure proposée (garder les fichiers existants, créer uniquement selon la phase autorisée) :

```text
projet-JEE/
  AGENTS.md
  RELEASEGUARD_SPECIFICATION.md
  Synthese_JEE_Spring_Boot_Microservices.md
  README.md
  pom.xml
  application-service/
  release-service/
  evaluation-service/
  config-service/
  discovery-service/
  gateway-service/
  docker-compose.yml           # si choisi pour infrastructure locale
  .env.example
  .gitignore
  docs/                         # diagrammes, collection Postman, exemples et rapport
```

- Chaque service fonctionnel est démarrable séparément, a ses migrations sous `src/main/resources/db/migration` et ses tests propres. Maven multi-modules possible pour simplifier le build ; ne pas imposer une bibliothèque partagée contenant les entités.
- Dans Config Server, prévoir une configuration par nom de service ; les autres services utilisent Config Client/import avec leur `spring.application.name`. Config Server démarre sans dépendance circulaire vers lui-même. Ne pas mettre le vrai secret de connexion dans ses fichiers versionnés.
- Ordre de lancement documenté : MySQL et RabbitMQ, Keycloak, Config Service, Discovery Service, services fonctionnels et Gateway (les dépendances techniques doivent être joignables ; ajouter des health checks si Docker Compose est choisi). Le Gateway peut être démarré avant ou après les services métier ; vérifier leur enregistrement Eureka avant la démonstration.
- Démarrer le broker via Docker comme au cours ; un compose simple pour l'infrastructure est recommandé pour des ports et volumes reproductibles. En cas d'utilisation de Docker, ne pas appliquer des suppressions de volumes destructives sans confirmation de l'étudiant.
- README : versions vérifiées et prérequis, démarrage, configuration locale, utilisateurs/rôles de test, liens OpenAPI, accès Gateway, scénarios de démonstration, limites et perspectives. Donner des exemples de vraies requêtes avec placeholders et sans secrets.

## 13. Plan de réalisation et critères de passage

Chaque phase nécessite un résultat observable, sans déclarer réalisée la phase suivante automatiquement. Les tests doivent être maintenus lors des évolutions.

| Phase | Travail | Critère de passage |
|---|---|---|
| 0 — Initialisation | Vérifier versions officielles, créer structure et README initial, décider des identifiants | Dépendances réellement résolues et build minimal ; aucune substitution non autorisée |
| 1 — Catalogue/politiques | `application-service`, migrations, entités, tags, DTO, règles, activation versionnée | API fonctionnelle ; contraintes, relations, pagination, activation et immuabilité testées |
| 2 — Releases/preuves | `release-service`, migrations, import validé, recherche, demandes et état | Une release et ses preuves sont persistées, relations cohérentes ; pas d'autorisation fictive |
| 3 — Infrastructure Spring Cloud | Config, Discovery, Gateway, OpenFeign | Services enregistrés, appels via noms logiques, routage dynamique, résolution distante et erreur d'indisponibilité démontrées |
| 4 — Évaluation asynchrone | `evaluation-service`, moteur, RabbitMQ et retour de résultat | Requête `202`, événement consommé, résultats persistés, état final réel, duplicata sans double effet |
| 5 — Sécurité | Keycloak, Gateway et Resource Servers, rôles et approbations | Tests 401/403, JWT valide, rôles distincts, auto-approbation interdite ; appel direct ne contourne pas la sécurité |
| 6 — Simulation et recommandations | Rejouer historique avec deux politiques, calculer deltas, stocker simulation | Comparaison exacte sur le même jeu de preuves, aucune mutation de l'historique ou autorisation |
| 7 — Qualité et démonstration | Optimisation N+1 justifiée, tests, collection Postman, README, diagrammes | Exécution reproductible, démonstration complète selon critères ci-dessous |
| 8 — Livrables | Rapport PDF final, préparation du lien public GitHub | Vérifier contenu et fonctionnalité ; dépôt/push uniquement avec validation de l'étudiant |

## 14. Critères d'acceptation et scénario de soutenance

Scénario fictif reproductible : application `inventory-api`, environnements DEV/STAGING/PROD. Créer via API des politiques contenant tests 100 %, build réussi, zéro vulnérabilité critique, rapport dépendances présent et couvertures DEV ≥60 %, STAGING ≥70 %, PROD ≥85 % ; approbation requise uniquement pour PROD. Ces chiffres illustrent un jeu de démonstration, ils ne sont pas des valeurs imposées ou universelles.

- [ ] ADMIN crée/modifie un brouillon et l'active ; l'ancienne version devient archivée et reste consultable. DEVELOPER ne peut ni changer ni activer une politique.
- [ ] Un même jeu de rapports valides, taux tests 100 %, couverture 80 %, zéro critique, build réussi et rapport dépendances valide donne `AUTHORIZED` pour DEV et STAGING, `BLOCKED` pour PROD avec recommandation de +5 points. Chaque environnement est évalué séparément.
- [ ] Une nouvelle release ou un nouveau bundle cohérent avec couverture 90 % donne PASS pour PROD et `AWAITING_APPROVAL`. Le demandeur ne peut pas s'approuver. Un REVIEWER distinct approuve ; passage `AUTHORIZED` (aucun déploiement fictif). Un autre cas démontre un refus humain avec commentaire.
- [ ] Un rapport manquant génère `INCOMPLETE`, un rapport de commit différent est refusé à l'import ou détecté `INVALID_EVIDENCE`. Une preuve périmée est bloquante si la politique le prévoit. Une règle échouée ne peut pas être forcée par une approbation.
- [ ] Une politique révisée PROD ≥90 % peut être testée en simulation sur les évaluations historiques ; résultats avant/après corrects, compteurs et transitions explicables, décisions réelles inchangées.
- [ ] Une demande d'évaluation passe par OpenFeign et RabbitMQ ; prouver le registre Eureka, la route dynamique, les queues/exchanges et la création réelle des lignes d'évaluation/décision. Le consumer ne se limite pas à la console.
- [ ] Rejouer un même événement ne crée pas deux évaluations ou autorisations. Indisponibilité de `application-service` ou du broker gérée sans fabriquer un verdict positif. Redémarrage et migrations reproductibles.
- [ ] Démontrer JWT absent (`401`), rôle insuffisant (`403`), authentification et rôle approprié, et pas d'exposition des secrets. Les tests ne doivent pas dépendre de passwords versionnés.
- [ ] Démontrer pagination/DTO et une optimisation N+1 réelle en comparant les requêtes SQL avant/après sur un cas reproductible, ainsi que l'atomicité locale d'au moins une opération multi-écriture.
- [ ] Vérifier au minimum tests unitaires du moteur (seuil égal, juste inférieur/supérieur, preuve absente/invalide, build booléen, zéro test, provenance, recommandations, comparaison simulation), tests métier état et rôles, tests repositories/migrations sur MySQL ou environnement équivalent documenté et tests d'intégration de la communication via l'infrastructure locale. Distinguer tests exécutés, non exécutés et étapes manuelles.

## 15. Rendu académique et contrôle final

Le professeur exige : travail individuel, source complète dans un dépôt GitHub public, rapport technique PDF et fichier texte avec le lien du dépôt remis sur Classroom (ne pas uploader directement le code). Tous les concepts du module doivent être démontrables. Le sujet ne relève d'aucune des familles à éviter (bibliothèque, événements, rendez-vous médicaux, banque, finances personnelles, sport, stages, location, hôtel, e-commerce, e-learning).

- Date de remise indiquée : jeudi 31 décembre 2026 avant 23h59. Soutenance groupe C : vendredi 8 janvier 2027 (A/B : 6 janvier). Aucune modification du code après dépôt selon les recommandations ; suivre les instructions effectives du professeur. Vérifier le calendrier et le groupe avant la remise.
- Barème : démonstration fonctionnelle 10/20 ; rapport 6/20 ; source 4/20 (la note de source dépend d'une démonstration fonctionnelle). Priorité à un backend complet et compréhensible, non à des perspectives inachevées.
- Rapport : page de garde, problématique/objectifs, diagramme de classes (au moins trois entités métier, agrégats par service et associations locales), architecture globale, communication synchrone et justification OpenFeign, communication asynchrone (producteurs/consommateurs et traitement réel, RabbitMQ), stratégie JWT/Keycloak et rôles/sign-up/sign-in, scénarios et preuves de fonctionnement, limites/perspectives. Montrer les parties réalisées et ne pas prétendre avoir mis en œuvre les perspectives IA.
- Avant toute remise : relire la synthèse du cours, comparer le code et le rapport à toutes les exigences, vérifier la reproductibilité et que le dépôt ne contient aucune donnée sensible.

**Règle finale :** construire d'abord la V1 définie ici. Si une amélioration empiète sur les perspectives ou entraîne une architecture nettement plus complexe, la soumettre à l'étudiant au lieu de l'ajouter silencieusement.
