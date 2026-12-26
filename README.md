# ReleaseGuard

## Démarrage local en une commande

La console Angular couvre les phases frontend F1 à F3, dont le catalogue, les releases, les preuves et les décisions. Voir [le guide frontend](frontend/README.md) pour les parcours et les tests. Les simulations graphiques restent réservées à F4.

Depuis la racine sous Windows

~~~powershell
.\start-releaseguard.ps1
~~~

Le script charge .env dans les processus lancés, réutilise les services déjà à l’écoute et démarre les installations locales MySQL, RabbitMQ et Keycloak si nécessaire. Il construit les services Maven et lance Angular sur http://localhost:4200. Les journaux et identifiants de processus sont conservés dans .releaseguard-run/, ignoré par Git.

~~~powershell
.\start-releaseguard.ps1 -SkipBuild
.\start-releaseguard.ps1 -StopApp
~~~

L’option -StopApp arrête uniquement les processus applicatifs lancés par le script. Les infrastructures restent en fonctionnement. Les paramètres -MySqlExe, -MySqlConfig et -KeycloakHome permettent de préciser les installations existantes. Le client Keycloak releaseguard-web doit être présent dans le realm. Si nécessaire, renseigner KC_ADMIN_USERNAME et KC_ADMIN_PASSWORD dans .env pour que le script puisse le créer. Les variables KC_BOOTSTRAP_ADMIN_USERNAME et KC_BOOTSTRAP_ADMIN_PASSWORD servent aussi de valeurs de repli.

Le socle de la console Angular est décrit dans [frontend/README.md](frontend/README.md). Les quatre phases prévues figurent dans [FRONTEND_SPECIFICATION.md](FRONTEND_SPECIFICATION.md).

Backend de gouvernance des releases. Les phases 0 Ã  4 couvrent le catalogue, les politiques, les preuves, les services techniques et lâ€™Ã©valuation asynchrone.

## Structure

- `backend/` contient le rÃ©acteur Maven, les six services Spring Boot et les contrats dâ€™Ã©vÃ©nements partagÃ©s.
- `frontend/` contient la console Angular des phases frontend 1 et 2. `rapport/` reste réservé.
- Les documents de rÃ©fÃ©rence restent Ã  la racine.

## PrÃ©requis et configuration

Utiliser un JDK compatible Java 21, Maven 3.9, MySQL 8 et RabbitMQ. Le projet cible Java 21 avec Spring Boot 4.2.0 et Spring Cloud 2026.0.0.

CrÃ©er trois bases distinctes, `releaseguard_application`, `releaseguard_release` et `releaseguard_evaluation`. Flyway applique les migrations au dÃ©marrage. CrÃ©er un utilisateur RabbitMQ autorisÃ© sur le vhost choisi. Renseigner les variables de `.env.example` dans chaque terminal avant le lancement. Les fichiers `.env` ne sont pas chargÃ©s automatiquement. Garder les valeurs rÃ©elles hors de Git.

Le catalogue conserve son nom Eureka `application-service` et charge la configuration distante `catalog-service`, car Spring Cloud rÃ©serve le prÃ©fixe `application-`.

## Construction et dÃ©marrage

Depuis la racine, installer les modules et exÃ©cuter les tests Maven.

~~~powershell
mvn -f backend/pom.xml clean install
~~~

DÃ©marrer chaque service dans un terminal sÃ©parÃ©, dans cet ordre.

~~~powershell
mvn -f backend/config-service/pom.xml spring-boot:run
mvn -f backend/discovery-service/pom.xml spring-boot:run
mvn -f backend/application-service/pom.xml spring-boot:run
mvn -f backend/evaluation-service/pom.xml spring-boot:run
mvn -f backend/release-service/pom.xml spring-boot:run
mvn -f backend/gateway-service/pom.xml spring-boot:run
~~~

Config Ã©coute sur 9999, Eureka sur 8761, Gateway sur 8888. Les services mÃ©tier Ã©coutent sur 8081, 8082 et 8083. Via Gateway, utiliser par exemple `/application-service/api/applications`, `/release-service/api/submissions/{id}` et `/evaluation-service/api/evaluations/{id}`. Le registre Eureka peut prendre quelques instants Ã  se rafraÃ®chir.

## Ã‰valuation

