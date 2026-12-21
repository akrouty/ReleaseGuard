# JEE — Spring Boot et architecture microservices

## Synthèse des notions étudiées en classe (TP1 à TP8)

**Module :** Développement Backend II — 5ème année Génie Logiciel, EPI Sousse, 2026–2027.  
**Objectif de ce document :** inventorier les notions du cours et des TP, conserver le fil conducteur entre les leçons et fournir un référentiel pour les révisions et le futur mini-projet. Ce n'est ni le rapport du mini-projet, ni son implémentation.

Les TP font évoluer une application de rendez-vous médicaux : d'abord un backend monolithique avec une base relationnelle, puis un système distribué et sécurisé. Cette application est l'exemple pédagogique du cours ; le mini-projet doit utiliser un autre domaine métier.

## 1. Vue d'ensemble du module

| Support | Sujet | Compétences principales |
|---|---|---|
| TP1 | Introduction à Spring Boot | Maven, couches, REST, JPA, MySQL, IoC, CRUD, Swagger |
| TP2 | DTO et Mapper | Séparation entité/API, associations, conversion et validation métier |
| TP3 | Flyway et optimisation | Migrations SQL, N+1, transactions, pagination |
| TP4 | Spring Security et JWT | Authentification locale, utilisateurs et rôles, jetons, autorisation |
| TP5 | Keycloak | IAM, OAuth2, OpenID Connect, rôles, Resource Server |
| Cours Microservices | Architecture distribuée | Monolithe, autonomie, Gateway, Discovery, Config, communications |
| TP6 — partie 1 | Introduction aux microservices | Découpage, bases séparées, Gateway dynamique, Eureka |
| TP6 — partie 2 | Communication synchrone | OpenFeign, références par ID, Config Server |
| TP7 | Communication asynchrone | RabbitMQ, événements, producteur, consommateur |
| TP8 | Sécurisation des microservices | Keycloak, JWT, protection au niveau du Gateway, rôles |

---

## 2. TP1 — Introduction à Spring Boot

**Source :** `TP1(2).pdf`, pages 1–10.

### 2.1. Spring Boot et environnement de développement

- Spring Boot est une extension de l'écosystème Spring qui simplifie la création d'applications Java web et d'API REST grâce aux starters et à l'autoconfiguration.
- Spring Initializr (`start.spring.io`) génère la structure initiale et les dépendances du projet.
- Maven gère les dépendances, le build et le fichier `pom.xml` (Project Object Model).
- Un serveur web intégré, Tomcat dans l'exemple MVC, permet de lancer l'application sans installer un serveur d'applications externe.
- La classe principale Spring Boot est le point d'entrée de l'application.
- `application.properties` ou `application.yml` portent les paramètres de configuration : port, datasource, options JPA, etc.
- Environnement utilisé en cours : IntelliJ IDEA, Java, Spring Boot, Maven, MySQL.

### 2.2. Architecture en couches

```text
Client HTTP (Swagger / Postman / interface utilisateur)
                      |
            Controller REST
             Présentation
                      |
                 Service
               Logique métier
                      |
               Repository
               Persistance
                      |
             JPA / Hibernate
                      |
                  MySQL
```

| Couche/composant | Responsabilité | Éléments du TP |
|---|---|---|
| Présentation | Traiter les requêtes et construire les réponses HTTP | `controller`, `@RestController` |
| Métier | Appliquer les règles, contrôles et traitements | `service`, interfaces `IService...`, classes `Service...`, `@Service` |
| Persistance | Lire et enregistrer les données sans exposer les détails SQL à la couche métier | `repository`, `JpaRepository<T, ID>` |
| Modèle de données | Représenter les objets persistants et leurs associations | `entities`, annotations JPA |

Le TP présente également MVC et les vues Thymeleaf comme possibilité pour une application web ; les exercices portent principalement sur les contrôleurs REST.

### 2.3. Spring Data JPA, Hibernate et MySQL

- ORM (Object Relational Mapping) : traduction entre les objets Java et les données relationnelles.
- JPA : API de persistance ; Hibernate en est l'implémentation ORM utilisée dans le projet.
- `@Entity`, `@Id`, `@GeneratedValue`, `@Column` : définition du modèle persistant et de ses contraintes.
- `@ManyToOne` : association unidirectionnelle du rendez-vous vers un patient et un médecin. Les identifiants sont traduits en clés étrangères dans la base du monolithe.
- `LocalDateTime` et `@JsonFormat` : gestion et représentation JSON des dates/heures.
- Lombok : `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor` réduisent le code répétitif.
- Le repository hérite des méthodes CRUD (`save`, `findAll`, `findById`, `deleteById`, etc.) via `JpaRepository`.
- Le TP démarre avec la génération du schéma via Hibernate ; celle-ci sera remplacée par Flyway au TP3.

### 2.4. IoC et injection de dépendances (DI)

- Inversion of Control : le conteneur Spring gère les objets de l'application (beans) et leurs dépendances.
- Injection par constructeur : le service reçoit le repository, le contrôleur reçoit le service, sans avoir à les instancier directement avec `new`.
- L'utilisation d'interfaces de services et du pattern Repository favorise un couplage faible et une séparation claire des responsabilités.

