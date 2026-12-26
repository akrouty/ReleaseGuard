# ReleaseGuard — Spécification du frontend

## Objectif et limites

Le frontend est une console Angular de la gouvernance des releases. Le backend reste la source des décisions et des autorisations. Les rôles proviennent du realm Keycloak `releaseguard`. Le navigateur ne conserve aucun secret de client. Les actions sont toujours contrôlées par le Gateway et les services.

La direction visuelle privilégie une barre latérale bleu nuit, un fond gris clair, des surfaces blanches et un bleu soutenu pour les actions. Les composants sont lisibles, accessibles au clavier et adaptés aux petits écrans. Les données affichées viennent de l’API.

## Phases

| Phase | Périmètre | Critère de sortie |
| --- | --- | --- |
| 1 — Socle | Angular, TypeScript, PrimeNG, Tailwind, PrimeIcons, Chart.js, navigation, session Keycloak Code + PKCE, guards, interceptor Gateway et aperçu réel | Build et tests réussis, connexion et rôles vérifiés dans Edge avec les services réels |
| 2 — Catalogue | Consultation et gestion autorisée des applications, environnements, tags et versions de politiques | Formulaires validés, pagination et erreurs API, contrôles ADMIN et lectures par rôle |
| 3 — Releases et décisions | Releases, preuves, soumissions, évaluations, recommandations et approbations | Parcours réels, statuts asynchrones et séparation des responsabilités vérifiés |
| 4 — Simulations et finition | Comparaison What-if, résultats historiques, visualisations fondées sur les données et tests de bout en bout | Aucun effet sur les décisions historiques, accessibilité et parcours de tous les rôles vérifiés |

Chaque phase nécessite une validation avant de commencer la suivante. La phase 1 réserve les routes futures avec une page en préparation. Elle ne fournit pas les écrans de gestion des phases suivantes. Chart.js est installé pour les visualisations futures et aucun graphique fictif n’est affiché.

La phase 2 fournit les écrans du catalogue. Les applications sont paginées par le serveur. Les listes d’environnements et de versions, non paginées par les API, sont paginées dans le navigateur. ADMIN crée et modifie les applications et environnements, crée les tags et gère les brouillons. L’activation archive la version précédemment active. Les versions ACTIVE et ARCHIVED restent consultables en lecture seule. Les trois rôles disposent des lectures prévues par le backend.

## Contrats et sécurité

Les lectures utiles sont accessibles aux trois rôles. Les espaces Administration, Soumissions et Approbations apparaissent respectivement pour ADMIN, DEVELOPER et REVIEWER. Un utilisateur peut cumuler des rôles. Les guards améliorent la navigation, tandis que le serveur applique les droits effectifs.

Le client public `releaseguard-web` utilise le flux standard avec PKCE S256, sans flux implicite ni accès direct par mot de passe. L’audience `releaseguard-api` est ajoutée au jeton. Les jetons restent en mémoire dans l’adaptateur Keycloak et sont renouvelés avant les appels. Une réponse 401 ramène à la connexion, une réponse 403 affiche l’accès refusé. Seules les requêtes vers le proxy local `/gateway/` reçoivent le Bearer.

L’aperçu appelle `GET /application-service/api/applications?page=0&size=5` via le Gateway. Les pages de gestion utiliseront les contrats REST existants et leurs DTO. Le proxy de développement retire le préfixe `/gateway` vers `http://127.0.0.1:8888`. En production, prévoir un reverse proxy de même origine, HTTPS et des URI Keycloak propres au domaine de déploiement.
