# ReleaseGuard

Plateforme de gouvernance des releases DevSecOps. ReleaseGuard rassemble les preuves produites par les pipelines CI/CD, applique des politiques propres à chaque environnement et conserve une décision explicable pour chaque demande de mise en production.

## Problématique

Un build réussi ne garantit pas que tous les critères de sécurité et de qualité sont satisfaits pour un environnement donné. ReleaseGuard aide les équipes à vérifier les preuves, identifier les règles bloquantes et tracer les approbations. Une autorisation indique l’éligibilité au déploiement. La plateforme n’exécute aucun déploiement.

## Fonctionnalités

- Catalogue des applications, environnements et tags.
- Politiques versionnées avec règles configurables, activation et conservation des versions précédentes.
- Releases et import de bundles JSON de preuves associés à un commit et à un pipeline.
- Soumissions et évaluations asynchrones, verdicts détaillés et recommandations.
- Approbation ou refus motivé par un reviewer distinct du demandeur.
- Simulations What-if sur les preuves historiques, comparaison des verdicts et des règles sans modifier les décisions existantes.
- Console Angular avec tableau de bord alimenté par les API, navigation par rôle et authentification Keycloak.

## Architecture

```mermaid
flowchart LR
    UI[Console Angular] -->|OIDC + PKCE| KC[Keycloak]
    UI -->|JWT| GW[Gateway]
    GW --> A[Application service]
    GW --> R[Release service]
    GW --> E[Evaluation service]
    A --> DB1[(MySQL catalogue)]
    R --> DB2[(MySQL releases)]
    E --> DB3[(MySQL évaluations)]
    R -->|OpenFeign + JWT| A
    E -->|OpenFeign + JWT| A
    R -->|EvaluationRequested| Q[RabbitMQ]
    Q --> E
    E -->|EvaluationCompleted| Q
    Q --> R
    C[Config Server] -. configuration .-> GW
    D[Eureka] -. découverte .-> GW
```

Chaque service métier possède sa base et ses migrations Flyway. Le Gateway et les services métier valident les JWT. Les outbox transactionnelles et les consommateurs idempotents permettent de gérer les livraisons répétées. La configuration et la découverte sont assurées par Spring Cloud Config et Eureka.

Voir les [diagrammes et échanges détaillés](docs/architecture.md).

## Technologies

| Domaine | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot, Spring Cloud, Spring Security, Spring Data JPA, OpenFeign, Maven |
| Données et événements | MySQL, Flyway, RabbitMQ |
| Identité | Keycloak, OAuth 2.0, OpenID Connect, JWT, PKCE S256 |
| Interface | Angular, TypeScript, PrimeNG, Tailwind CSS, PrimeIcons, Chart.js |
| Validation | JUnit, H2 pour certains tests automatisés, Playwright avec Edge, OpenAPI et Postman |

## Structure

```text
.
├── backend/                 Services Spring, contrats, realm et scripts
├── frontend/                Console Angular et tests
├── docs/                    Architecture et résultats de validation
├── postman/                 Collection et environnement sans secrets
├── .env.example             Modèle de configuration locale
├── start-releaseguard.ps1   Démarrage local sous Windows
└── README.md
```

## Configuration locale

Prérequis pour le démarrage Windows décrit ici

- Java 21, Maven 3.9 et Node.js compatible avec Angular 21.
- MySQL 8 avec trois bases distinctes, RabbitMQ et Keycloak disponibles localement.
- Un realm Keycloak `releaseguard` avec les rôles de realm ADMIN, DEVELOPER et REVIEWER. Le fichier `backend/keycloak/releaseguard-realm.json` fournit le modèle de realm.

Copier `.env.example` vers `.env` si aucun fichier local n’existe déjà. Renseigner les URL JDBC, le compte MySQL et les paramètres RabbitMQ. Les bases doivent être créées et accessibles au compte configuré. Flyway gère les tables. Le fichier `.env` est ignoré par Git.