### 2.5. API REST et HTTP

- `@RestController` : expose des endpoints REST. Les objets retournés sont généralement sérialisés en JSON.
- `@RequestMapping` : chemin commun ; `@GetMapping` et `@PostMapping` : opérations HTTP spécifiques.
- `@PathVariable` : valeur intégrée dans le chemin ; `@RequestParam` : paramètre de requête ; `@RequestBody` : données du corps de requête.
- `ResponseEntity<?>` : contrôle du contenu, des en-têtes et du statut HTTP, au lieu d'une réponse `200` systématique.
- Les réponses illustrées sont notamment `200 OK`, `201 Created`, `404 Not Found`, `409 Conflict`. Le TP demande aussi `302` pour une recherche réussie par téléphone ; dans une API REST classique, `200` est normalement approprié pour une ressource retournée et `302` correspond à une redirection.
- Documentation OpenAPI/Swagger grâce à Springdoc : interface de test des endpoints, documentation des réponses via `@ApiResponses` et `@ApiResponse`, éventuellement du contenu JSON/texte attendu.

### 2.6. Requêtes dérivées et logique métier

- Spring Data JPA génère une requête à partir du nom d'une méthode repository (`findBy...`, `findAllBy...`).
- Exemple du TP : rechercher un rendez-vous par identifiant du patient/médecin et date/heure.
- Avant un ajout, le service vérifie qu'aucun rendez-vous du patient ou du médecin ne se trouve au même créneau.
- Autres exercices : rechercher les rendez-vous d'une date, convertir la date fournie par le client, rechercher un patient par son numéro de téléphone.

**Travail réalisé dans le parcours du TP :** créer les entités `Patient`, `Medecin`, `Rdv`, leurs repositories, services et contrôleurs, exposer et documenter les API, puis appliquer les règles métier et personnaliser les réponses HTTP.

---

## 3. TP2 — Pattern DTO (Data Transfer Object)

**Source :** `TP2(2).pdf`, pages 1–3.

### 3.1. Pourquoi un DTO ?

Une entité JPA définit la représentation persistante ; un DTO définit les données qui circulent entre la couche présentation et la couche métier. Il n'est pas une entité et ne porte pas la logique métier principale.

```text
JSON <-> Controller <-> DTO <-> Service / Mapper <-> Entity <-> Repository <-> BD
```

- Le DTO permet de ne pas exposer directement le modèle interne et ses champs sensibles.
- Il réduit les données inutiles et évite que chaque changement de schéma devienne automatiquement un changement de contrat d'API.
- Le mapper effectue explicitement les conversions entité vers DTO et DTO vers entité.

### 3.2. Associations et exemple du TP

- Ajout de l'entité `Maladie` (`id`, `nom`, `description`), avec `nom` unique et non nul.
- Association `@ManyToMany` entre `Patient` et `Maladie` : un patient peut avoir plusieurs maladies ; une maladie peut être associée à plusieurs patients. Une table de liaison matérialise l'association.
- Le `PatientDTO` expose les informations utiles du patient et uniquement les noms des maladies, au lieu des entités complètes.
- `PatientMapper`, annoté `@Component`, est un bean injectable.
- Méthodes du mapper : `toEntity(PatientDTO)`, `toDTO(Patient)`, `toDTOList(List<Patient>)`.

### 3.3. Adaptation des couches

- `ServicePatient` injecte le mapper et manipule les DTO en entrée/sortie des méthodes utilisées par le contrôleur.
- Exemples de méthodes : `addPatient`, `getAllPatients`, `getPatientById`, `addMaladieToPatient`.
- Ajouter une maladie exige de vérifier l'existence du patient et de la maladie ainsi que l'absence de doublon dans l'association.
- Recherche des patients par nom de maladie après vérification de l'existence de la maladie.
- Test des endpoints : les réponses doivent être conformes au DTO, pas à l'entité JPA brute.

**À retenir :** DTO = contrat de données ; Entity = modèle persistant ; Mapper = transformation ; Service = règles métier.

---

## 4. TP3 — Flyway et optimisation des accès à la base

**Source :** `TP3.pdf`, pages 1–8.

### 4.1. Flyway : migrations de base de données

- Flyway versionne le schéma SQL et applique les migrations manquantes au démarrage.
- Les scripts sont placés dans `src/main/resources/db/migration`.
- Convention : `V<version>__<description>.sql` (deux underscores).
- `flyway_schema_history` enregistre les migrations exécutées et leurs checksums.
- Une migration déjà appliquée ne doit pas être modifiée ; une évolution doit être enregistrée dans une nouvelle migration.
- `spring.jpa.hibernate.ddl-auto=validate` : Flyway construit/évolue le schéma ; Hibernate vérifie sa compatibilité avec les entités. Ce mécanisme remplace `ddl-auto=update` pour maîtriser les changements, notamment renommages, contraintes et colonnes ajoutées.

Migrations étudiées :

