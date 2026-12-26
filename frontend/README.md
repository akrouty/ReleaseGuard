# ReleaseGuard Web

La phase 1 fournit le socle Angular et la connexion réelle au Gateway. Les pages de gestion restent en préparation. Voir [la spécification](../FRONTEND_SPECIFICATION.md) pour les quatre phases.

## Prérequis

- Node.js 24.21.0 et npm 11.19.0 ont été utilisés. Angular 21 accepte Node 20.19+, 22.12+ ou 24 selon les plages de sa [matrice officielle](https://angular.dev/reference/versions), ainsi que TypeScript 5.9 et RxJS 7.8.
- Angular 21.2.28, CLI et build 21.2.34, CDK 21.2.14 et PrimeNG Community 21.1.10 ont été contrôlés par npm. Tailwind 4.3.5 utilise le plugin PrimeUI 0.6.1 selon la [documentation PrimeNG](https://v21.primeng.org/tailwind).
- PrimeIcons 8.1.0, Chart.js 4.6.4 et `keycloak-js` 26.2.5 sont verrouillés dans `package-lock.json`. Chart.js reste disponible pour une phase ultérieure.
- Keycloak, Gateway et les services backend réels doivent être démarrés selon le [README racine](../README.md). Le développement utilise `http://localhost:8080` pour Keycloak et le Gateway sur le port 8888.

## Démarrage local

Depuis `frontend/`

~~~powershell
npm ci
npm start
~~~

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

L’audit npm du 26 décembre 2026 ne signale aucune vulnérabilité dans les dépendances de production. L’audit complet signale 5 alertes hautes et 13 modérées dans les outils de développement et de compilation. La correction automatique proposée impose une version majeure différente. Le serveur de développement écoute uniquement sur `localhost` et ne doit pas être exposé au réseau. Réexaminer ces alertes lors des mises à jour Angular.

Pour la production, configurer des origines HTTPS et des URI Keycloak propres au domaine, un proxy inverse de même origine et l’adresse Keycloak dans `src/app/core/auth.service.ts`. Le proxy Angular est réservé au développement.

## Résultats de la phase 1

Le build de production et les 4 tests unitaires ont réussi. Les essais Edge avec Keycloak 26.4.7, Gateway Spring Cloud, MySQL 8.0.46 et RabbitMQ 4.4.2 réels ont vérifié les trois rôles, le flux PKCE S256, l’appel HTTP du catalogue, les routes interdites et la déconnexion. Le script de configuration Keycloak a été vérifié en création puis en mise à jour du client sur un realm de test isolé. Les données de test ont été supprimées après l’essai.
