# ReleaseGuard Web

Les phases F1 à F4 fournissent la connexion au Gateway, le catalogue, les releases, les évaluations, les approbations, le tableau de bord et les simulations. Voir [la spécification](../FRONTEND_SPECIFICATION.md) pour les quatre phases.

## Prérequis

- Node.js 24.21.0 et npm 11.19.0 ont été utilisés. Angular 21 accepte Node 20.19+, 22.12+ ou 24 selon les plages de sa [matrice officielle](https://angular.dev/reference/versions), ainsi que TypeScript 5.9 et RxJS 7.8.
- Angular 21.2.28, CLI et build 21.2.34, CDK 21.2.14 et PrimeNG Community 21.1.10 ont été contrôlés par npm. Tailwind 4.3.5 utilise le plugin PrimeUI 0.6.1 selon la [documentation PrimeNG](https://v21.primeng.org/tailwind).
- PrimeIcons 8.1.0, Chart.js 4.6.4 et `keycloak-js` 26.2.5 sont verrouillés dans `package-lock.json`. Chart.js affiche les statistiques réelles du tableau de bord et des simulations.
- Keycloak, Gateway et les services backend réels doivent être démarrés selon le [README racine](../README.md). Le développement utilise `http://localhost:8080` pour Keycloak et le Gateway sur le port 8888.

## Démarrage local

Depuis la racine du dépôt, ./start-releaseguard.ps1 démarre la pile complète avec le fichier .env. Voir le README racine pour les options et l’arrêt des processus applicatifs.

Pour lancer Angular seul avec les services déjà disponibles

Depuis `frontend/`

~~~powershell
npm ci
npm start
~~~

## Catalogue

Les trois rôles peuvent consulter les applications, environnements et versions de politiques. ADMIN peut créer et modifier les applications et environnements, créer des tags et gérer les brouillons. Une activation demande confirmation et archive la version précédemment active. Les versions ACTIVE et ARCHIVED ne sont jamais éditables. Les règles vérifient les métriques uniques, les seuils, les opérateurs et les valeurs booléennes. Les erreurs du Gateway sont affichées dans le formulaire ou la page.

La pagination des applications utilise l’API. Les API d’environnements et de politiques renvoient des listes, paginées côté navigateur.

## Tableau de bord et simulations

La vue d’ensemble affiche les totaux réels des applications, releases, demandes et évaluations. Le graphique des verdicts porte sur les 100 dernières évaluations par identifiant au maximum. Les données du graphique sont également disponibles sous forme de tableau.

ADMIN et REVIEWER peuvent créer une simulation depuis Simulations. Choisir une application, son environnement, les versions de référence et candidate, la période et la limite de 1 à 500. Les dates saisies sont locales et envoyées en UTC. Le début est inclus, la fin exclue. Les versions DRAFT et ARCHIVED sont utilisables. Les résultats montrent la taille de l’échantillon, les transitions, les règles et les recommandations. Les trois rôles peuvent consulter les simulations enregistrées. Le backend conserve les décisions historiques et les politiques actives.

## Releases et décisions

Avec DEVELOPER, ouvrir Releases, créer une release avec son SHA de 40 caractères, puis importer un fichier JSON ou coller son contenu. Le bundle contient `pipelineProvider`, `pipelineRunId`, `commitSha` et `reports`. Chaque rapport contient `reportType`, le même `pipelineRunId` et `commitSha`, `producedAt` au format ISO 8601 et `data`. Le SHA doit correspondre à la release. Les types et champs acceptés sont BUILD avec `success`, DEPENDENCY_SCAN avec `completed`, CODE_QUALITY avec `coveragePercent`, SECURITY_SCAN avec `criticalCount` et `highCount`, UNIT_TESTS avec `total` et `passed`.

Sélectionner le bundle et l’environnement pour soumettre. La page de demande suit l’état et donne accès au résultat détaillé dès qu’il existe. REVIEWER utilise Approbations ou le lien d’une demande pour enregistrer une décision commentée. Une demande personnelle ou bloquée ne peut pas être approuvée. Les historiques sont paginés par le serveur. Les vues d’approbation et de release filtrent les éléments de chaque page reçue, puisque l’API ne propose pas ces filtres.

Ouvrir `http://localhost:4200`. Le proxy Angular transmet `/gateway/` au Gateway local. Le navigateur se connecte directement à Keycloak par Authorization Code avec PKCE S256. Les jetons sont conservés en mémoire par l’adaptateur et renouvelés avant les appels. Un rechargement vérifie la session SSO. La déconnexion termine la session Keycloak.

Une nouvelle importation du realm contient le client `releaseguard-web`. Pour un realm déjà existant, l’importation ne remplace pas les clients. Après avoir chargé `KC_ADMIN_USERNAME` et `KC_ADMIN_PASSWORD` dans l’environnement du processus, créer ou mettre à jour uniquement ce client avec

~~~powershell
python scripts/configure-keycloak.py
~~~

`KC_URL` permet de préciser l’adresse d’administration. Les URI autorisées sont limitées à `http://localhost:4200/*`. Le client est public, le flux implicite et les accès directs par mot de passe sont désactivés, PKCE S256 est imposé et l’audience `releaseguard-api` est ajoutée. Attribuer les rôles realm ADMIN, DEVELOPER ou REVIEWER aux comptes de démonstration depuis Keycloak. Ne jamais enregistrer les identifiants dans Git.

## Vérifications

~~~powershell
npm run build
npm test
npm audit
npm run test:e2e
~~~

Les tests unitaires couvrent les guards, la portée du Bearer et les réponses 401/403. Les tests de bout en bout utilisent Microsoft Edge installé et les services réels. Fournir dans l’environnement `RG_E2E_ADMIN_USERNAME`, `RG_E2E_ADMIN_PASSWORD` et les paires correspondantes pour `DEVELOPER` et `REVIEWER`. Les comptes doivent être distincts et porter les rôles indiqués. Sans ces variables les tests de bout en bout sont ignorés. Ne pas activer de traces contenant les identifiants.

Le scénario de séparation des responsabilités utilise aussi `RG_E2E_DUAL_USERNAME` et `RG_E2E_DUAL_PASSWORD` pour un compte cumulant DEVELOPER et REVIEWER. Les tests F3 obtiennent des jetons de préparation via le client local `releaseguard-cli` et créent des données de démonstration par le Gateway. Utiliser des bases et un vhost de test isolés pour éviter de mélanger ces données à l’instance habituelle. Le client de la console conserve son flux PKCE.

L’audit npm du 26 décembre 2026 ne signale aucune vulnérabilité dans les dépendances de production. L’audit complet signale 5 alertes hautes et 13 modérées dans les outils de développement et de compilation. La correction automatique proposée impose une version majeure différente. Le serveur de développement écoute uniquement sur `localhost` et ne doit pas être exposé au réseau. Réexaminer ces alertes lors des mises à jour Angular.

Pour la production, configurer des origines HTTPS et des URI Keycloak propres au domaine, un proxy inverse de même origine et l’adresse Keycloak dans `src/app/core/auth.service.ts`. Le proxy Angular est réservé au développement.

## Résultats de la phase 1

Le build de production et les 4 tests unitaires ont réussi. Les essais Edge avec Keycloak 26.4.7, Gateway Spring Cloud, MySQL 8.0.46 et RabbitMQ 4.4.2 réels ont vérifié les trois rôles, le flux PKCE S256, l’appel HTTP du catalogue, les routes interdites et la déconnexion. Le script de configuration Keycloak a été vérifié en création puis en mise à jour du client sur un realm de test isolé. Les données de test ont été supprimées après l’essai.

## Résultats de la phase 2

Le build Angular a réussi et les 6 tests unitaires ont réussi. Les 4 tests Edge ont réussi avec Keycloak, MySQL, RabbitMQ et le Gateway réels, sur des bases et un vhost de test isolés. Le parcours catalogue a vérifié la pagination, la création et la modification d’une application et d’un environnement, la création d’un tag et son conflit de doublon, la validation des seuils, la modification d’un brouillon et l’activation avec archivage. Les comptes DEVELOPER et REVIEWER ont vérifié la lecture sans commandes de modification. Les bases et le vhost de test ont été supprimés après l’essai.

Le démarrage complet par `start-releaseguard.ps1` a réussi, ainsi qu’un second démarrage réutilisant les services. Le frontend et le document de découverte Keycloak ont répondu 200. Le Gateway a répondu 401 sans jeton, directement et via le proxy Angular. Le test du catalogue n’exerce pas les échanges de messages RabbitMQ.

## Résultats de la phase 3

Le build Angular et les 9 tests unitaires ont réussi. Les 6 tests Edge ont réussi avec Keycloak, MySQL, RabbitMQ et le Gateway réels sur des bases et un vhost isolés. Les parcours ont couvert la création d’une release, l’import JSON par saisie et fichier, le suivi asynchrone, les résultats PASS et FAIL, les recommandations, l’approbation et le refus commentés. Un compte cumulant DEVELOPER et REVIEWER a été empêché de revoir sa propre demande, dans l’interface et par le serveur. Un REVIEWER seul a reçu 403 à la création d’une release.

Le serveur refuse une deuxième demande pour la même combinaison release, bundle, environnement et politique. Importer un nouveau bundle ou utiliser une autre combinaison pour une nouvelle demande. Les ressources temporaires d’intégration ont été supprimées après validation.

## Résultats de la phase 4

Le build Angular et les 18 tests unitaires ont réussi. Les 7 tests Edge ont réussi avec Keycloak, MySQL, RabbitMQ et le Gateway réels, sur des bases et un vhost isolés. Le scénario What-if a comparé une politique active et un brouillon sur deux évaluations parmi trois. Il a obtenu une transition PASS vers non-PASS et vérifié les données des graphiques, les recommandations et la limite d’échantillonnage. ADMIN et REVIEWER ont créé des simulations. DEVELOPER a reçu 403 à la création. Les évaluations, demandes et politiques sont restées inchangées. Le menu mobile et sa fermeture au clavier ont été vérifiés. Les ressources temporaires ont été supprimées.
