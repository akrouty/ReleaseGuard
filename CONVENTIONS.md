# Conventions de développement

Ce fichier a été créé lors de l'initialisation, le fichier de conventions mentionné dans la demande étant absent du dossier initial.

- Identifiants Java et noms de packages en anglais, documentation en français.
- Identifiants de base Long locaux. Références distantes par identifiant et DTO.
- Injection par constructeur, couches controller/service/repository, DTO et mapper.
- Migrations Flyway versionnées, Hibernate en mode validate.
- Horodatages UTC, transactions locales et erreurs HTTP explicites.
- Ne pas versionner de secrets. Ne pas publier ni commiter sans demande.
