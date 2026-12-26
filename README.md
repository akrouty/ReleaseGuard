# ReleaseGuard

Console de gouvernance des releases DevSecOps. Le projet comprend un backend Spring Cloud et une console Angular. Les politiques, preuves et décisions sont persistées dans MySQL. Les évaluations utilisent RabbitMQ et les identités proviennent de Keycloak.

## Démarrage local sous Windows

Depuis la racine du dépôt

~~~powershell
.\start-releaseguard.ps1
~~~

Le script charge le fichier local `.env`, construit le backend Maven et démarre les composants manquants. Ouvrir http://localhost:4200. Le Gateway écoute sur le port 8888 et Keycloak sur 8080.

Pour réutiliser les archives Maven déjà construites

~~~powershell
.\start-releaseguard.ps1 -SkipBuild
.\start-releaseguard.ps1 -StopApp
~~~

`-StopApp` arrête uniquement les processus applicatifs démarrés par le script. Les infrastructures restent en fonctionnement. Les journaux et identifiants des processus sont conservés dans `.releaseguard-run/`, ignoré par Git.

Le script réutilise MySQL si le port local 3306 écoute déjà. Sinon, il tente de démarrer le service Windows `MySQL-Restored`. Si Windows refuse l’accès au service, il peut lancer le même exécutable et le même fichier de configuration en mode console après vérification de leur correspondance avec le service arrêté. Si la configuration diffère, démarrer le service avec les droits appropriés. Les paramètres `-MySqlService`, `-MySqlExe`, `-MySqlConfig` et `-KeycloakHome` permettent de préciser les installations existantes. Ne pas lancer deux serveurs sur le même répertoire de données.

## Configuration et prérequis

Utiliser Java 21, Maven 3.9, Node.js compatible avec Angular 21, MySQL 8, RabbitMQ avec Erlang compatible et Keycloak. Les installations locales existantes sont réutilisées. RabbitMQ natif est démarré par `backend/scripts/start-rabbitmq-windows.ps1`.

Copier `.env.example` vers `.env` si le fichier local n’existe pas, puis renseigner les connexions aux trois bases distinctes et au vhost RabbitMQ. Ne jamais publier les identifiants. Flyway applique les migrations au démarrage. Le realm Keycloak `releaseguard` doit contenir les rôles ADMIN, DEVELOPER et REVIEWER et le client public `releaseguard-web` avec PKCE S256. Le script peut configurer ce client si les variables administrateur Keycloak sont renseignées localement. Les paramètres Keycloak du navigateur ciblent localhost.

## Organisation

- `backend/` contient les six services Spring Boot et leurs contrats partagés.
- `frontend/` contient la console Angular des phases F1 à F4.
- `postman/` contient la collection et l’environnement local sans identifiants.
- `docs/architecture.md` décrit les services et communications.
- Les spécifications restent à la racine. `rapport/` reste réservé.

## Console et API

La console propose le catalogue, les politiques versionnées, les releases, l’import de preuves, le suivi des évaluations et les décisions de revue. Le tableau de bord et les simulations What-if utilisent les API du Gateway. ADMIN et REVIEWER peuvent créer une simulation, les trois rôles peuvent consulter les résultats. Les simulations ne modifient pas les décisions historiques.

Les services contrôlent les rôles et le JWT. DEVELOPER soumet les demandes et un REVIEWER distinct traite les demandes éligibles. Une autorisation ne déclenche aucun déploiement. Voir le [guide frontend](frontend/README.md) et la [spécification frontend](FRONTEND_SPECIFICATION.md).

## Vérification du démarrage Windows

Le démarrage avec `-SkipBuild` a réutilisé les archives et dépendances existantes. Les six services Spring, Keycloak et la console ont répondu en HTTP 200. Le Gateway a répondu 401 à une requête sans jeton. RabbitMQ était déjà disponible.

Le service Windows `MySQL-Restored` a refusé le démarrage direct faute de droits pour le compte courant. Après arrêt propre de MySQL, le script a démarré le même exécutable avec le fichier de configuration enregistré pour ce service, en mode console. Les trois historiques Flyway étaient présents. Les nombres de lignes des 20 tables des trois bases sont restés identiques avant et après le redémarrage. Aucun service n’a été réinstallé.

## Construction et vérifications

~~~powershell
mvn -f backend/pom.xml clean verify
Set-Location frontend
npm ci
npm run build
npm test
npm run test:e2e
Set-Location ..
~~~

`npm ci` prépare les dépendances du frontend lors d’une nouvelle installation. Les tests Edge nécessitent les services réels et les comptes temporaires décrits dans le guide frontend. Utiliser des bases et un vhost isolés pour les scénarios qui créent des données. Les tests Maven de persistance existants utilisent H2, les validations MySQL et RabbitMQ réelles sont distinctes.

