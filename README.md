# Questionnaire patients (API)

**Questionnaire patients** est une API REST permettant à un groupe de santé de recueillir l'avis de ses patients à leur sortie d'hospitalisation. Chaque patient, rattaché à un établissement, répond à un questionnaire de 3 questions. L'API permet de gérer les patients, d'enregistrer leurs réponses, puis de les consulter et de les modifier.

L'API est développée avec **Java 25** et **Spring Boot 4**, avec **MongoDB 8** comme base de données. MongoDB et l'API sont lancés avec **Docker Compose**.

## Sommaire

1. [Prérequis](#1-prérequis)
2. [Installation et lancement](#2-installation-et-lancement)
3. [Variables d'environnement](#3-variables-denvironnement)
4. [Initialisation des données](#4-initialisation-des-données)
5. [Tests](#5-tests)
6. [Documentation de l'API](#6-documentation-de-lapi)
7. [Modèle de données](#7-modèle-de-données)
8. [Temps passé](#8-temps-passé)
9. [Choix techniques](#9-choix-techniques)
10. [Technologies et bibliothèques utilisées](#10-technologies-et-bibliothèques-utilisées)

___
## 1. Prérequis

-   **Git**
-   **Docker 29.9** et **Docker Compose v5.6** (versions testées), via Docker Desktop sous Windows et macOS
-   **Java 25** (JDK), uniquement pour lancer l'API hors Docker et exécuter les tests

Maven et MongoDB n'ont pas besoin d'être installés : Maven est fourni par le wrapper du projet (`mvnw`, version 3.9.11) et MongoDB 8 s'exécute dans un conteneur.

## 2. Installation et lancement

Démarrez Docker, puis exécutez les commandes suivantes dans un terminal :

```
git clone https://github.com/Erika-Belicova/questionnaire-patients.git
cd questionnaire-patients
cp .env.example .env
docker compose up -d --build
```

-   `cp .env.example .env` crée le fichier de configuration local (`.env` n'est pas versionné). Dans l'invite de commandes Windows, utilisez `copy` (`cp` fonctionne dans Bash et PowerShell).
-   `docker compose up -d --build` construit l'image de l'API, crée la base, exécute le seed et démarre les conteneurs en arrière-plan. L'API démarre une fois que MongoDB est prêt (healthcheck).

Vérifiez que les conteneurs sont démarrés, puis ouvrez l'API sur `http://localhost:8080/` :

```
docker compose ps
```

Pour arrêter les conteneurs (les données sont conservées) :

```
docker compose down
```

### Lancement de l'API en local

Pour développer, MongoDB peut tourner seul dans Docker et l'API être lancée depuis l'IDE ou avec Maven, depuis la racine du projet (l'API y lit le fichier `.env`) :

```
docker compose up -d mongodb
./mvnw spring-boot:run
```

Sous Windows, utilisez `.\mvnw.cmd spring-boot:run`.

### Problèmes fréquents

-   **Port déjà utilisé** (`port is already allocated`) : modifiez `API_PORT` ou `MONGO_PORT` dans `.env`, puis relancez `docker compose up -d`. Dans Postman, modifiez la variable `baseUrl`.
-   **Le conteneur `api` redémarre en boucle** : consultez `docker compose logs --tail=100 api`. Une erreur d'authentification vient en général d'un mot de passe modifié dans `.env` après la création de la base (voir section 3).
-   **Une modification du code n'est pas prise en compte** : reconstruisez l'image avec `docker compose up -d --build`.

## 3. Variables d'environnement

Le fichier `.env.example` liste les variables avec des valeurs par défaut. Le fichier `.env` est ignoré par Git : aucun secret n'est versionné.

| Variable | Rôle | Valeur par défaut |
|---|---|---|
| `MONGO_INITDB_ROOT_USERNAME` | Utilisateur administrateur MongoDB, utilisé aussi par l'API. | `admin` |
| `MONGO_INITDB_ROOT_PASSWORD` | Mot de passe de cet utilisateur. | `change-me` |
| `MONGO_INITDB_DATABASE` | Base de données de l'API et du seed. | `questionnaire` |
| `MONGO_PORT` | Port de MongoDB sur la machine. | `27017` |
| `API_PORT` | Port de l'API sur la machine. | `8080` |

Dans Docker, l'API reçoit son URI de connexion par `SPRING_MONGODB_URI`, défini dans `docker-compose.yml`. Les ports ne sont exposés que sur `127.0.0.1`.

> **Important :** l'utilisateur et le mot de passe MongoDB ne sont appliqués qu'à la création de la base. Pour en changer ensuite, il faut réinitialiser les données (section 4).

## 4. Initialisation des données

Le script `database/seed.js` est exécuté **automatiquement** par MongoDB au premier démarrage, lorsque le volume de données est vide :

```
docker compose up -d
```

Il ne s'exécute pas à nouveau sur une base existante. Pour réinitialiser les données et relancer le seed :

```
docker compose down -v
docker compose up -d
```

> **Attention :** `docker compose down -v` supprime définitivement la base de données. En cas d'échec du seed, consultez `docker compose logs mongodb` avant de réinitialiser.

Le script crée les collections et leurs index, le questionnaire « Sortie d'hospitalisation », 2 établissements, 12 patients et 11 participations. Les identifiants sont fixes, pour être utilisés directement dans Swagger et Postman :

| Ressource | Identifiant |
|---|---|
| Établissement « Clinique des Tilleuls » (Toulouse) | `650000000000000000000001` |
| Établissement « Hôpital des Deux Rives » (Montauban) | `650000000000000000000002` |
| Questionnaire « Sortie d'hospitalisation » | `660000000000000000000001` |
| Patients | `670000000000000000000001` à `670000000000000000000012` |

Le patient `…001` a deux participations ; les patients `…005` et `…012` n'en ont aucune et peuvent être supprimés.

Pour vérifier les données, ouvrez un shell MongoDB dans le conteneur. La commande ci-dessous utilise les valeurs par défaut de `.env.example`. Si vous les avez modifiées, remplacez l'utilisateur (`-u`), le mot de passe (`-p`) et le nom de la base (dernier argument) par celles de votre fichier `.env` :

```
docker compose exec mongodb mongosh -u admin -p change-me --authenticationDatabase admin questionnaire
```

Commandes utiles dans le shell :

```
show collections            // liste les collections
db.establishments.find()    // affiche les établissements
db.questionnaires.find()    // affiche le questionnaire et ses questions
db.patients.find()          // affiche les patients
db.participations.find()    // affiche les participations
exit                        // quitte le shell
```

## 5. Tests

```
./mvnw test
```

Sous Windows, utilisez `.\mvnw.cmd test`. **Docker doit être démarré** : les tests d'intégration utilisent un conteneur MongoDB (Testcontainers). Le fichier `.env` n'est pas nécessaire. Les rapports sont générés dans `target/surefire-reports/`.

-   **Tests unitaires** : `AnswerValidatorTest`, `*ServiceTest`, `*MapperTest`, `GlobalExceptionHandlerTest`.
-   **Tests d'intégration** : `*RepositoryTest`, `*ControllerTest` et `SeedScriptTest`.

La création d'une participation est couverte par `ParticipationControllerTest`.

## 6. Documentation de l'API

-   **Swagger UI :** `http://localhost:8080/swagger-ui/index.html`, avec des exemples basés sur le jeu de données.
-   **Spécification OpenAPI :** `http://localhost:8080/v3/api-docs`
-   **Collection Postman :** `postman/questionnaire-patients.postman_collection.json`. Importez-la dans Postman : ses variables contiennent déjà les identifiants du seed.
-   **Javadoc :** documentation des classes, générée avec `./mvnw javadoc:javadoc` (sous Windows, `.\mvnw.cmd javadoc:javadoc`). Ouvrez ensuite `target/reports/apidocs/index.html` dans un navigateur.

### Routes

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/questionnaires/{id}` | Consulter le questionnaire complet. |
| `POST` | `/patients` | Créer un patient. |
| `GET` | `/patients` | Lister les patients avec pagination et filtres. |
| `GET` | `/patients/{id}` | Consulter un patient. |
| `PUT` | `/patients/{id}` | Modifier un patient. |
| `DELETE` | `/patients/{id}` | Supprimer un patient. |
| `POST` | `/participations` | Enregistrer les réponses d'un patient. |
| `GET` | `/participations/{id}` | Consulter une participation. |
| `PATCH` | `/participations/{id}` | Modifier une ou plusieurs réponses. |
| `DELETE` | `/participations/{id}` | Supprimer une participation. |
| `GET` | `/patients/{id}/reponses` | Consulter les réponses d'un patient. |

Filtres de `GET /patients` : `establishmentId`, `service` (correspondance exacte) et `name` (recherche partielle sur le nom ou le prénom, insensible à la casse), avec `page`, `size` et `sort` (par défaut : 20 patients par page, triés par nom puis par prénom).

Exemple de création d'une participation :

```json
POST /participations
{
  "patientId": "670000000000000000000005",
  "questionnaireId": "660000000000000000000001",
  "answers": [
    { "questionCode": "Q1", "value": 4 },
    { "questionCode": "Q2", "value": "Oui" },
    { "questionCode": "Q3", "value": "Personnel très à l'écoute." }
  ]
}
```

Les erreurs ont toutes le même format. Le champ `validationErrors`, qui détaille l'erreur par champ ou par question, n'est présent que pour les erreurs de validation. Exemple avec une note Q1 hors limites :

```json
{
  "error": "Bad Request",
  "message": "Une ou plusieurs réponses sont invalides",
  "path": "/participations",
  "status": 400,
  "timestamp": "2026-12-04T16:08:22.685112033Z",
  "validationErrors": {
    "Q1": "doit être un nombre entier entre 1 et 5"
  }
}
```

## 7. Modèle de données

### Collections

| Collection | Contenu | Relations |
|---|---|---|
| `establishments` | Nom et ville. | — |
| `questionnaires` | Titre, version et questions **imbriquées** (code, intitulé, type, caractère obligatoire, règles). | — |
| `patients` | Nom, prénom, service. | **Référence** vers l'établissement (`establishmentId`). |
| `participations` | Date de soumission et réponses **imbriquées** (code de la question et valeur). | **Références** vers le patient (`patientId`) et le questionnaire (`questionnaireId`). |

Chaque document a un identifiant `_id`. Les identifiants et les références sont stockés en `ObjectId`, et les dates en UTC. Les dates de création et de modification sont renseignées automatiquement par Spring Data. Une réponse facultative non renseignée est absente plutôt que vide.

### Index

Les index sont créés par le script d'initialisation :

| Collection | Index | Utilisation |
|---|---|---|
| `establishments` | `name` (unique) | Unicité des établissements. |
| `patients` | `establishmentId` | Filtre par établissement. |
| `patients` | `service` | Filtre par service. |
| `patients` | `lastName`, `firstName` | Tri de la liste des patients par nom, puis par prénom. |
| `participations` | `patientId`, `submittedAt` (décroissant) | Réponses d'un patient, des plus récentes aux plus anciennes, et vérification avant suppression d'un patient. |

### Imbrication ou référence

-   **Questions et réponses imbriquées :** elles n'existent pas sans leur questionnaire ou leur participation, sont peu nombreuses et toujours lues ensemble.
-   **Références entre patients, établissements et participations :** chacun a son propre cycle de vie. Comme les participations sont référencées et non imbriquées, le document du patient ne grossit pas à chaque nouveau séjour.
-   **Possibilité d'évolution :** le questionnaire porte un numéro de version, et les participations référencent son identifiant. Si le questionnaire évoluait, une nouvelle version serait enregistrée comme un nouveau document, et les réponses déjà données resteraient liées à leur version d'origine.

### Suppression

-   **Patient :** refusée (`409 Conflict`) s'il a des participations, pour éviter de perdre des réponses par une suppression automatique. Les participations doivent être supprimées d'abord.
-   **Participation :** suppression directe.
-   **Établissements et questionnaires :** non modifiables par l'API.

### Unicité

-   **Établissements :** nom unique. En conditions réelles, l'unicité reposerait sur le numéro FINESS.
-   **Patients :** aucune contrainte, car deux patients peuvent porter le même nom.
-   **Participations :** plusieurs par patient (une par séjour), une seule réponse par question.

## 8. Temps passé

**Estimation :** trois jours de travail, répartis entre :

- la conception : choix des versions et des bibliothèques, architecture, modèle de données, plan de tests ;
- la configuration et sa mise au point : Docker et Docker Compose, MongoDB, Maven, variables d'environnement ;
- le développement ;
- les tests unitaires et les tests d'intégration ;
- la documentation : Swagger, collection Postman, README.

## 9. Choix techniques

### Architecture

-   **Architecture en couches :** contrôleurs, services, repositories, DTO et mappers (ModelMapper). Les questions et les réponses étant imbriquées, elles n'ont pas de service dédié.
-   **Route `/patients/{id}/reponses` :** cette route est déclarée dans `ParticipationController`, parce qu'elle renvoie les participations. Son URL, imbriquée sous `/patients`, exprime la relation entre le patient et ses réponses.
-   **Erreurs :** un gestionnaire global (`@ControllerAdvice`) convertit les exceptions en réponses au format commun, avec des messages en français. Une erreur `500` n'expose aucun détail interne. Les erreurs client (`4xx`) sont journalisées au niveau `debug`, les erreurs inattendues au niveau `error`.

### Réponses au questionnaire

-   **Validation :** `AnswerValidator` applique les règles du questionnaire **stocké en base**, avant tout enregistrement. Les règles des réponses ne sont pas codées en dur dans les DTO.
-   **Modification (PATCH) :** les réponses envoyées remplacent celles de la même question, les autres sont conservées, et une valeur `null` supprime une réponse facultative (convention de JSON Merge Patch, RFC 7396). Le résultat est validé dans son ensemble avant d'être enregistré.
-   **Réponse facultative :** si elle n'est pas renseignée, elle doit être omise à la création. Une valeur `null` ou un texte vide (`""`) est refusé. La valeur `null` ne peut être utilisée que dans un PATCH.

### Recherche des patients

-   **Filtre par établissement :** il utilise l'identifiant, c'est-à-dire la référence stockée dans le patient, sans ambiguïté et directement indexé. Le périmètre de l'API ne prévoyant pas de route pour les établissements, leurs identifiants sont donnés en section 4. Un identifiant invalide renvoie une page vide.
- **Filtre par service :** correspondance exacte, car un service est une valeur connue (par exemple `Cardiologie`) et non un texte libre. Le filtre s'appuie ainsi directement sur l'index `service`.
-   **Recherche par nom :** la saisie est échappée (`Pattern.quote`) pour ne jamais être interprétée comme une expression régulière. La pagination est appliquée par MongoDB.

### Projet

-   **Docker :** l'application est compilée dans une première image (JDK), puis seul le fichier JAR est copié dans une image d'exécution plus légère (JRE). Par sécurité, l'API s'exécute dans le conteneur avec un utilisateur sans privilèges (UID 1001).
-   **Langue :** le code est en anglais. La documentation, les messages et l'historique Git sont en français. Les routes suivent les spécifications fonctionnelles du projet.
-   **Historique Git :** Git Flow, avec des branches `feature/*` fusionnées dans `develop` par pull request, puis une branche `release/*` et un tag de version.

## 10. Technologies et bibliothèques utilisées

-   **Langage et framework :** Java 25, Spring Boot 4.1.3, Spring Web MVC
-   **Base de données :** MongoDB 8, Spring Data MongoDB
-   **Validation et mapping :** Bean Validation, ModelMapper
-   **Documentation :** Springdoc OpenAPI (Swagger UI), Javadoc, Postman
-   **Tests :** JUnit, AssertJ, Mockito, Spring Boot Test, MockMvc, Testcontainers
-   **Outils :** Lombok, Maven 3.9.11 (wrapper), Docker 29.9, Docker Compose v5.6, Git
___