| Migration | Rôle dans le TP |
|---|---|
| `V1__create_table_medecin_patient_rdv.sql` | Création des tables initiales et relations |
| `V2__create_table_maladie.sql` | Ajout des maladies et de la table d'association |
| `V3__ajout_attribut_prix.sql` | Ajout de `prixConsultation` |
| `V4__creation_appuser_approle.sql` | Ajout de la sécurité au TP4 |

Dans l'architecture distribuée, chaque microservice fonctionnel gère ses propres migrations et sa propre base.

### 4.2. Problème N+1 Queries

- Exemple : une requête charge N patients, puis N requêtes supplémentaires chargent les maladies patient par patient.
- Détection par les logs SQL : `spring.jpa.show-sql=true` et `spring.jpa.properties.hibernate.format_sql=true`.
- Solutions étudiées :
  1. `JOIN FETCH` avec une requête JPQL afin de charger explicitement les associations nécessaires.
  2. `@EntityGraph(attributePaths = ...)` pour indiquer quelles associations charger.
  3. Batch fetching : `@BatchSize(size = 20)` ou `spring.jpa.properties.hibernate.default_batch_fetch_size=20` regroupe plusieurs chargements.
- Choisir l'approche selon les relations et les données réellement nécessaires ; éviter de tout charger sans raison.

### 4.3. Transactions

- `@Transactional` sur une méthode ou une classe service définit une frontière transactionnelle.
- Les écritures liées doivent être traitées comme une unité logique : validation ou rollback lorsque les conditions de rollback sont remplies.
- Exemple pédagogique : ajouter une commande, ses lignes, mettre à jour le stock, éventuellement générer une alerte.
- Dans un système distribué, une transaction JPA locale ne rend pas automatiquement atomiques les écritures sur plusieurs bases ni la publication d'un message RabbitMQ.

### 4.4. Pagination et tri

- `Pageable`, `PageRequest`, `Page<T>`, `Sort` dans `org.springframework.data.domain`.
- `PageRequest.of(page, size, Sort.by("id").ascending())` définit une fenêtre de résultats avec un ordre stable.
- `findAll(pageable)` utilise directement la pagination disponible dans `JpaRepository`.
- `Page<Entity>.map(mapper::toDTO)` permet de conserver la pagination en convertissant les objets.
- Première page : index `0`. Métadonnées : `content`, `totalElements`, `totalPages`, `size`, `number`, `first`, `last`.
- Exercice : utiliser un DTO de réponse pour masquer les métadonnées de pagination lorsque le contrat ne demande que le contenu.

---

## 5. TP4 — Sécuriser les API REST avec Spring Security et JWT

**Source :** `TP4.pdf`, pages 1–13.

### 5.1. Authentification et autorisation

| Concept | Question | Exemple |
|---|---|---|
| Authentification | Qui est l'utilisateur ? | Identifiant et mot de passe valides |
| Autorisation | Que peut-il faire ? | Rôle `ADMIN` ou `USER` |

- `401 Unauthorized` : authentification absente ou invalide.
- `403 Forbidden` : authentification présente mais droits insuffisants.
- `200`/`201` : opération autorisée et réussie, selon sa nature.

### 5.2. Architecture Spring Security

```text
Requête -> Authentication Filter -> AuthenticationManager
                              -> AuthenticationProvider
                                 -> UserDetailsService + PasswordEncoder
                              -> résultat et SecurityContext
```

- `AuthenticationManager` coordonne l'authentification.
- `AuthenticationProvider` implémente la stratégie d'authentification.
- `UserDetailsService` charge les détails de l'utilisateur, ici depuis MySQL.
- `PasswordEncoder` vérifie le mot de passe ; BCrypt réalise un hachage destiné au stockage des mots de passe.
- `@Configuration` et `@Bean` déclarent des composants gérés par Spring.

### 5.3. JWT : JSON Web Token

Un JWT signé contient généralement trois segments séparés par des points : `header.payload.signature`.

- Header : type et algorithme, par exemple HS512 dans le TP.
- Payload : claims tels que `sub` (identité), `iat` (émission), `exp` (expiration), rôles/autorités.
- Signature : vérifie l'intégrité et l'authenticité du jeton selon la clé et l'algorithme utilisés.
- Précision : un JWT signé standard n'est pas nécessairement chiffré et son payload peut être lu ; il ne faut pas y mettre de mot de passe ou de donnée secrète.
- En mode `STATELESS`, le serveur ne s'appuie pas sur une session HTTP pour identifier l'utilisateur à chaque requête.
- Le client transmet le jeton par `Authorization: Bearer <token>`.

### 5.4. Mise en place d'une sécurité locale

