# ReleaseGuard — Consignes permanentes pour Codex

## Sources de vérité à lire avant tout travail

1. `RELEASEGUARD_SPECIFICATION.md` à la racine : cahier des charges fonctionnel et technique détaillé validant le périmètre V1, le modèle métier, les contrats, les règles, les phases et les tests d'acceptation.
2. `Synthese_JEE_Spring_Boot_Microservices.md` à la racine : référence des TP et des obligations académiques du module JEE / Spring Boot.
3. Le code, les migrations, les tests et la configuration existants du dépôt.

Consulter aussi `CONVENTIONS.md` lorsqu'il est disponible.

Avant toute création ou modification de code, **consulter le cahier des charges**, en particulier les sections applicables à la tâche, les contraintes de sécurité et les critères d'acceptation. Si le contexte est nouveau ou si l'architecture est modifiée, le lire intégralement. Réexaminer la synthèse du cours pour chaque notion technique concernée. Ne pas s'appuyer seulement sur la mémoire de chat. En cas de fichier manquant ou de contradiction avec une instruction de l'étudiant, le signaler avant toute décision impactant le contrat.

## Périmètre de la V1

ReleaseGuard est une plateforme DevSecOps autonome de gouvernance des mises en production : applications et environnements, politiques de validation configurables/versionnées, import de rapports CI/CD normalisés, moteur déterministe, recommandations, décisions justifiées, approbations humaines, audit et simulation comparative sur les preuves historiques. Respecter le détail et les limites définis dans la spécification.

- Trois services fonctionnels avec bases MySQL distinctes et migrations Flyway : `application-service`, `release-service`, `evaluation-service`.
- Trois services techniques obligatoires : `config-service`, `discovery-service` (Eureka), `gateway-service` (routage dynamique par nom de service).
- OpenFeign pour les appels REST synchrones, RabbitMQ pour les événements `EvaluationRequested` / `EvaluationCompleted`, Keycloak et JWT pour l'authentification/autorisation. Pas de monolithe ou d'accès SQL direct à la base d'un autre service.
- Spring Boot **4.2.0 demandé par l'enseignant**. Vérifier disponibilité, JDK, BOM Spring Cloud et compatibilité réelle des dépendances avant d'initialiser ; ne pas substituer une version sans validation.
- Préserver les notions du cours : Maven, IoC/injection, couches, JPA/Hibernate, DTO/mapper, CRUD/ResponseEntity, validation et Swagger, migrations Flyway (`ddl-auto=validate`), pagination, optimisation N+1 justifiée, transactions locales, Spring Security et rôles, Eureka, Config Server, Gateway et communications distribuées.
- L'IA prédictive, l'interface graphique, les connecteurs réels multi-CI, le scan de sécurité natif, le déploiement réel, le multi-tenant et Kubernetes sont des perspectives, pas des fonctions V1. Ne pas les implémenter sans validation explicite. Une autorisation V1 n'est pas un déploiement effectif.

## Invariants métier et sécurité

- Les seuils sont configurables par application/environnement ; ne jamais coder un seuil métier global en dur.
- Les versions publiées de politiques, preuves soumises et décisions historiques restent immuables. Une nouvelle évaluation crée une nouvelle demande. Une simulation n'altère jamais un résultat réel.
- Rapport manquant/incorrect, commit/run incohérent et dépendance indisponible ne doivent jamais être traités comme un succès. Pas de rapport ou résultat inventé.
- Les décisions asynchrones doivent être enregistrées durablement, explicatives et idempotentes. Aucun consumer RabbitMQ uniquement console ; aucune garantie exactly-once fictive. Voir la stratégie de fiabilité V1 proposée dans la spécification.
- Authentifier avec Keycloak et contrôler les rôles DEVELOPER, REVIEWER, ADMIN dans le Gateway et les services métier. Aucun contournement par appel direct, aucune attribution de rôle via une route publique. Un demandeur ne peut pas s'approuver lui-même, et une approbation n'annule jamais une règle bloquante.
- Ne jamais mettre de secrets, credentials, mots de passe réels ou JWT dans Git, logs, snapshots, événements ou exemples. Utiliser placeholders/configuration externalisée. Ne pas effectuer de déploiement/push/publication sans demande explicite.