CrÃ©er une application, un environnement et une politique, puis activer celle-ci. CrÃ©er une release, importer un bundle de preuves et soumettre la demande. Le service release obtient la politique par OpenFeign et publie la demande via une outbox transactionnelle. RabbitMQ transmet la demande au service dâ€™Ã©valuation, qui conserve la dÃ©cision et publie le rÃ©sultat. Le service release met Ã  jour la soumission de maniÃ¨re idempotente.

Un rÃ©sultat PASS mÃ¨ne Ã  AWAITING_APPROVAL si une approbation est requise, sinon Ã  AUTHORIZED. FAIL, INCOMPLETE et INVALID_EVIDENCE mÃ¨nent Ã  BLOCKED. AUTHORIZED ne dÃ©clenche aucun dÃ©ploiement. Les rapports doivent correspondre au commit et au pipeline. Les seuils sont configurÃ©s par politique. Les rÃ¨gles boolÃ©ennes utilisent EQ avec le seuil numÃ©rique 1 et les rapports utilisent de vrais boolÃ©ens JSON. Le taux de tests est tronquÃ© Ã  huit dÃ©cimales.

Les messages sont persistants, avec confirmation du broker et tentatives limitÃ©es. Une panne peut entraÃ®ner une livraison rÃ©pÃ©tÃ©e. Les consommateurs dÃ©tectent les doublons. Les messages non traitÃ©s aprÃ¨s les tentatives du consommateur sont dirigÃ©s vers les files mortes. AprÃ¨s correction de la cause, une entrÃ©e dâ€™outbox en Ã©chec peut Ãªtre relancÃ©e par `POST /api/outbox/{id}/retry` sur le service concernÃ©. Les anciennes soumissions crÃ©Ã©es avant cette phase ne sont pas automatiquement rÃ©Ã©mises.

La phase 5 active les identitÃ©s JWT et les approbations. Ne pas exposer les services de dÃ©veloppement sur un rÃ©seau public.

## VÃ©rifications

Les tests unitaires ciblent notamment le moteur et les transitions de soumission. Pour exercer les services dÃ©marrÃ©s avec MySQL et RabbitMQ rÃ©els, lancer la commande suivante. Elle crÃ©e des donnÃ©es de dÃ©monstration conservÃ©es dans les bases.

~~~powershell
python backend/scripts/verify-phase4.py
~~~

La validation locale de la phase 4 a utilisÃ© MySQL 8.0.46 et RabbitMQ 3.12.1. Des bases et un vhost temporaires ont permis de vÃ©rifier Flyway, les parcours PASS, FAIL et INCOMPLETE via Gateway, la rÃ©pÃ©tition dâ€™un Ã©vÃ©nement et les outbox envoyÃ©es. Un relais TCP local a Ã©tÃ© utilisÃ© pour joindre RabbitMQ depuis Windows vers WSL. Six tests unitaires ciblÃ©s et la construction Maven ont rÃ©ussi. Les entrÃ©es boolÃ©ennes invalides ont Ã©galement Ã©tÃ© rejetÃ©es par HTTP.

## Validation MySQL des phases 0 Ã  3

Une validation locale a utilisÃ© MySQL 8.0.46 et les paramÃ¨tres de `.env` chargÃ©s dans lâ€™environnement. Flyway a appliquÃ© V1 dans les deux bases. Le catalogue contenait 7 tables et les releases 5, historiques Flyway inclus. Le scÃ©nario Gateway a crÃ©Ã© une application, un environnement, une politique, une release et un bundle. La modification dâ€™une politique active a retournÃ© 409. La soumission via OpenFeign a retournÃ© 202 avec lâ€™Ã©tat PENDING. AprÃ¨s redÃ©marrage des services mÃ©tier, les donnÃ©es et la politique active ont Ã©tÃ© retrouvÃ©es.

Le dernier `mvn -f backend/pom.xml clean verify` a rÃ©ussi avec 9 tests, sans Ã©chec ni erreur. Les tests de persistance Maven existants utilisent H2. Les parcours de phase 4 dÃ©crits ci-dessus ont Ã©tÃ© vÃ©rifiÃ©s sÃ©parÃ©ment sur MySQL et RabbitMQ rÃ©els. Deux rÃ©pÃ©titions ont laissÃ© une demande en attente lors de dÃ©lais de connexion au broker entre Windows et WSL. Les essais initiaux ont laissÃ© des enregistrements de dÃ©monstration prÃ©fixÃ©s `phase4-` dans les bases configurÃ©es.
## Diagnostic Windowsâ€“WSL