- `AppUser` (`id`, `username`, `email`, `password`) et `AppRole` (`id`, `role`) reliés par `@ManyToMany` ; username et rôle uniques et non nuls.
- Migration Flyway : tables utilisateurs, rôles et liaison.
- `AppUserRepository`, `AppRoleRepository` : recherches par username et rôle.
- `IServiceAuthentication`, `ServiceAuthentication` : création des utilisateurs et rôles, contrôle d'unicité, hachage des mots de passe, affectation des rôles.
- `UserDetailsServiceImp` : implémente `loadUserByUsername`.
- `AuthenticationController` : actions d'ajout utilisateur/rôle et d'affectation de rôle.
- `SecurityController` : `/auth/login` authentifie puis génère un JWT, `/auth/profile` retourne les informations de l'utilisateur authentifié.
- `SecurityConfig` : `SecurityFilterChain`, `SessionCreationPolicy.STATELESS`, règles `permitAll` pour les endpoints publics et authentification du reste, `AuthenticationManager`, `JwtEncoder`, `JwtDecoder`, vérification de la signature et du jeton.
- Dans le TP, le secret HMAC est une clé de configuration ; pour un dépôt public, aucun secret réel ne doit être versionné.
- Désactivation de CSRF dans le contexte d'une API stateless utilisant des Bearer tokens comme au TP ; ne pas généraliser à une application authentifiée par cookies.
- Dépendances : Spring Security et OAuth2 Resource Server.

### 5.5. Protection des opérations et tests

- `@EnableWebSecurity` active la configuration de sécurité web.
- `@EnableMethodSecurity` et `@PreAuthorize` permettent une protection au niveau des méthodes selon les authorities ; exemple étudié : `SCOPE_ROLE_USER`.
- L'utilisateur `USER` peut consulter des rendez-vous mais n'a pas le droit d'en créer ; `ADMIN` peut effectuer les opérations autorisées.
- Les endpoints d'administration utilisateurs/rôles doivent être limités au rôle ADMIN.
- Intégration Swagger/OpenAPI : définition d'un `SecurityScheme` HTTP Bearer/JWT et ajout d'un `SecurityRequirement`, puis bouton Authorize pour tester les API sécurisées.

---

## 6. TP5 — Sécuriser des API REST avec Keycloak

**Source :** `TP5.pdf`, pages 1–17.

### 6.1. Externalisation de la sécurité

Keycloak est un serveur IAM (Identity and Access Management) qui centralise la gestion des identités, des droits et des jetons. Contrairement au TP4, l'application métier ne gère pas elle-même les mots de passe des utilisateurs ni l'émission des JWT.

- SSO (Single Sign-On), utilisateurs/rôles, intégration LDAP/Active Directory, fournisseurs d'identité externes, gestion de compte et MFA.
- OAuth2 : délégation d'autorisation et accès aux ressources protégées à l'aide d'un access token.
- OpenID Connect (OIDC) : couche d'identité construite au-dessus d'OAuth2 ; l'ID token renseigne l'identité, tandis que l'access token est destiné à l'accès aux API.
- SAML 2.0 est cité parmi les protocoles supportés par Keycloak ; il ne constitue pas le protocole des exercices.

### 6.2. Configuration Keycloak en local

- Démarrage avec `kc.bat start-dev` et console d'administration sur `http://localhost:8080` ; environnement de développement seulement.
- Realm : espace isolé regroupant les utilisateurs, clients et rôles (`springdev-realm` dans le TP).
- Client : application enregistrée auprès du serveur d'identité (`medical-client`).
- Création des utilisateurs `user1` et `admin`, définition de leurs credentials.
- Realm roles : `USER`, `ADMIN` ; client roles : `client_user`, `client_admin`.
- Role mapping et association entre les rôles du realm et les rôles du client.
- Configuration des URL de redirection, origins, paramètres de login et durée de vie de l'access token.
- Découverte OIDC : document de configuration du realm contenant l'issuer et le token endpoint.
- Les réglages permissifs du TP (mode développement, SSL désactivé, origin générique) ne sont pas des réglages de production.

### 6.3. Application Spring Boot en Resource Server

- L'application expose `helloUser`, `helloAdmin` et `/profile` dans `DemoController`.
- Elle valide les access tokens issus du realm Keycloak via OAuth2 Resource Server ; l'issuer permet d'identifier l'émetteur de confiance.
- `TokenConverterProperties` : propriétés externalisées via `@ConfigurationProperties` (`resourceId`, `principalAttribute`).
- `KeycloakJwtTokenConverter` : convertit `Jwt` vers `JwtAuthenticationToken`, extrait les rôles du client (`resource_access`, `roles`) et construit les `GrantedAuthority` avec les autorités déjà extraites des scopes.
- `GlobalSecurityConfiguration` : `SecurityFilterChain`, requêtes authentifiées, sessions stateless et convertisseur JWT.
- `@PreAuthorize` vérifie les rôles adéquats de chaque action.

### 6.4. Cycle d'authentification testé

```text
Client -> Keycloak (token endpoint) -> access token JWT
Client -> API Spring Boot + Bearer token -> validation JWT -> contrôle du rôle
```

- Postman ou cURL pour demander un jeton dans le TP via `grant_type=password`, `client_id`, `username`, `password`.
- Réutilisation du JWT dans `/profile` et les API autorisées ; test d'un rôle insuffisant.
- Le flux password est étudié dans un environnement de TP, mais pour une nouvelle interface utilisateur moderne on privilégie normalement Authorization Code avec PKCE plutôt que transmettre directement le mot de passe à l'application.

**Différence essentielle TP4/TP5 :** TP4 = gestion et génération du JWT dans Spring Boot ; TP5 = génération et gestion des identités par Keycloak, Spring Boot valide le jeton et applique les droits.

