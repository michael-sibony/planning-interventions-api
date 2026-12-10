# API de planification d'interventions

[![CI](https://github.com/michael-sibony/planning-interventions-api/actions/workflows/ci.yml/badge.svg)](https://github.com/michael-sibony/planning-interventions-api/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF)](build.gradle.kts)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)](build.gradle.kts)
[![Image Docker](https://img.shields.io/badge/image-ghcr.io-2496ED)](https://github.com/michael-sibony/planning-interventions-api/pkgs/container/planning-interventions-api)
[![Licence MIT](https://img.shields.io/badge/licence-MIT-green)](LICENSE)

API REST de planification des interventions de techniciens : gestion de l'équipe et de ses
compétences, création d'interventions sur des créneaux, affectation qui garantit qu'un technicien
n'est jamais réservé deux fois au même moment, et suivi du statut jusqu'à la fin des travaux.

## Ce que fait l'API

- **Techniciens** : matricule unique, compétences normalisées (« Plomberie » = « plomberie »),
  activation, planning sur une période et recherche des techniciens **disponibles** sur un
  créneau, avec une compétence éventuelle.
- **Interventions** : créneau `[début, fin[` de 12 heures au plus, compétence requise, recherche par
  statut, technicien et période, pagination.
- **Affectation sans chevauchement** : une affectation qui recouvre le planning du technicien est
  refusée (`409`, avec la liste des interventions en conflit). Les créneaux adjacents (8 h-10 h puis
  10 h-12 h) sont acceptés, une intervention annulée libère l'agenda, la compétence et l'activité du
  technicien sont vérifiées.
- **Replanification** : le déplacement d'une intervention repasse par la même vérification.
- **Cycle de vie** contrôlé, voir ci-dessous.
- **Exploitation** : erreurs `application/problem+json` (RFC 9457), documentation OpenAPI et
  Swagger UI, Actuator (`/actuator/health` avec sondes liveness/readiness, `/actuator/prometheus`).

### Cycle de vie d'une intervention

```mermaid
stateDiagram-v2
    [*] --> A_PLANIFIER
    A_PLANIFIER --> PLANIFIEE : affectation d'un technicien
    PLANIFIEE --> A_PLANIFIER : retrait de l'affectation
    PLANIFIEE --> EN_COURS
    EN_COURS --> TERMINEE
    A_PLANIFIER --> ANNULEE
    PLANIFIEE --> ANNULEE
    EN_COURS --> ANNULEE
    TERMINEE --> [*]
    ANNULEE --> [*]
```

Les interventions `PLANIFIEE`, `EN_COURS` et `TERMINEE` occupent l'agenda du technicien ; seules
les interventions `A_PLANIFIER` ou `PLANIFIEE` peuvent être (ré)affectées ou déplacées.

## Démarrage rapide

### Avec Docker Compose (API + PostgreSQL)

```bash
docker compose up --build -d
```

- API : <http://localhost:8080/api>
- Swagger UI : <http://localhost:8080/swagger-ui.html>
- Santé : <http://localhost:8080/actuator/health>

Le schéma est créé par Flyway au démarrage. Le script `scripts/test-fumee.sh` déroule un
parcours complet contre l'instance lancée (`sh scripts/test-fumee.sh http://localhost:8080`).

### Avec Gradle (JDK 21)

```bash
docker compose up -d postgres     # ou tout PostgreSQL accessible
./gradlew bootRun
```

La connexion se règle avec `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` et
`SPRING_DATASOURCE_PASSWORD`.

Image publiée : `docker pull ghcr.io/michael-sibony/planning-interventions-api:latest`

## Exemples de requêtes

```bash
API=http://localhost:8080/api

# Créer un technicien
curl -s -X POST $API/techniciens -H 'Content-Type: application/json' \
  -d '{"nom": "Technicien Nord", "matricule": "TECH-001", "competences": ["plomberie", "chauffage"]}'

# Créer une intervention
curl -s -X POST $API/interventions -H 'Content-Type: application/json' -d '{
  "titre": "Remplacement d’un chauffe-eau",
  "adresse": "12 rue des Artisans",
  "debut": "2026-12-14T08:00:00Z",
  "fin": "2026-12-14T10:00:00Z",
  "competenceRequise": "plomberie"
}'

# Affecter un technicien
curl -s -X PUT $API/interventions/$INTERVENTION_ID/affectation -H 'Content-Type: application/json' \
  -d "{\"technicienId\": \"$TECHNICIEN_ID\"}"

# Qui est libre demain de 9 h à 11 h et sait faire de la plomberie ?
curl -s "$API/techniciens/disponibles?debut=2026-12-15T09:00:00Z&fin=2026-12-15T11:00:00Z&competence=plomberie"

# Planning d'un technicien sur une semaine
curl -s "$API/techniciens/$TECHNICIEN_ID/planning?du=2026-12-14T00:00:00Z&au=2026-12-21T00:00:00Z"

# Démarrer puis terminer l'intervention
curl -s -X PATCH $API/interventions/$INTERVENTION_ID/statut -H 'Content-Type: application/json' -d '{"statut": "EN_COURS"}'
curl -s -X PATCH $API/interventions/$INTERVENTION_ID/statut -H 'Content-Type: application/json' -d '{"statut": "TERMINEE"}'
```

Affectation refusée pour chevauchement :

```json
{
  "type": "about:blank",
  "title": "Créneau déjà occupé",
  "status": 409,
  "detail": "Le technicien TECH-001 est déjà occupé sur ce créneau",
  "instance": "/api/interventions/0b9c.../affectation",
  "code": "chevauchement",
  "interventionsEnConflit": ["5f2e..."]
}
```

## Points d'entrée

| Méthode | Chemin | Description |
|---|---|---|
| POST | `/api/techniciens` | Créer un technicien |
| GET | `/api/techniciens?actif=&page=&taille=` | Lister (pages à partir de 0) |
| GET | `/api/techniciens/{id}` | Consulter |
| PATCH | `/api/techniciens/{id}` | Modifier nom, compétences, activation |
| GET | `/api/techniciens/{id}/planning?du=&au=` | Planning sur une période |
| GET | `/api/techniciens/disponibles?debut=&fin=&competence=` | Techniciens libres sur un créneau |
| POST | `/api/interventions` | Créer une intervention |
| GET | `/api/interventions?statut=&technicienId=&du=&au=&page=&taille=` | Rechercher |
| GET | `/api/interventions/{id}` | Consulter |
| PUT | `/api/interventions/{id}/affectation` | Affecter un technicien |
| DELETE | `/api/interventions/{id}/affectation` | Retirer l'affectation |
| PUT | `/api/interventions/{id}/creneau` | Déplacer sur un autre créneau |
| PATCH | `/api/interventions/{id}/statut` | Changer le statut |

Codes d'erreur stables : `validation` (400), `ressource_introuvable` (404), `chevauchement`,
`transition_invalide`, `conflit`, `modification_concurrente` (409), `donnees_invalides`,
`regle_metier` (422).

## Tests et qualité

```bash
./gradlew ktlintCheck test     # lint + tests ; rapports dans build/reports/
```

- **Tests unitaires** : règle de chevauchement (cas limites, symétrie, créneaux adjacents), durée
  maximale, cycle de vie des statuts, normalisation des compétences.
- **Tests d'intégration** : toutes les routes avec MockMvc sur une base H2 (mode PostgreSQL)
  créée par les migrations Flyway, y compris les erreurs (validation, 404, 409, 422).
- **Test de concurrence** : deux affectations simultanées sur des créneaux qui se recouvrent ;
  exactement une réussit, jamais de double réservation.
- **Test de fumée en CI** : l'image Docker démarre avec un vrai PostgreSQL 17 et le parcours
  `scripts/test-fumee.sh` est joué contre elle.
- **ktlint** (style IntelliJ IDEA) et rapport de couverture JaCoCo.

## CI/CD

Workflow GitHub Actions [`ci.yml`](.github/workflows/ci.yml) :

1. **Lint** : ktlint sur le code et les scripts Gradle (en cas d'échec, le correctif proposé par
   `ktlintFormat` est affiché dans le journal).
2. **Tests et build** : JUnit 5, rapports de tests et de couverture en artefacts, jar Spring Boot.
3. **Image Docker** : construction multi-étapes, test de fumée API + PostgreSQL via Docker
   Compose, puis publication sur `ghcr.io/michael-sibony/planning-interventions-api` (tags `latest`
   et SHA, SBOM et provenance) depuis `main`.

Un [`.gitlab-ci.yml`](.gitlab-ci.yml) équivalent est fourni pour GitLab. Dependabot suit les
dépendances Gradle, l'image de base et les actions.

## Structure

```text
src/main/kotlin/io/github/michaelsibony/planning/
├── domaine/          Creneau, StatutIntervention, compétences, exceptions (sans dépendance Spring)
├── technicien/       entité JPA, dépôt, service, contrôleur REST, DTO
├── intervention/     entité JPA, dépôt + spécifications, service d'affectation, contrôleur, DTO
├── commun/           pagination
├── web/              GestionnaireErreurs (RFC 9457)
└── config/           horloge, documentation OpenAPI
src/main/resources/db/migration/   migrations Flyway
src/test/kotlin/...                tests unitaires, d'intégration et de concurrence
scripts/test-fumee.sh              parcours de bout en bout (utilisé par la CI)
```

## Choix techniques

- **Spring Boot 3.5 et Kotlin 2.2** : socle éprouvé (Spring Data JPA, Bean Validation, Actuator,
  springdoc) ; les plugins `kotlin-spring` et `kotlin-jpa` évitent le code de circonstance.
- **Non-chevauchement garanti même en concurrence** : la règle est un intervalle semi-ouvert
  (`début < autreFin && autreDébut < fin`), vérifiée en base grâce à un index
  `(technicien_id, debut, fin)`. Pendant la vérification, la ligne du technicien est verrouillée
  (`SELECT ... FOR UPDATE`) : deux affectations simultanées au même technicien sont traitées
  l'une après l'autre. Sur PostgreSQL seul, une contrainte d'exclusion `btree_gist` pourrait
  doubler cette garantie dans le schéma ; elle n'est pas retenue ici pour garder un schéma
  identique entre H2 (tests) et PostgreSQL.
- **Verrouillage optimiste** (`@Version`) contre les mises à jour perdues.
- **Flyway seul maître du schéma** (`ddl-auto: none`), avec contraintes `CHECK` sur le créneau et
  le statut.
- **Domaine indépendant du framework** : `Creneau`, `StatutIntervention` et les exceptions métier
  ne connaissent ni Spring ni HTTP ; la traduction en codes HTTP est centralisée.
- **Horloge injectée** (`Clock`) pour des horodatages UTC maîtrisés.
- **Entrées strictes** : champs inconnus refusés, validation Bean Validation, erreurs détaillées
  par champ.
- **Conteneur** : image en couches Spring Boot (dépendances en cache), JRE 21 Alpine, utilisateur
  non root, `HEALTHCHECK` sur la sonde de vivacité.

## Licence

[MIT](LICENSE) © 2026 Michael Sibony

---

### English summary

REST API for scheduling field technician interventions, built with **Kotlin 2.2 and Spring Boot
3.5** (Spring Data JPA, Flyway, Bean Validation, springdoc OpenAPI, Actuator). It manages
technicians and skills, time slots, and assignments with a strict **no double-booking rule**:
overlapping assignments are rejected with `409` and the conflicting interventions, adjacent slots
are allowed, cancelled work frees the slot, and a pessimistic lock on the technician serialises
concurrent assignments (covered by a concurrency test). Errors follow RFC 9457. Tests use JUnit 5
and MockMvc on H2 (PostgreSQL mode, Flyway migrations), PostgreSQL is used at runtime, ktlint
enforces style, and the GitHub Actions pipeline runs a Docker Compose smoke test against
PostgreSQL 17 before publishing the image to GHCR (a GitLab CI equivalent is included). Run it with
`docker compose up --build`.