Les interfaces Swagger sont disponibles sur les ports 8081, 8082 et 8083 à `/swagger-ui/index.html`. Utiliser Authorize avec un jeton Keycloak. Importer `postman/ReleaseGuard.postman_collection.json` et `postman/ReleaseGuard.local.postman_environment.json` dans Postman et renseigner les comptes localement. Voir [la validation technique](docs/phase7-validation.md).

## Évaluation

Créer une application, un environnement et une politique, puis activer celle-ci. Créer une release, importer un bundle de preuves et soumettre la demande. Le service release obtient la politique par OpenFeign et publie la demande via une outbox transactionnelle. RabbitMQ transmet la demande au service d’évaluation, qui conserve la décision et publie le résultat. Le service release met à jour la soumission de manière idempotente.

Un résultat PASS mène à AWAITING_APPROVAL si une approbation est requise, sinon à AUTHORIZED. FAIL, INCOMPLETE et INVALID_EVIDENCE mènent à BLOCKED. AUTHORIZED ne déclenche aucun déploiement. Les rapports doivent correspondre au commit et au pipeline. Les seuils sont configurés par politique. Les règles booléennes utilisent EQ avec le seuil numérique 1 et les rapports utilisent de vrais booléens JSON. Le taux de tests est tronqué à huit décimales.

Les messages sont persistants, avec confirmation du broker et tentatives limitées. Une panne peut entraîner une livraison répétée. Les consommateurs détectent les doublons. Les messages non traités après les tentatives du consommateur sont dirigés vers les files mortes. Après correction de la cause, une entrée d’outbox en échec peut être relancée par `POST /api/outbox/{id}/retry` sur le service concerné. Les anciennes soumissions créées avant cette phase ne sont pas automatiquement réémises.

La phase 5 active les identités JWT et les approbations. Ne pas exposer les services de développement sur un réseau public.

## Vérifications

Les tests unitaires ciblent notamment le moteur et les transitions de soumission. Pour exercer les services démarrés avec MySQL et RabbitMQ réels, lancer la commande suivante. Elle crée des données de démonstration conservées dans les bases.

~~~powershell
python backend/scripts/verify-phase4.py
~~~

La validation locale de la phase 4 a utilisé MySQL 8.0.46 et RabbitMQ 3.12.1. Des bases et un vhost temporaires ont permis de vérifier Flyway, les parcours PASS, FAIL et INCOMPLETE via Gateway, la répétition d’un événement et les outbox envoyées. Un relais TCP local a été utilisé pour joindre RabbitMQ depuis Windows vers WSL. Six tests unitaires ciblés et la construction Maven ont réussi. Les entrées booléennes invalides ont également été rejetées par HTTP.

## Validation MySQL des phases 0 à 3

Une validation locale a utilisé MySQL 8.0.46 et les paramètres de `.env` chargés dans l’environnement. Flyway a appliqué V1 dans les deux bases. Le catalogue contenait 7 tables et les releases 5, historiques Flyway inclus. Le scénario Gateway a créé une application, un environnement, une politique, une release et un bundle. La modification d’une politique active a retourné 409. La soumission via OpenFeign a retourné 202 avec l’état PENDING. Après redémarrage des services métier, les données et la politique active ont été retrouvées.

Le dernier `mvn -f backend/pom.xml clean verify` a réussi avec 9 tests, sans échec ni erreur. Les tests de persistance Maven existants utilisent H2. Les parcours de phase 4 décrits ci-dessus ont été vérifiés séparément sur MySQL et RabbitMQ réels. Deux répétitions ont laissé une demande en attente lors de délais de connexion au broker entre Windows et WSL. Les essais initiaux ont laissé des enregistrements de démonstration préfixés `phase4-` dans les bases configurées.
### Anciennes validations Windows–WSL

Les essais historiques ont utilisé RabbitMQ sous WSL et un relais TCP local. Deux exécutions consécutives ont réussi après stabilisation de la connexion. La configuration actuelle utilise RabbitMQ natif sous Windows.

## Sécurité de la phase 5

Keycloak fournit le realm `releaseguard`, les rôles de realm DEVELOPER, REVIEWER et ADMIN, et le client local `releaseguard-cli`. Le jeton doit être signé par l’issuer configuré et porter l’audience `releaseguard-api`. Le Gateway et chaque service métier vérifient les droits. OpenFeign transmet le jeton de la requête courante au catalogue.

Le démarrage local utilise l’installation Windows de Keycloak décrite plus haut. Le mode développement et le flux de mot de passe du client CLI sont réservés aux tests locaux. Attribuer les rôles dans le realm et conserver les identifiants hors de Git. `KEYCLOAK_ISSUER_URI` doit correspondre à l’issuer accessible aux services.

