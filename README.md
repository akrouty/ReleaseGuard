# ReleaseGuard

Backend de gouvernance des releases. Les phases 0 à 4 couvrent le catalogue, les politiques, les preuves, les services techniques et l’évaluation asynchrone.

## Structure

- `backend/` contient le réacteur Maven, les six services Spring Boot et les contrats d’événements partagés.
- `frontend/` et `rapport/` restent réservés aux étapes ultérieures.
- Les documents de référence restent à la racine.

## Prérequis et configuration

Utiliser un JDK compatible Java 21, Maven 3.9, MySQL 8 et RabbitMQ. Le projet cible Java 21 avec Spring Boot 4.2.0 et Spring Cloud 2026.0.0.

Créer trois bases distinctes, `releaseguard_application`, `releaseguard_release` et `releaseguard_evaluation`. Flyway applique les migrations au démarrage. Créer un utilisateur RabbitMQ autorisé sur le vhost choisi. Renseigner les variables de `.env.example` dans chaque terminal avant le lancement. Les fichiers `.env` ne sont pas chargés automatiquement. Garder les valeurs réelles hors de Git.

Le catalogue conserve son nom Eureka `application-service` et charge la configuration distante `catalog-service`, car Spring Cloud réserve le préfixe `application-`.

## Construction et démarrage

Depuis la racine, installer les modules et exécuter les tests Maven.

~~~powershell
mvn -f backend/pom.xml clean install
~~~

Démarrer chaque service dans un terminal séparé, dans cet ordre.

~~~powershell
mvn -f backend/config-service/pom.xml spring-boot:run
mvn -f backend/discovery-service/pom.xml spring-boot:run
mvn -f backend/application-service/pom.xml spring-boot:run
mvn -f backend/evaluation-service/pom.xml spring-boot:run
mvn -f backend/release-service/pom.xml spring-boot:run
mvn -f backend/gateway-service/pom.xml spring-boot:run
~~~

Config écoute sur 9999, Eureka sur 8761, Gateway sur 8888. Les services métier écoutent sur 8081, 8082 et 8083. Via Gateway, utiliser par exemple `/application-service/api/applications`, `/release-service/api/submissions/{id}` et `/evaluation-service/api/evaluations/{id}`. Le registre Eureka peut prendre quelques instants à se rafraîchir.

## Évaluation

Créer une application, un environnement et une politique, puis activer celle-ci. Créer une release, importer un bundle de preuves et soumettre la demande. Le service release obtient la politique par OpenFeign et publie la demande via une outbox transactionnelle. RabbitMQ transmet la demande au service d’évaluation, qui conserve la décision et publie le résultat. Le service release met à jour la soumission de manière idempotente.

Un résultat PASS mène à AWAITING_APPROVAL si une approbation est requise, sinon à AUTHORIZED. FAIL, INCOMPLETE et INVALID_EVIDENCE mènent à BLOCKED. AUTHORIZED ne déclenche aucun déploiement. Les rapports doivent correspondre au commit et au pipeline. Les seuils sont configurés par politique. Les règles booléennes utilisent EQ avec le seuil numérique 1 et les rapports utilisent de vrais booléens JSON. Le taux de tests est tronqué à huit décimales.

Les messages sont persistants, avec confirmation du broker et tentatives limitées. Une panne peut entraîner une livraison répétée. Les consommateurs détectent les doublons. Les messages non traités après les tentatives du consommateur sont dirigés vers les files mortes. Après correction de la cause, une entrée d’outbox en échec peut être relancée par `POST /api/outbox/{id}/retry` sur le service concerné. Les anciennes soumissions créées avant cette phase ne sont pas automatiquement réémises.

Les identités restent UNAUTHENTICATED en local. Ne pas exposer les services sur un réseau public. Keycloak, les approbations et les fonctionnalités ultérieures restent à réaliser.

## Vérifications

Les tests unitaires ciblent notamment le moteur et les transitions de soumission. Pour exercer les services démarrés avec MySQL et RabbitMQ réels, lancer la commande suivante. Elle crée des données de démonstration conservées dans les bases.

~~~powershell
python backend/scripts/verify-phase4.py
~~~

La validation locale de la phase 4 a utilisé MySQL 8.0.46 et RabbitMQ 3.12.1. Des bases et un vhost temporaires ont permis de vérifier Flyway, les parcours PASS, FAIL et INCOMPLETE via Gateway, la répétition d’un événement et les outbox envoyées. Un relais TCP local a été utilisé pour joindre RabbitMQ depuis Windows vers WSL. Six tests unitaires ciblés et la construction Maven ont réussi. Les entrées booléennes invalides ont également été rejetées par HTTP.

## Validation MySQL des phases 0 à 3

Une validation locale a utilisé MySQL 8.0.46 et les paramètres de `.env` chargés dans l’environnement. Flyway a appliqué V1 dans les deux bases. Le catalogue contenait 7 tables et les releases 5, historiques Flyway inclus. Le scénario Gateway a créé une application, un environnement, une politique, une release et un bundle. La modification d’une politique active a retourné 409. La soumission via OpenFeign a retourné 202 avec l’état PENDING. Après redémarrage des services métier, les données et la politique active ont été retrouvées.

Le dernier `mvn -f backend/pom.xml clean verify` a réussi avec 9 tests, sans échec ni erreur. Les tests de persistance Maven existants utilisent H2. Les parcours de phase 4 décrits ci-dessus ont été vérifiés séparément sur MySQL et RabbitMQ réels. Deux répétitions ont laissé une demande en attente lors de délais de connexion au broker entre Windows et WSL. Les essais initiaux ont laissé des enregistrements de démonstration préfixés `phase4-` dans les bases configurées.
## Diagnostic Windows–WSL

Lors des essais en échec, les clients AMQP signalaient des refus ou délais de connexion. Le port Windows `127.0.0.1:5672` était refusé, alors que RabbitMQ écoutait dans WSL. Le journal systemd montrait des arrêts et redémarrages du service. Le maintien d’un processus WSL au premier plan pendant les essais, avec le démarrage préalable de RabbitMQ, a stabilisé les deux validations consécutives.

Pour une session de développement, garder un terminal WSL ouvert et vérifier le service avec `systemctl is-active rabbitmq-server`. Relever l’adresse IPv4 de l’interface WSL avec `ip -4 route get 1.1.1.1` et renseigner cette adresse dans `RABBIT_HOST` côté Windows. Elle peut changer au redémarrage de WSL. Vérifier le port avec `Test-NetConnection -ComputerName <adresse-WSL> -Port 5672`. Le vhost et les identifiants doivent être configurés séparément.

Deux exécutions consécutives sur MySQL 8.0.46 et RabbitMQ 3.12.1 ont réussi directement sur l’adresse WSL. Chacune a vérifié PASS, FAIL, INCOMPLETE, le rejeu sans double évaluation, trois messages envoyés par outbox et les migrations Flyway d’évaluation V1 à V3. Les bases et vhosts temporaires ont été supprimés après chaque exécution.
