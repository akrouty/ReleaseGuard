# ReleaseGuard

Backend de gouvernance des releases. Les phases 0 à 3 couvrent le catalogue, les politiques, les preuves et les services techniques. Le frontend et le rapport final restent réservés aux étapes ultérieures.

## Structure

- `backend/` contient le réacteur Maven et les cinq applications indépendantes.
- `frontend/` et `rapport/` sont réservés aux livrables futurs.
- Les références pédagogiques restent à la racine.

## Prérequis

JDK 21 ou supérieur compatible, Maven 3.9, MySQL 8. Spring Boot 4.2.0 et Spring Cloud 2026.0.0 sont associés par leur BOM officiel. Le code cible Java 21.

## Construction

Depuis la racine, exécuter `mvn -f backend/pom.xml clean verify`. Les tests utilisent H2 en mode MySQL avec Flyway et valident les mappings Hibernate.

## Démarrage local

Créer les bases `releaseguard_application` et `releaseguard_release` dans MySQL. Configurer les variables de `.env.example` dans le terminal. Les deux URL peuvent être adaptées indépendamment. Les fichiers .env ne sont pas chargés automatiquement.

Lancer chaque commande dans un terminal séparé, dans cet ordre après démarrage de MySQL.

~~~powershell
mvn -f backend/config-service/pom.xml spring-boot:run
mvn -f backend/discovery-service/pom.xml spring-boot:run
mvn -f backend/application-service/pom.xml spring-boot:run
mvn -f backend/release-service/pom.xml spring-boot:run
mvn -f backend/gateway-service/pom.xml spring-boot:run
~~~

Config écoute sur 9999, Eureka sur 8761 et Gateway sur 8888. Les API métier sont disponibles sur 8081 et 8082. Via Gateway, utiliser par exemple `/application-service/api/applications`. Swagger UI est accessible sur chaque service métier à `/swagger-ui/index.html`.

## Contrats et limites

Créer une application, un environnement, une politique DRAFT puis l'activer. Créer une release, importer un bundle et soumettre la demande pour cet environnement. Les soumissions restent PENDING jusqu'à la phase d'évaluation asynchrone. Aucun déploiement n'est réalisé.

Les identités sont marquées UNAUTHENTICATED pendant cette étape locale. Aucune sécurité JWT ni autorisation métier n'est encore active. Ne pas exposer ces services sur un réseau public. Keycloak, RabbitMQ, évaluations, approbations et simulations restent à réaliser dans les phases prévues.

## Vérifications et limites de cette étape

Le build utilise Spring Boot 4.2.0, Spring Cloud 2026.0.0 et Springdoc 3.2.1. Le compilateur cible Java 21. La vérification locale a été effectuée avec le JDK 25.

Les tests de persistance utilisent H2 en mode MySQL. Ils exécutent Flyway et la validation Hibernate. Une démonstration locale des cinq services avec H2 temporaire a vérifié Config, Eureka, le routage Gateway, la résolution Feign et le maintien de la demande en PENDING. L'arrêt du catalogue a produit HTTP 503. Cette démonstration ne valide pas MySQL.

Les ports peuvent être ajustés au démarrage avec `--server.port=PORT`. Adapter aussi les URL de Config et Eureka via `CONFIG_URL` et `EUREKA_URL` si leurs ports changent. Les clients Eureka peuvent attendre le rafraîchissement du registre après un démarrage.

Les phases suivantes restent à réaliser. Les API sont réservées à un environnement local isolé tant que la sécurité n'est pas intégrée.