---

## 7. Cours — Architecture microservices

**Source :** `Les Microservices.pdf`, pages 1–25.

### 7.1. Monolithe vs microservices

| Critère | Monolithe | Microservices |
|---|---|---|
| Organisation | Une application regroupant les fonctionnalités | Services autonomes organisés par responsabilité métier |
| Déploiement | Application déployée comme un bloc | Déploiement indépendant par service |
| Données (modèle du cours) | Base commune | Base propre à chaque service fonctionnel |
| Évolution | Changements potentiellement liés | Développement et évolution indépendants, avec contrats d'API |
| Scalabilité | Réplication de l'ensemble | Réplication ciblée des services les plus sollicités |
| Complexité | Plus simple à démarrer | Découverte, réseau, configuration, sécurité, erreurs distribuées |

Un microservice n'est pas simplement une classe ou un package : c'est une application/service autonome, avec sa responsabilité fonctionnelle et ses propres composants. L'isolation limite certains impacts de panne, mais une communication synchrone peut tout de même échouer lorsqu'un service dépendant est indisponible.

### 7.2. Services techniques étudiés

- **Gateway (Spring Cloud Gateway)** : point d'entrée des clients, routage des requêtes vers les services, possibilité de filtres, sécurité et répartition de charge.
- **Discovery Service (Eureka)** : registre des instances ; chaque service peut s'enregistrer avec son nom, son adresse et son port ; les autres recherchent une instance via ce registre.
- **Config Service (Spring Cloud Config Server)** : source centralisée des configurations des services. Le cours présente aussi leur gestion de versions et l'actualisation dynamique comme possibilités ; le TP utilise surtout l'import au démarrage.

### 7.3. Modèles de communication

- **Synchrone :** le service demande une information à un autre et attend une réponse. Modèles cités : REST, SOAP, GraphQL. Le TP implémente REST avec OpenFeign.
- **Asynchrone :** un producteur publie un message via un broker ; le consommateur le traite ensuite sans réponse immédiate exigée. Outils cités : RabbitMQ, ActiveMQ, Kafka. Le TP implémente RabbitMQ.

---

## 8. TP6 — Partie 1 : construire une architecture microservices

**Source :** `TP6.pdf`, pages 1–9.

### 8.1. Découpage de l'ancien monolithe

Un projet parent IntelliJ, `ms-app-medical`, contient plusieurs modules Spring Boot lancés séparément.

| Module | Type | Responsabilité dans le TP | Base / port indiqué |
|---|---|---|---|
| `patient-service` | Fonctionnel | Patients et maladies, DTO/mapper | `bd-patient`, 8081 |
| `medecin-service` | Fonctionnel | Médecins | `bd-medecin`, 8082 |
| `gateway-service` | Technique | Passerelle et routage | 8888 |
| `discovery-service` | Technique | Registre Eureka | 8761 |
| `config-service` | Technique | Configuration centralisée | Pas de BD métier |

Chaque service fonctionnel récupère les couches `entity`, `repository`, `service`, `controller` et, lorsqu'utilisés, `dto` et `mapper` de l'ancien projet. Les services fonctionnels utilisent Spring Web, Spring Data JPA, MySQL Driver, Lombok, Eureka Discovery Client, Spring Boot Actuator, Config Client, Flyway et Swagger/OpenAPI.

### 8.2. Gateway statique puis dynamique

- Une route contient un identifiant, une URI de destination, des predicates (conditions `Path`, `Host`, `Method`, temps, etc.) et éventuellement des filters (modification de headers, paramètres, requêtes/réponses).
- Routage statique : la destination est fixée explicitement dans la configuration. Exemple du TP : `/api/patient/**` redirigé vers le service sur le port 8081.
- Le routage dynamique remplace les adresses fixes par la recherche d'un service enregistré dans Eureka. Au lieu d'une route spécifique à une adresse, le Gateway résout le service par son nom ; une URI de type `lb://patient-service` illustre cette logique.
- Le TP teste notamment `http://localhost:8888/PATIENT-SERVICE/api/patient/`, avec possibilité de passer les noms de services en minuscules.

### 8.3. Service Discovery avec Eureka

- Dépendances : Eureka Server dans `discovery-service`, clients Eureka dans les autres services concernés.
- `@EnableEurekaServer` dans la classe de démarrage du serveur Discovery.
- D'abord, désactivation temporaire de la découverte et du Config Client pour tester les modules indépendants.
- Puis lancement du serveur Eureka, activation de l'enregistrement et vérification du registre à `http://localhost:8761`.
- Les services communiquent à travers leur nom logique et le registre, sans dépendre d'une adresse IP fixe dans le code métier.
- Le projet inclut Spring Boot Actuator pour fournir des informations de santé/monitoring des applications.

---

## 9. TP6 — Partie 2 : OpenFeign et Config Server

**Source :** `TP6 partie2.pdf`, pages 1–6.

### 9.1. Troisième microservice fonctionnel