Les lectures sont accessibles aux trois rôles. ADMIN gère le catalogue, les politiques et les reprises d’outbox. DEVELOPER crée les releases, preuves et demandes. REVIEWER traite les demandes éligibles.

Pour une demande en attente avec verdict PASS, envoyer `POST /release-service/api/submissions/{id}/approval` au Gateway avec un JWT REVIEWER distinct du demandeur. Le corps contient `{"decision":"APPROVE","comment":"Vérifié"}` ou `{"decision":"REJECT","comment":"Motif"}`. La décision et son auteur sont persistés avec leur date UTC. Les demandes anciennes sans identité vérifiable ne sont pas approuvables.

Le script `backend/scripts/verify-phase5.py` crée puis supprime des utilisateurs temporaires dans Keycloak. Il conserve les données métier de démonstration. Définir `KC_ADMIN_USERNAME`, `KC_ADMIN_PASSWORD`, et au besoin `KC_URL`, `GATEWAY_URL`, `APPLICATION_URL`, `RELEASE_URL` et `EVALUATION_URL` avant de le lancer sur la pile locale.

~~~powershell
python backend/scripts/verify-phase5.py
~~~


### Vérification de la sécurité

Les tests d’intégration locaux ont réussi avec MySQL 8.0.46, RabbitMQ 3.12.1 et un émetteur OIDC de test signant les JWT en RSA. Ils ont vérifié les réponses 401/403, les rôles, les accès directs, l’audience, l’issuer, la propagation Feign et les transitions d’approbation. Deux approbations ont été enregistrées en base et Flyway a appliqué V1 à V3 sur la base release.

Une validation ultérieure a utilisé l’installation Windows Keycloak 26.4.7. Le realm du dépôt a été importé au démarrage dans une base MySQL temporaire distincte. Le script `backend/scripts/verify-phase5.py` a réussi avec Keycloak, MySQL 8.0.46 et RabbitMQ 3.12.1 réels.

Les réponses 401 et 403, les trois rôles, les accès directs, la reprise Outbox réservée à ADMIN, la propagation JWT par OpenFeign, l’interdiction d’auto-approbation, l’approbation, le refus et le blocage ont été vérifiés. Deux lignes d’approbation ont été persistées. Flyway release V1 à V3 a réussi et les deux outbox ont chacune envoyé trois événements. Les bases et le vhost temporaires ont été supprimés après le test.

Le script historique de phase 4 requiert désormais `ADMIN_ACCESS_TOKEN` et `DEVELOPER_ACCESS_TOKEN` dans l’environnement.

## Phase 6 — Simulations What-if

Le service d’évaluation rejoue les preuves des demandes historiques avec le moteur déterministe. Les deux politiques sont chargées par OpenFeign avec le JWT de l’utilisateur. Elles doivent appartenir à l’environnement de l’application choisie. Les versions ACTIVE, DRAFT et ARCHIVED sont admises en simulation. Les évaluations réelles exigent toujours une version ACTIVE.

REVIEWER et ADMIN peuvent créer une simulation, via le Gateway ou directement sur le service. Les trois rôles peuvent consulter les résultats. La simulation conserve les snapshots des politiques, les résultats et recommandations par demande, les compteurs de verdicts, les transitions et les règles bloquantes. Elle utilise la date de demande historique pour la fraîcheur des preuves. Elle ne modifie aucune décision, approbation, politique ou autorisation et ne publie aucun événement.

### API

Via le Gateway, envoyer un JWT approprié à `/evaluation-service/api/simulations`. Le POST retourne 201 après traitement. Exemple de corps, avec des identifiants existants à adapter.

~~~json
{
  "applicationId": 1,
  "environmentId": 1,
  "baselinePolicyVersionId": 1,
  "candidatePolicyVersionId": 2,
  "periodFrom": "2026-01-01T00:00:00Z",
  "periodTo": "2026-02-01T00:00:00Z",
  "limit": 500
}
~~~

La période inclut `periodFrom` et exclut `periodTo`. Les évaluations sont sélectionnées par date de demande décroissante, puis identifiant décroissant. La limite vaut 500 par défaut et doit être comprise entre 1 et 500. `matchingCount` indique le total sur la période, `sampleSize` le nombre rejoué et `truncated` indique une sélection partielle. Les compteurs portent sur les demandes, y compris plusieurs demandes d’une même release. Les compteurs de releases distinctes et impactées sont fournis séparément. Un échantillon vide produit des compteurs nuls.

- GET `/evaluation-service/api/simulations?page=0&size=20` liste les simulations.
- GET `/evaluation-service/api/simulations/{id}` restitue les snapshots et statistiques.
- GET `/evaluation-service/api/simulations/{id}/items?page=0&size=20` restitue les résultats détaillés, verdicts historiques et simulés et recommandations.

La taille des pages de consultation est plafonnée à 100. Flyway V4 crée les tables `simulation_runs` et `simulation_items` ainsi que l’index de sélection historique dans la base d’évaluation.

