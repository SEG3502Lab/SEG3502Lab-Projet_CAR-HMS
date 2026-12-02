# Cairn (CAR-HMS)

Projet de session du cours SEG 3502 (automne 2026), équipe 2.

Cairn est un système de gestion d'événements de randonnée : Angular, Kotlin/Spring Boot et PostgreSQL.

## Lancer l'application

Il faut Docker avec Docker Compose.

```bash
docker compose up --build
```

- Application : http://localhost:4200
- Courriels envoyés (Mailpit) : http://localhost:8025
- Repartir d'une base vide : `docker compose down -v`

Le mot de passe de la base se change avec la variable `DB_PASSWORD`.

## Comptes de test (profil `demo`, données fictives)

| Rôle | Courriel | Mot de passe |
|---|---|---|
| Administrateur | admin@carhms.ca | Admin123! |
| Organisateur | organizer@carhms.ca | Organizer123! |
| Randonneur | hiker@carhms.ca | Hiker123! |

Codes d'invitation (usage unique) : `CAIRN-001` à `CAIRN-005`.

## Déclencher la fermeture et le rappel sans attendre

Le planificateur tourne chaque minute (`SCHEDULER_DELAY_MS`). Pour tester :

1. En organisateur, créer une randonnée qui part dans moins de 24 heures, avec une date limite dans 2 minutes.
2. En administrateur, ouvrir « Gestion des randonnées » : « Envoyer le rappel » fonctionne immédiatement ; « Fermer » et « Exécuter le planificateur maintenant » agissent une fois la date limite atteinte.
3. Consulter les courriels dans Mailpit.

Les boutons ne contournent pas les règles métier.

## Simuler des services indisponibles

```bash
# Météo : le rappel part sans alerte
WEATHER_URL=http://invalide.invalid docker compose up -d backend
# Courriel : les opérations réussissent, l'envoi est réessayé
docker compose stop mail
docker compose start mail
```

Relancer `docker compose up -d backend` pour rétablir la météo. Les sentiers viennent de l'API de la CCN ; si elle ne répond pas, la copie de `src/main/resources/ncc/` est utilisée.

## Développement et tests

Java 21 et Node 22 ou plus récent.

```bash
./gradlew test                      # contrats Cucumber et tests Kotlin
cd frontend && npm ci && npm test -- --watch=false
```

## Organisation du code

```text
src/main/kotlin/CAR_HMS
├── application
│   ├── dtos                  requêtes et résultats
│   ├── services              courriel, météo, utilisateur connecté, etc.
│   └── usecases              commandes et leur implémentation
├── infrastructure            web, sécurité, persistance, services externes, planificateur
└── domain
    ├── common                noyau partagé
    ├── hikes                 randonnées et inscriptions
    ├── members               randonneurs et organisateurs
    ├── trails                sentiers de la CCN
    ├── authentication        comptes et autorisations
    ├── notifications         contenu des courriels
    └── reports               utilisation des sentiers

src/test
├── kotlin/CAR_HMS/contracts  définitions d'étapes et stubs
└── resources/contracts       fichiers .feature
```

Chaque sous-domaine expose ses opérations à la couche application par une façade.

## Intégration continue

Le workflow **Contrats Cucumber** exécute les contrats sur GitHub Actions. Il se lance à la main depuis l'onglet Actions.

## Documentation

- [Livrable 2 : domaine](docs/Livrable2_CAR-HMS.md)
- [Livrable 3 : infrastructure et système complet](docs/Livrable3_CAR-HMS.md)

## Équipe

| Nom | GitHub |
| --- | --- |
| Mehdi Semmar | [MehdiSmr](https://github.com/MehdiSmr) |
| Salma Sajid | [SjSalma](https://github.com/SjSalma) |