- Ajout de `rdv-service`, base `bd-rdv`, port 8083, avec ses couches, migrations et API.
- Les relations JPA directes `Rdv -> Patient` et `Rdv -> Medecin` du monolithe sont remplacées par `patientId` et `medecinId`.
- Ces ID référencent des objets possédés par d'autres services ; il ne s'agit pas de clés étrangères SQL imposées entre les bases indépendantes.
- Les classes Java non persistantes `Patient` et `Medecin` dans le package `model` représentent les données obtenues à distance.
- Des attributs annotés `@Transient` dans `Rdv` permettent d'afficher les informations distantes sans créer de colonnes correspondantes dans la base des rendez-vous.

### 9.2. OpenFeign : communication synchrone déclarative

- OpenFeign permet de déclarer des appels REST entre services sous forme d'interfaces Java.
- `@EnableFeignClients` active les clients Feign dans le service consommateur.
- `@FeignClient(name = "medecin-service")` : identification du service cible par son nom logique.
- `MedecinRestClient` et `PatientRestClient` déclarent les méthodes GET par ID (même chemin que le contrôleur REST cible).
- `rdv-service` injecte ces interfaces et les utilise lors de la récupération d'un rendez-vous ou de la liste des rendez-vous pour enrichir les réponses avec les informations du patient/médecin.
- Les microservices cibles doivent exposer leurs propres endpoints de recherche par ID.

```text
Client -> Gateway -> rdv-service -> BD Rdv (patientId, medecinId)
                          |
                          +-> OpenFeign -> patient-service -> BD Patient
                          +-> OpenFeign -> medecin-service -> BD Medecin
                     Réponse enrichie à partir des données distantes
```

Le futur mini-projet peut utiliser ce mécanisme pour une validation d'existence, un référencement ou l'enrichissement d'une réponse. Il faut justifier le besoin métier ; une communication artificielle ne suffit pas à expliquer le découpage.

### 9.3. Spring Cloud Config Server

- `@EnableConfigServer` active le serveur central de configuration.
- Le TP place les configurations spécifiques des services dans le répertoire `configurations` sous les ressources de `config-service`.
- Exemple : `patient-service.properties`, contenant les propriétés destinées à `patient-service`.
- Spring Cloud Config Client importe la configuration au démarrage (via `spring.config.import`), en s'appuyant sur le nom de l'application.
- Ports, datasource et paramètres Discovery peuvent être centralisés. Les secrets réels ne doivent pas être écrits dans des fichiers destinés à GitHub public.
- Ordre de démarrage enseigné dans la partie 2 : Config -> Discovery -> Gateway -> Medecin -> Patient -> Rdv.

---

## 10. TP7 — Communication asynchrone avec RabbitMQ

**Source :** `TP7.pdf`, pages 1–9.

### 10.1. Broker et événements

RabbitMQ est un broker de messages. Il sert d'intermédiaire pour permettre à des applications d'échanger des messages sans attendre le traitement immédiat du service destinataire.

```text
Producer -> Exchange -- (Routing key + Binding) --> Queue -> Consumer
```

| Concept | Rôle |
|---|---|
| Producer | Publie un événement ou un message |
| Exchange | Route les messages vers les queues selon les règles |
| Routing key | Information utilisée pour sélectionner le routage |
| Binding | Liaison/règle entre exchange et queue |
| Queue | Conserve les messages en attente |
| Consumer | Reçoit et traite les messages |

RabbitMQ permet un découplage temporel entre producteur et consommateur. La durabilité, l'acquittement, les reprises en cas d'erreur et leur fiabilité effective dépendent de la configuration, pas seulement de la présence d'un broker.

### 10.2. Comparaison REST / RabbitMQ

| REST synchrone | RabbitMQ asynchrone |
|---|---|
| Une requête, une réponse attendue | Publication d'un message traité ultérieurement |
| Dépendance à la disponibilité du destinataire lors de l'appel | Le destinataire peut être temporairement indisponible ; un message routé peut rester dans la queue |
| Vérifier une référence, obtenir un résultat immédiat | Notifier un événement, déclencher un traitement différé |

### 10.3. Intégration Spring Boot dans le TP

- RabbitMQ lancé via Docker, avec port AMQP `5672` et console de gestion `15672`.
- Commande du TP : `docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management`.
- Dépendance Spring for RabbitMQ ; `RabbitTemplate` publie les messages et `@RabbitListener` les consomme.
- Producteur : `rdv-service` crée un `RdvEvent` lors de l'ajout d'un rendez-vous et le publie via `RabbitTemplate`.
- Consommateur : nouveau module `notification-service`, avec la même structure `RdvEvent` pour interpréter le message.
- `RabbitConfig` définit les noms d'exchange et de routage, ainsi que les beans Exchange, Queue, Binding et le convertisseur JSON.
- `RdvNotificationListener` reçoit l'événement et l'affiche dans la console pour le démonstrateur du TP.
- Test : vérifier l'exchange et la queue dans l'interface de gestion RabbitMQ, créer un rendez-vous avec Postman et observer le traitement côté consommateur.

**Attention pour le mini-projet :** si un service de notification est retenu, une simple ligne de console ne sera pas suffisante. Le professeur demande une action utile, comme l'envoi d'un message ou la création d'une notification persistante.

