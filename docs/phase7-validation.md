# Validation de la phase 7

## Environnement et exécution

La validation locale utilise MySQL 8.0.46, Keycloak 26.4.7 et RabbitMQ 4.4.2 natif Windows avec Erlang/OTP 27.3.4.9 64 bits. La [matrice RabbitMQ](https://www.rabbitmq.com/docs/which-erlang) indique les versions Erlang prises en charge. Le broker écoute sur `127.0.0.1:5672`. Aucun environnement WSL n’est requis.

Les essais d’intégration utilisent des bases MySQL, un vhost RabbitMQ et des utilisateurs Keycloak temporaires. Le realm du dépôt est importé dans une instance de test. Les services Spring sont démarrés avec leurs paramètres de connexion de test. Les bases, le vhost et les utilisateurs temporaires sont supprimés à la fin. Les scripts des phases précédentes conservent leurs données métier de démonstration jusqu’au nettoyage des bases de test.

Le fichier `.env` local est ignoré par Git. Les identifiants doivent être chargés dans l’environnement des processus sans être enregistrés dans les exports Postman. Sous Windows, l’adresse Eureka locale `127.0.0.1` évite que le Gateway tente de résoudre un nom de machine indisponible.

## Résultats

| Contrôle | Résultat |
| --- | --- |
| `mvn -f backend/pom.xml clean verify` | Succès, 20 tests, 0 échec, 0 erreur, 0 ignoré. Les tests de persistance Maven ordinaires utilisent H2 par défaut. |
| Tests qualité sur MySQL réel | 3 tests réussis. Rollback vérifié après une modification invalide de brouillon. |
| N+1 des applications | 7 requêtes SQL avant, 3 après pour une page de 5 applications. Contenu et total identiques. |
| N+1 des politiques | 6 requêtes SQL avant, 1 après pour 5 politiques avec leurs règles. DTO identiques. |
| Services et migrations | Config, Eureka, Gateway et les trois services métier démarrés. Flyway valide et applique les migrations sur les bases MySQL de test. |
| Phase 4 | PASS vers `AWAITING_APPROVAL`, FAIL et INCOMPLETE vers `BLOCKED` via Gateway et RabbitMQ. |
| Phase 5 | 401, 403, rôles, accès directs, reprise Outbox ADMIN, propagation JWT par Feign, approbation, refus et interdiction d’auto-approbation vérifiés. |
| Phase 6 | Comparaison 80/90, recommandations, pagination, limite, échantillon vide, permissions et absence de mutation de l’historique vérifiés. |
| OpenAPI | Schéma Bearer JWT vérifié sur les trois services métier. |
| Collection Postman | Exécution automatisée avec Newman, 51 requêtes et 61 assertions, 0 échec. Les fichiers sont importables dans Postman Desktop. L’interface graphique n’a pas été vérifiée manuellement. |

## Mesure N+1 et transactions

`CatalogQualityTest` active les statistiques Hibernate, vide le contexte de persistance puis compte les instructions préparées lors du chargement et du mapping. Le test reproduit d’abord le chargement différé des collections. Pour les applications, la pagination et le comptage précèdent un chargement ciblé des tags de la page par `EntityGraph`. Pour les politiques, un `EntityGraph` charge les règles dans la requête de liste. La comparaison porte sur les mêmes données.

Le test de transaction tente de modifier un brouillon avec deux règles de même métrique. Après rejet, il vérifie que le seuil et l’exigence d’approbation ont conservé leurs valeurs précédentes.

Pour reproduire ces mesures sur MySQL, fournir `RG_NPLUS1_URL` vers une base vide et isolée ainsi que `DB_USERNAME` et `DB_PASSWORD` dans l’environnement du processus, puis exécuter

~~~powershell
mvn -f backend/pom.xml -pl application-service -am '-Dtest=CatalogQualityTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
~~~

Sans `RG_NPLUS1_URL`, le test utilise la configuration de test H2. Les tests d’intégration des phases précédentes nécessitent les services réels démarrés et les paramètres décrits dans le README. La collection Postman crée des données de démonstration et requiert trois comptes distincts.