Le client public `releaseguard-web` utilise le flux Authorization Code avec PKCE S256 et l’audience `releaseguard-api`. Pour un realm existant, le script `frontend/scripts/configure-keycloak.py` peut configurer ce client avec des identifiants administrateur fournis dans l’environnement. Les comptes et mots de passe restent locaux. Attribuer les rôles dans Keycloak.

## Démarrage

Depuis la racine, sur une machine disposant des installations configurées

```powershell
.\start-releaseguard.ps1
```

Le script charge `.env`, construit le backend, réutilise les services à l’écoute et démarre les composants manquants. Les chemins locaux MySQL et Keycloak peuvent être précisés avec `-MySqlExe`, `-MySqlConfig`, `-MySqlService` et `-KeycloakHome`. Si le compte Windows ne peut pas démarrer le service MySQL arrêté, le script peut réutiliser son exécutable et sa configuration en mode console après vérification de leur correspondance.

```powershell
.\start-releaseguard.ps1 -SkipBuild
.\start-releaseguard.ps1 -StopApp
```

`-SkipBuild` réutilise les archives Maven existantes. `-StopApp` arrête les processus applicatifs lancés par le script et laisse les infrastructures en fonctionnement. Les journaux locaux se trouvent dans `.releaseguard-run/`.

| Composant | Adresse locale |
| --- | --- |
| Console | http://localhost:4200 |
| Gateway | http://localhost:8888 |
| Keycloak | http://localhost:8080 |
| Eureka | http://localhost:8761 |
| Config Server | http://localhost:9999 |
| Services métier | ports 8081, 8082 et 8083 |

Ces adresses correspondent à l’environnement de développement. Ne pas exposer les services de développement sur Internet.

## Rôles

| Rôle | Opérations principales |
| --- | --- |
| ADMIN | Gérer le catalogue et les politiques, activer une version, lancer des simulations et reprendre les outbox en échec |
| DEVELOPER | Consulter le catalogue, créer des releases et des preuves, soumettre et suivre une évaluation |
| REVIEWER | Consulter les résultats, approuver ou refuser une demande éligible, lancer des simulations |

Les trois rôles peuvent consulter les historiques. Une politique active ou archivée reste immuable. Un demandeur ne peut pas approuver sa propre demande et une approbation ne lève pas une règle bloquante.

## API

Les appels passent par le Gateway avec un jeton Bearer Keycloak. Les préfixes correspondent aux noms des services enregistrés dans Eureka.

| Ressource | Exemple via Gateway |
| --- | --- |
| Applications | `GET /application-service/api/applications?page=0&size=20` |
| Environnements et politiques | `GET /application-service/api/applications/{id}/environments` |
| Releases | `GET /release-service/api/releases` |
| Soumissions | `GET /release-service/api/submissions/{id}` |
| Évaluations | `GET /evaluation-service/api/evaluations/{id}` |
| Simulations | `GET /evaluation-service/api/simulations` |

Swagger UI est disponible sur chaque service métier à `/swagger-ui/index.html`. Importer les deux fichiers JSON de `postman/` dans Postman et renseigner localement les comptes requis. Les scénarios Postman créent des données de démonstration.

## Tests et validation

```powershell
mvn -f backend/pom.xml clean verify
Set-Location frontend
npm run build
npm test
npm run test:e2e
Set-Location ..
```

Les tests Maven de persistance ordinaires utilisent H2. Les scripts de `backend/scripts/` permettent des validations séparées avec MySQL et RabbitMQ réels. Les tests Edge nécessitent Keycloak, le Gateway et des comptes de test distincts. Le [guide frontend](frontend/README.md) décrit les variables requises. Les scénarios d’intégration créent des données. Utiliser des bases et un vhost isolés.

Les [résultats techniques de validation](docs/phase7-validation.md) et l’[historique des validations backend](docs/backend-validation-history.md) conservent les mesures précédentes.

## Perspectives

Des intégrations CI/CD peuvent consulter les décisions et transmettre des preuves authentiques. Une configuration de production demanderait notamment HTTPS, une gestion des secrets, des comptes à privilèges limités et une stratégie d’exploitation. Les connecteurs de scanners, le déploiement automatique et le multi-tenant restent hors du périmètre actuel.