## Méthode de travail

1. Identifier la phase demandée dans la spécification et inspecter l'existant : ne pas anticiper les phases suivantes ni écraser de fichiers sans nécessité.
2. Implémenter la plus petite solution complète et lisible. Conserver l'architecture en couches, injection par constructeur, DTO/mapper, interfaces Feign, entités et migrations séparées. Les classes/identifiants du code sont en anglais et la documentation peut être en français.
3. Ajouter des commentaires utiles sur les choix métier et distribués. Ne pas dupliquer leur évidence. Ne pas modifier une migration appliquée : ajouter une nouvelle migration.
4. Tester les cas heureux et les erreurs : règles et seuils, entrées invalides, authentification/autorisation, immuabilité et transitions d'état, idempotence des messages, disponibilité des dépendances. Exécuter les tests ciblés et, lorsque possible, le build du projet.
5. Maintenir README, configuration, collection de requêtes et diagrammes cohérents avec les véritables API. Ne pas annoncer de test, fonctionnalité ou perspective comme réalisé si cela n'a pas été effectivement vérifié.
6. À chaque fin de tâche, résumer les fichiers modifiés, les tests réellement exécutés, les résultats et les hypothèses/blocages. Toute évolution d'architecture, règle métier ou périmètre non prévue doit être justifiée à l'étudiant avant développement.

Ce projet est académique et doit rester compréhensible par l'étudiant à la soutenance. La priorité est une application Spring Boot fonctionnelle, reproductible et fidèle au cours, pas une accumulation de technologies ni un clone d'un produit existant.

## Organisation actuelle

La phase frontend 4 ajoute le tableau de bord et les simulations comparatives. Les graphiques proviennent des données du Gateway. Les simulations ne modifient aucune décision réelle.

La phase frontend 3 ajoute les releases, l’import des preuves, le suivi des demandes et les décisions de revue. Les opérations passent par le Gateway et les contrôles du serveur restent obligatoires.

La phase frontend 2 fournit le catalogue et les versions de politiques. Le script start-releaseguard.ps1 charge la configuration locale et réutilise les installations existantes. Les politiques ACTIVE et ARCHIVED restent en lecture seule dans l’interface.

Le frontend Angular est autorisé par phases selon `FRONTEND_SPECIFICATION.md`. Conserver les contrôles d’accès côté serveur et ne développer les pages métier qu’après validation de leur phase.

Les références restent à la racine. Le réacteur Maven et les services se trouvent dans `backend/`. Le frontend suit `FRONTEND_SPECIFICATION.md`. Le dossier `rapport/` reste réservé. Suivre les phases du cahier des charges avant de développer de nouveaux services.

Le réacteur `backend/pom.xml` contient les six services et le module `event-contracts` pour les enveloppes RabbitMQ. Les migrations appartiennent à chaque service métier et chaque service dispose de sa propre base MySQL. Le script `backend/scripts/verify-phase4.py` exerce les parcours asynchrones via Gateway sur une installation locale démarrée. Il conserve les données de démonstration.

La phase 5 ajoute le module `security-common` pour les règles d’accès et les rôles JWT. Les trois services métier contrôlent leurs accès directs. Les utilisateurs de test Keycloak restent temporaires.

La phase 6 ajoute les simulations et recommandations au service d’évaluation. Les simulations rejouent les snapshots historiques sans modifier les décisions ni publier d’événement. Les migrations de phase 6 sont propres à la base d’évaluation.

La phase 7 documente les diagrammes, la collection Postman, Swagger JWT et la mesure N+1. RabbitMQ peut être démarré nativement sous Windows avec backend/scripts/start-rabbitmq-windows.ps1. Ne pas versionner les identifiants locaux.