---

## 11. TP8 — Sécurisation de l'application microservices avec Keycloak

**Source :** `TP8.pdf`, pages 1–6.

### 11.1. Architecture de sécurité étudiée

Le client obtient un jeton de Keycloak et l'envoie au Gateway, qui vérifie l'authentification avant de transmettre la demande aux services fonctionnels.

```text
                           Keycloak
                     émission du JWT / OIDC
                          ^       |
                          |       v
Client ----------------------- access token
  |
  | HTTP + Authorization: Bearer <token>
  v
Gateway (Resource Server, validation JWT)
  |
  +-> patient-service
  +-> medecin-service
  +-> rdv-service
```

### 11.2. Configuration du serveur d'identité

- Création d'un realm `springboot-ms-medical`, d'un client `ms-medical-auth` et configuration de l'URL du Gateway.
- Client authentifié auprès du serveur Keycloak par client ID et client secret pour le flux de démonstration du TP.
- Récupérer l'issuer et le token endpoint grâce à la configuration OIDC du realm.
- Le client secret sert à identifier une application confidentielle ; ce mécanisme, pris seul, ne représente pas un login utilisateur avec ses rôles.

### 11.3. Configuration du Gateway

- Ajout de Spring Security/OAuth2 Resource Server afin de valider les jetons et protéger les ressources.
- Le TP ajoute WebFlux pour le modèle réactif non bloquant au niveau de la passerelle ; la configuration de sécurité doit correspondre au modèle Gateway/WebFlux choisi.
- Paramétrage de l'issuer du JWT dans les propriétés du Gateway, création d'une classe `SecurityConfig`.
- Sans JWT, l'accès à la liste des patients via le Gateway retourne `401`. Avec un JWT valide dans l'en-tête Bearer, la requête est acceptée.
- Travail personnel du TP : implémenter l'autorisation à partir des rôles attribués à des utilisateurs. La distinction authentication/authorization et le mapping des rôles étudiés au TP5 doivent donc être réutilisés.

**Point d'architecture à retenir :** la protection au Gateway est le modèle enseigné ; il faudra aussi éviter qu'un client externe contourne les règles en appelant directement les ports des services métier. La stratégie exacte sera décidée lors de la conception du projet.

---

## 12. Architecture finale du parcours pédagogique

```mermaid
flowchart TD
    C[Client HTTP] -->|Authentification| K[Keycloak]
    K -->|JWT| C
    C -->|Requête REST + Bearer token| G[Gateway Service]
    G -. Découverte / routage dynamique .-> D[Discovery Service - Eureka]
    G --> P[Patient Service]
    G --> M[Medecin Service]
    G --> R[Rdv Service]
    P --> BP[(BD Patient)]
    M --> BM[(BD Medecin)]
    R --> BR[(BD Rdv)]
    R -->|REST / OpenFeign| P
    R -->|REST / OpenFeign| M
    R -->|Événement RdvEvent| Q[RabbitMQ]
    Q --> N[Notification Service]
    F[Config Service] -. configuration .-> D
    F -. configuration .-> G
    F -. configuration .-> P
    F -. configuration .-> M
    F -. configuration .-> R
```

Il s'agit d'une synthèse des TP, et non du diagramme imposé au futur mini-projet. Le service de notification est le module ajouté au TP7 ; les trois bases métier et le service de notification coexistent avec les trois services techniques.

## 13. Carte des technologies et notions à maîtriser

| Technologie / concept | À quoi sert-elle dans cette matière ? |
|---|---|
| Java, Spring Boot, Maven | Construire et exécuter les backends et gérer leurs dépendances |
| Spring Web / REST / JSON | Exposer les opérations métier sous forme d'API HTTP |
| Spring Core (IoC/DI) | Laisser le conteneur gérer les beans et leurs dépendances |
| Spring Data JPA / Hibernate | Manipuler les entités persistantes et leurs relations |
| MySQL | Stockage relationnel |
| Lombok | Générer les méthodes Java répétitives |
| DTO / Mapper | Définir et transformer les données exposées par les API |
| Flyway | Gérer et reproduire les modifications du schéma de BD |
| JPQL / EntityGraph / batch fetching | Optimiser le chargement des associations et réduire N+1 |
| `@Transactional` | Encadrer les opérations atomiques locales en base |
| Pagination / Sort | Limiter et ordonner les listes retournées |
| Swagger / OpenAPI / Postman | Documenter et tester les contrats HTTP |
| Spring Security | Authentification et autorisation |
| JWT / BCrypt | Jetons signés et hachage de mots de passe (deux mécanismes distincts) |
| Keycloak / OAuth2 / OIDC | Externaliser la gestion des identités, jetons et rôles |
| Spring Cloud Gateway | Exposer un point d'entrée et router les requêtes |
| Eureka | Enregistrer et découvrir les services |
| Spring Cloud Config | Centraliser leurs configurations |
| Actuator | Exposer des indicateurs de santé et de suivi technique |
| OpenFeign | Effectuer des appels REST synchrones entre services |
| RabbitMQ / Spring AMQP | Publier et consommer des événements asynchrones |
| Docker | Démarrer RabbitMQ dans le TP7, sans installation directe du broker |
| Git / GitHub | Versionner et déposer le code du projet |