Le script `backend/scripts/verify-phase6.py` exerce le parcours sur les services démarrés avec Keycloak, MySQL et RabbitMQ. Il crée et supprime des utilisateurs Keycloak temporaires et conserve les données métier de démonstration préfixées `rg6-`. Configurer `KC_ADMIN_USERNAME`, `KC_ADMIN_PASSWORD` et, si nécessaire, `KC_URL`, `GATEWAY_URL`, `APPLICATION_URL`, `RELEASE_URL`, `EVALUATION_URL` dans l’environnement.

~~~powershell
python backend/scripts/verify-phase6.py
~~~
### Validation de la phase 6

`mvn -f backend/pom.xml clean verify` a réussi avec 17 tests, sans échec ni erreur. Les tests de persistance Maven existants utilisent H2. La validation d’intégration séparée a utilisé Keycloak Windows 26.4.7, MySQL 8.0.46 et RabbitMQ 3.12.1 réels, avec le realm du dépôt importé et un relais TCP local vers RabbitMQ sous WSL.

Flyway a appliqué V1 à V4 dans la base d’évaluation MySQL. Le scénario a comparé quatre demandes d’une même release avec les seuils 80 et 90. Il a obtenu 3 PASS / 1 FAIL puis 1 PASS / 3 FAIL, avec deux transitions PASS vers non-PASS. Les recommandations, la pagination, la limite de deux demandes et la période vide ont été vérifiées. Les réponses 401, 403 et 400 ainsi que le contrôle du périmètre ont été vérifiés.

Les quatre évaluations et leurs soumissions, dont une autorisée, sont restées inchangées. La politique active et le snapshot de simulation après modification du brouillon ont été vérifiés. MySQL contenait trois simulations, six résultats détaillés et quatre évaluations historiques. Les outbox release et evaluation contenaient chacune quatre messages, sans message supplémentaire pour les simulations. Les bases, le vhost et les utilisateurs de test temporaires ont été supprimés après l’essai.
## Phase 7 — Qualité et démonstration

Les [diagrammes d’architecture](docs/architecture.md) décrivent les services, les relations locales et le parcours asynchrone. La [validation de la phase 7](docs/phase7-validation.md) rassemble les contrôles et leurs résultats.

### RabbitMQ natif sous Windows

L’installation locale utilise RabbitMQ 4.4.2 et Erlang/OTP 27.3.4.9 64 bits. Cette combinaison figure dans la [matrice officielle](https://www.rabbitmq.com/docs/which-erlang). Le [guide Windows](https://www.rabbitmq.com/docs/install-windows-manual) décrit le démarrage en application. Aucun WSL n’est nécessaire.

Les archives officielles sont extraites sous `%LOCALAPPDATA%\Programs\ReleaseGuard-RabbitMQ`. Le nœud écoute uniquement sur `127.0.0.1:5672`. Ses données et sa configuration restent dans `node-data` sous ce dossier. Pour démarrer le nœud dans un terminal PowerShell dédié depuis la racine du dépôt

~~~powershell
.\backend\scripts\start-rabbitmq-windows.ps1
~~~

Les paramètres `RABBIT_HOST`, `RABBIT_PORT`, `RABBIT_USERNAME`, `RABBIT_PASSWORD` et `RABBIT_VHOST` sont chargés depuis l’environnement du processus. Pour la configuration locale, renseigner ces valeurs dans le fichier ignoré `.env` puis les charger dans les terminaux des services. Ne pas publier ce fichier. Le compte doit disposer des permissions sur le vhost choisi. Les anciennes indications WSL plus haut correspondent aux validations historiques.

### Swagger et Postman

Les interfaces Swagger locales sont disponibles sur `http://localhost:8081/swagger-ui/index.html`, `http://localhost:8082/swagger-ui/index.html` et `http://localhost:8083/swagger-ui/index.html`. Utiliser **Authorize** avec un access token Keycloak. Les API métier restent protégées.

Importer dans Postman Desktop `postman/ReleaseGuard.postman_collection.json` et `postman/ReleaseGuard.local.postman_environment.json`. Sélectionner l’environnement local et renseigner les trois comptes Keycloak distincts ADMIN, DEVELOPER et REVIEWER. Exécuter les dossiers dans l’ordre avec Collection Runner. Les jetons sont obtenus par le client local `releaseguard-cli`. Le scénario crée des données de démonstration. Garder les mots de passe et jetons hors des exports partagés. Le flux de mot de passe est réservé à la démonstration locale.

La liste paginée des applications charge les tags de la page en une requête ciblée. Le test `CatalogQualityTest` compare le chargement différé initial au chargement optimisé et vérifie aussi le rollback d’une modification de brouillon.

~~~powershell
mvn -f backend/pom.xml clean verify
~~~
