# Architecture ReleaseGuard

## Vue des services

```mermaid
flowchart TD
    B[Console Angular] -->|OIDC Code + PKCE| K[Keycloak]
    B -->|Bearer JWT via proxy local| G[Gateway]
    C[Postman ou Swagger] -->|OIDC| K
    C -->|Bearer JWT| G[Gateway]
    G -. découverte .-> D[Eureka]
    F[Config Server] -. configuration .-> G
    F -. configuration .-> D
    F -. configuration .-> A
    F -. configuration .-> R
    F -. configuration .-> E
    G --> A[Application service]
    G --> R[Release service]
    G --> E[Evaluation service]
    A --> DA[(MySQL catalogue)]
    R --> DR[(MySQL releases)]
    E --> DE[(MySQL évaluations)]
    R -->|OpenFeign + JWT| A
    E -->|OpenFeign + JWT pour simulation| A
    R -->|EvaluationRequested| Q[RabbitMQ]
    Q --> E
    E -->|EvaluationCompleted| Q
    Q --> R
```

Chaque service métier possède sa base et valide le JWT des requêtes directes. Le Gateway vérifie aussi les rôles. Eureka fournit les instances utilisées par le Gateway et OpenFeign. Les événements passent par des outbox locales et des consommateurs idempotents.

## Relations locales et références

```mermaid
classDiagram
    Application "0..*" -- "0..*" Tag
    Application "1" --> "0..*" DeploymentEnvironment
    DeploymentEnvironment "1" --> "0..*" PolicyVersion
    PolicyVersion "1" --> "1..*" PolicyRule
    Release "1" --> "0..*" EvidenceBundle
    EvidenceBundle "1" --> "1..*" EvidenceReport
    ReleaseSubmission "*" --> "1" Release
    ReleaseSubmission "*" --> "1" EvidenceBundle
    Evaluation "1" --> "0..*" RuleResult
    SimulationRun "1" --> "0..*" SimulationItem
```

Les identifiants de politique, environnement, application, release et soumission traversent les frontières des services par DTO ou événements. Ils ne créent pas de clés étrangères entre bases. Une approbation conserve l’identifiant de soumission et le sujet du reviewer. Un résultat de simulation référence une évaluation historique sans la modifier.

## Demande et décision

```mermaid
sequenceDiagram
    participant C as Client
    participant G as Gateway
    participant R as Release
    participant A as Catalogue
    participant Q as RabbitMQ
    participant E as Evaluation
    C->>G: POST soumission + JWT
    G->>R: Requête authentifiée
    R->>A: Résoudre environnement et politique via Feign
    A-->>R: Politique ACTIVE
    R->>R: Transaction soumission + outbox
    R-->>C: 202 PENDING via Gateway
    R->>Q: EvaluationRequested
    Q->>E: Demande
    E->>E: Transaction évaluation + résultats + outbox
    E->>Q: EvaluationCompleted
    Q->>R: Résultat
    R->>R: Mise à jour idempotente
```

Une simulation utilise les preuves historiques et écrit uniquement dans la base d’évaluation. Elle ne publie pas de décision d’autorisation.

## Chargement des applications paginées

La liste sélectionne d’abord la page et son total. Une seconde requête charge les tags des identifiants retenus avec un EntityGraph. L’ordre de la page initiale est conservé. Une jointure de collection directement sur une page risquerait une pagination en mémoire.