---

## 14. Annexes — Exigences du mini-projet à conserver pour l'étape suivante

Cette section est un inventaire du cahier des charges fourni, pas une proposition de sujet ou une décision de conception.

### 14.1. Exigences techniques explicites

- Spring Boot **4.2.0**, version demandée dans les recommandations (la compatibilité exacte des dépendances sera vérifiée au moment de l'implémentation).
- Architecture comportant au minimum **3 microservices fonctionnels**, chacun gérant au moins une entité métier différente des entités des TP.
- Les **3 services techniques obligatoires** : Gateway, Discovery et Config ; routage Gateway **dynamique**.
- Migrations Flyway dans tous les microservices fonctionnels.
- Au moins une communication synchrone entre deux microservices.
- Au moins une communication asynchrone **avec RabbitMQ** (l'énoncé le demande ; les recommandations évoquent aussi Kafka, mais RabbitMQ satisfait les deux documents).
- Au moins un microservice applique DTO entre présentation et métier.
- Sécurisation JWT à travers un microservice de sécurité ou Keycloak associé au Gateway ; pas d'obligation d'implémenter simultanément les deux stratégies.
- Tous les concepts du module doivent être intégrés, selon les recommandations : prévoir notamment les règles métier, les relations locales pertinentes, la gestion des erreurs HTTP, la documentation, les transactions, la pagination et une optimisation d'accès aux données justifiée. Les technologies répondant au même besoin (par exemple les solutions alternatives de N+1) ne doivent pas être empilées artificiellement : leur choix reste à justifier.
- Si un service de notification est choisi, il doit effectuer un vrai traitement (notification créée, email ou autre), au-delà d'un affichage console.
- Code organisé et suffisamment commenté ; originalité du sujet et apport personnel valorisés. L'usage de l'IA est autorisé et recommandé par l'enseignant.

### 14.2. Sujets à éviter absolument selon le professeur

- Gestion de bibliothèque ; gestion d'événements ; rendez-vous médicaux.
- Gestion bancaire (client/compte/opérations) ; gestion de dépenses/revenus.
- Stades, équipes, matchs, tournois ; salles de sport.
- Stages, étudiants, entreprises, candidatures.
- Location de voiture/appartement ou autres locations ; réservations d'hôtel.
- E-commerce ; e-learning (cours, inscription, apprenants).

### 14.3. Livrables, évaluation et dates

- Travail en monôme.
- Dépôt Classroom au plus tard le **31 décembre 2026 à 23 h 59** : un fichier texte avec lien vers le dépôt GitHub public du code complet et un rapport technique détaillé en PDF. Ne pas uploader directement le code source sur Classroom.
- Rapport : page de garde, description des entités et associations avec diagramme de classes (au moins 3 entités métier), justification et réalisation de la communication synchrone, description du broker/producteur/consommateur et de la communication asynchrone, stratégie de sécurité et explication de l'inscription, connexion, génération/utilisation JWT selon le choix retenu.
- Barème : démonstration fonctionnelle 10/20 ; rapport 6/20 ; code source 4/20. La note du code dépend d'une démonstration fonctionnelle.
- Présentations : 6 janvier 2027 pour A et B, **8 janvier 2027 pour C**.
- Aucune modification du code après le dépôt ; la date du dépôt Git fait foi selon les recommandations.

## 15. Périmètre et sources

Cette synthèse repose sur le texte des douze PDF fournis : les huit TP (dont TP6 en deux parties), le cours d'architecture et les deux documents du mini-projet. Elle retranscrit les notions et les étapes, pas toutes les captures de code Java des supports. Certains extraits du cours apparaissent uniquement en images : ce document n'est donc pas une reproduction exhaustive des snippets. Les fichiers annexes `security.rar` et `V4__creation_appuser...sql` visibles dans la capture Classroom n'ont pas été fournis ; leur contenu propre n'a pas été analysé. Les précisions sur les JWT signés, les statuts HTTP, les références inter-bases, les transactions distribuées et les paramètres de sécurité complètent les formulations du cours pour éviter de les interpréter de façon incorrecte.

### Documents pédagogiques

1. `TP1(2).pdf` — Introduction à Spring Boot.
2. `TP2(2).pdf` — Le pattern DTO.
3. `TP3.pdf` — Flyway et optimisation des accès à la BD.
4. `TP4.pdf` — Sécuriser des API REST avec JWT.
5. `TP5.pdf` — Sécuriser des API REST avec Keycloak.
6. `Les Microservices.pdf` — Cours sur l'architecture des microservices.
7. `TP6.pdf` — Microservices (1ère partie).
8. `TP6 partie2.pdf` — Microservices (2ème partie).
9. `TP7.pdf` — Communication asynchrone avec RabbitMQ.
10. `TP8.pdf` — Sécuriser l'application microservices avec Keycloak.
11. `Enoncé Mini-Projet CJ.pdf` — Travail demandé.
12. `Recommandations pour le Mini Projet.pdf` — Contraintes, rapport, barème et thèmes à éviter.