Lors des essais en Ã©chec, les clients AMQP signalaient des refus ou dÃ©lais de connexion. Le port Windows `127.0.0.1:5672` Ã©tait refusÃ©, alors que RabbitMQ Ã©coutait dans WSL. Le journal systemd montrait des arrÃªts et redÃ©marrages du service. Le maintien dâ€™un processus WSL au premier plan pendant les essais, avec le dÃ©marrage prÃ©alable de RabbitMQ, a stabilisÃ© les deux validations consÃ©cutives.

Pour une session de dÃ©veloppement, garder un terminal WSL ouvert et vÃ©rifier le service avec `systemctl is-active rabbitmq-server`. Relever lâ€™adresse IPv4 de lâ€™interface WSL avec `ip -4 route get 1.1.1.1` et renseigner cette adresse dans `RABBIT_HOST` cÃ´tÃ© Windows. Elle peut changer au redÃ©marrage de WSL. VÃ©rifier le port avec `Test-NetConnection -ComputerName <adresse-WSL> -Port 5672`. Le vhost et les identifiants doivent Ãªtre configurÃ©s sÃ©parÃ©ment.

Deux exÃ©cutions consÃ©cutives sur MySQL 8.0.46 et RabbitMQ 3.12.1 ont rÃ©ussi directement sur lâ€™adresse WSL. Chacune a vÃ©rifiÃ© PASS, FAIL, INCOMPLETE, le rejeu sans double Ã©valuation, trois messages envoyÃ©s par outbox et les migrations Flyway dâ€™Ã©valuation V1 Ã  V3. Les bases et vhosts temporaires ont Ã©tÃ© supprimÃ©s aprÃ¨s chaque exÃ©cution.

## SÃ©curitÃ© de la phase 5

Keycloak fournit le realm `releaseguard`, les rÃ´les de realm DEVELOPER, REVIEWER et ADMIN, et le client local `releaseguard-cli`. Le jeton doit Ãªtre signÃ© par lâ€™issuer configurÃ© et porter lâ€™audience `releaseguard-api`. Le Gateway et chaque service mÃ©tier vÃ©rifient les droits. OpenFeign transmet le jeton de la requÃªte courante au catalogue.

Pour dÃ©marrer Keycloak en local avec Docker, dÃ©finir `KC_BOOTSTRAP_ADMIN_USERNAME` et `KC_BOOTSTRAP_ADMIN_PASSWORD` dans le terminal, puis lancer

~~~powershell
docker compose -f backend/compose-keycloak.yml up -d
~~~

Le mode dÃ©veloppement et le flux de mot de passe du client sont rÃ©servÃ©s aux tests locaux. Dans la console Keycloak, crÃ©er des utilisateurs et leur attribuer les rÃ´les de realm. Ne pas versionner de mots de passe ou de jetons. Configurer `KEYCLOAK_ISSUER_URI` avec lâ€™URL exacte de lâ€™issuer accessible par les services.

Les lectures sont accessibles aux trois rÃ´les. ADMIN gÃ¨re le catalogue, les politiques et les reprises dâ€™outbox. DEVELOPER crÃ©e les releases, preuves et demandes. REVIEWER traite les demandes Ã©ligibles.

Pour une demande en attente avec verdict PASS, envoyer `POST /release-service/api/submissions/{id}/approval` au Gateway avec un JWT REVIEWER distinct du demandeur. Le corps contient `{"decision":"APPROVE","comment":"VÃ©rifiÃ©"}` ou `{"decision":"REJECT","comment":"Motif"}`. La dÃ©cision et son auteur sont persistÃ©s avec leur date UTC. Les demandes anciennes sans identitÃ© vÃ©rifiable ne sont pas approuvables.

Le script `backend/scripts/verify-phase5.py` crÃ©e puis supprime des utilisateurs temporaires dans Keycloak. Il conserve les donnÃ©es mÃ©tier de dÃ©monstration. DÃ©finir `KC_ADMIN_USERNAME`, `KC_ADMIN_PASSWORD`, et au besoin `KC_URL`, `GATEWAY_URL`, `APPLICATION_URL`, `RELEASE_URL` et `EVALUATION_URL` avant de le lancer sur la pile locale.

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
