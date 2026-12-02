# Livrable 3 - Infrastructure et système complet

**Cairn - Système de gestion d’événements de randonnée (CAR-HMS)**

## 1. Page de couverture

| Information | Détail |
|---|---|
| Équipe | 2 |
| Projet | Cairn (CAR-HMS) |
| Date | 9 décembre 2026 |
| Cours | SEG 3502 |
| Professeur | Kalonji Kalala |
| Livrable | 3 - Infrastructure et système complet |
| Dépôt | [SEG3502Lab/SEG3502Lab-Projet_CAR-HMS](https://github.com/SEG3502Lab/SEG3502Lab-Projet_CAR-HMS) |

| Membre | GitHub | Numéro d’étudiant |
|---|---|---|
| Mehdi Semmar | [MehdiSmr](https://github.com/MehdiSmr) | 300372426 |
| Salma Sajid | [SjSalma](https://github.com/SjSalma) | 300370622 |

## 2. Résumé

Destiné aux correcteurs de SEG 3502, ce document présente l’intégration de CAR-HMS avec Angular, Spring Boot, PostgreSQL et Docker Compose, ses décisions architecturales, ses mécanismes de qualité et son interface.

## 3. Description de l’équipe et des rôles

| Membre | Responsabilités |
|---|---|
| Salma Sajid | Infrastructure commune (Angular, REST, sécurité, PostgreSQL, fabriques et dépôts), transactions ; parcourir les randonnées, enregistrer un randonneur, se connecter, se déconnecter, mettre à jour un randonneur et créer une randonnée ; sections 1 à 6 et déclaration IA individuelle. |
| Mehdi Semmar | S’inscrire à une randonnée, annuler une inscription, annuler une randonnée, fermer une randonnée, envoyer un rappel et générer un rapport d’utilisation des sentiers ; CCN, météo, courriel, planificateur, Docker Compose, README, intégration finale, vidéo de dix minutes et sections 8 et 9 ; déclaration IA individuelle. |

## 4. Hypothèses et modifications du domaine et de la couche applicative

Les hypothèses du livrable 2 restent applicables.

| No | Décision | Justification |
|---|---|---|
| H19 | Fuseau `America/Toronto`. | Référentiel horaire commun au club et au planificateur. |
| H20 | PostgreSQL et identifiants UUID. | Persistance et limitation des collisions. |
| H21 | Session HTTP ; statut d’organisateur dérivé de la certification. | Préserver le modèle du domaine. |
| H22 | Consultation publique des randonnées ouvertes, connexion, enregistrement par invitation et accès au jeton CSRF sans authentification. | Permettre l’accès des visiteurs et l’ouverture d’une session ; protéger les autres fonctions. |
| H23 | Comptes, codes et sentiers fictifs de démonstration ; sentiers initialisés avec `demo` et `local-dev`. | Tester avant l’intégration CCN ; ne pas réutiliser ces données fictives en production. |
| H24 | REST/JSON, `LocalDateTime` et durées ISO 8601. | Interopérabilité Angular/Kotlin. |
| H25 | Doubles de test conservés ; base H2 distincte. | Isoler les contrats de PostgreSQL. |
| H26 | Les sentiers sont la réplication des segments « randonnée » du parc de la Gatineau publiés par la CCN, regroupés par nom ; un sentier prend la difficulté la plus élevée de ses segments, ou « modéré » si elle est inconnue. Les segments sans nom sont ignorés. | La CCN publie des segments et non des sentiers. |
| H27 | Saison « été » : 1er mai au 31 octobre ; « hiver » : 1er décembre au 31 mars ; sinon toute l’année. Le point de départ est décrit par le nom et le secteur du sentier. | La CCN ne publie ni dates de saison ni points de départ. |
| H28 | La prévision météo porte sur le parc de la Gatineau (45,51 N ; 75,85 O). | Aucune coordonnée de point de départ dans le domaine. |
| H29 | Le planificateur s’exécute chaque minute : fermeture à la date limite, rappel dans les 24 heures précédant le départ, passage à « terminée » après la durée prévue. L’administrateur peut déclencher ces actions manuellement. | Cas d’utilisation temporels testables. |
| H30 | Le rapport compte les randonnées déjà parties (participants = inscriptions confirmées) et les randonnées annulées dont la date est dans la période. | Une sortie future n’est pas encore une utilisation du sentier. |
| H31 | Un courriel non remis est réessayé à partir d’une file en mémoire ; l’opération métier réussit. | Une panne de courriel ne doit pas bloquer le système ; la file est perdue au redémarrage. |

### 4.1 Modifications des couches existantes

| Élément | Modification et justification |
|---|---|
| `TrailRepository` | Ajout de `findAll()` et adaptation du double de test pour sélectionner les sentiers. |
| `ConsultationService` | Lecture des profils, des sentiers et du statut d’organisateur sans accès direct aux dépôts depuis les contrôleurs. |
| `RegisterHikerImpl` | Transaction unique pour le randonneur, le code d’invitation et le compte. |
| `HikesFacade` | Transactions autour des opérations de l’agrégat ; annotation Spring dans une façade déjà gérée par Spring, sans modification des règles métier. |

| `GenerateTrailUsageReport` | Nouvelle commande applicative (administrateur) qui alimente le service de domaine du rapport, non réalisé au livrable 2. |
| `HikeConsultation` | Lecture des randonnées selon l’utilisateur, dont les randonnées complètes admissibles à la liste d’attente. |
| `HikeAutomation` | Sélection des randonnées à fermer, rappeler ou terminer ; le déclenchement reste dans l’infrastructure. |

Les règles du domaine n’ont pas été modifiées à l’intégration finale. Les entités JPA restent distinctes des entités métier.

## 5. Justification architecturale

### 5.1 Organisation générale

L’architecture conserve le domaine (agrégats, règles, interfaces de dépôts et fabriques) et l’application (cas d’utilisation et interfaces de services). Angular communique avec les contrôleurs REST, qui délèguent à l’application. Spring injecte les adaptateurs, fabriques et services ; les mappers JPA isolent le domaine de PostgreSQL.

```mermaid
flowchart LR
    UI[Angular / TypeScript] -->|HTTP REST / JSON| WEB[Contrôleurs REST et sécurité]
    WEB --> APP[Couche application]
    APP --> DOM[Couche domaine]
    INF[Adaptateurs et fabriques] -.->|Implémentent les ports| DOM
    INF -.->|Implémentent les services| APP
    INF --> DB[(PostgreSQL)]
    INF --> EXT[CCN, météo, courriel]
```

### 5.2 Attributs de qualité

| Attribut | Mécanismes et limites |
|---|---|
| Authentification et autorisation | Spring Security, BCrypt, session HTTP et CSRF. `CurrentUserService` fournit l’identité ; les contrôleurs utilisent celle-ci plutôt que les courriels transmis par le client. Le serveur contrôle les rôles, l’identité et les certifications. Les guards Angular adaptent la navigation ; la déconnexion invalide la session. Exceptions publiques : H22. |
| Confidentialité | Mots de passe hachés, configuration PostgreSQL par environnement, profils accessibles au propriétaire ou à l’administrateur autorisé, résumés publics sans données personnelles de profil. HTTPS, protection des volumes et sauvegardes restent à configurer pour un déploiement réel. |
| Indisponibilité des services externes | Adaptateurs isolant les fournisseurs ; sentiers persistés localement ; interception de `WeatherServiceUnavailableException` pour envoyer un rappel sans alerte météo. Open-Meteo (météo) et SMTP (courriel, Mailpit dans Docker Compose) ont des délais d’attente bornés. Météo injoignable : le rappel part sans alerte. SMTP injoignable : l’opération réussit et le courriel est réessayé (H31). CCN injoignable : les sentiers persistés, ou la copie locale, sont utilisés. |

### 5.3 Concurrence et déploiement

#### Style architectural et concurrence

Le système est une SPA Angular à client riche et serveur centralisé : le navigateur gère la présentation et les appels asynchrones, tandis que Spring Boot traite les requêtes concurrentes, les règles métier et les transactions via un pool de connexions PostgreSQL.

Le verrouillage pessimiste JPA (`PESSIMISTIC_WRITE`) protège les codes d’invitation et les randonnées pendant les transactions de lecture-modification-sauvegarde. L’inscription au club regroupe la consommation du code et la création du compte ; les modifications de randonnée regroupent les règles de capacité et de liste d’attente. Les contraintes d’unicité complètent ces protections pour les courriels et certificats.

```mermaid
sequenceDiagram
    participant A as Visiteur A
    participant B as Visiteur B
    participant API as Spring Boot
    participant DB as PostgreSQL
    A->>API: Inscription avec code X
    API->>DB: Transaction A : verrou sur X
    B->>API: Inscription avec code X
    API->>DB: Transaction B : demande de verrou sur X
    Note over DB: B attend la libération du verrou
    API->>DB: A : créer le compte et consommer X
    API->>DB: A : COMMIT
    API-->>A: Inscription acceptée
    DB-->>API: B : code déjà consommé
    API->>DB: B : ROLLBACK
    API-->>B: Inscription refusée
```

Ce scénario décrit le comportement attendu ; aucun test de charge ou de concurrence n’a été effectué. Le planificateur traite chaque randonnée dans sa propre transaction : le verrou et les règles du domaine empêchent une double fermeture ou un double rappel.

#### Diagramme de déploiement

Docker Compose lance quatre conteneurs. Nginx sert la SPA et relaie `/api` au backend, qui héberge le planificateur ; la base n’est pas exposée à l’hôte.

```mermaid
flowchart LR
    U[Navigateur]
    subgraph DC[Hôte Docker Compose]
        F[frontend : Nginx + Angular]
        B[backend : Spring Boot + planificateur]
        D[(db : PostgreSQL)]
        M[mail : Mailpit]
        V[(volume db-data)]
        F -->|HTTP /api, 8080| B
        B -->|JDBC 5432| D
        B -->|SMTP 1025| M
        D --- V
    end
    U -->|HTTP 4200| F
    U -->|HTTP 8025, boîte de courriel| M
    B -->|HTTPS REST| NCC[API ArcGIS de la CCN]
    B -->|HTTPS REST| W[Open-Meteo]
```

## 6. Conception de l’expérience utilisateur

### 6.1 Maquette filaire de l’interface

La navigation dépend du rôle. La maquette représente la consultation par un randonneur connecté ; l’inscription est accessible par le lien « S’inscrire » et la page « Inscriptions ». Les données illustratives ne sont pas des données CCN validées.

![Maquette filaire de l'interface CAR-HMS](images/maquette-randonnees.png)
*Figure 1 — Maquette filaire de la page de consultation des randonnées.*

| Rôle | Navigation et actions |
|---|---|
| Visiteur | Randonnées, Connexion, Inscription au club par invitation. |
| Randonneur | Randonnées, Mon profil, Déconnexion ; page « Inscriptions » : s’inscrire, rejoindre la liste d’attente et annuler son inscription. |
| Organisateur | Navigation du randonneur et Créer une randonnée ; annulation de ses randonnées avec motif. |
| Administrateur | Randonnées, Administration, Déconnexion ; gestion des randonnées (annuler, fermer, rappeler, planificateur) et Rapports. |

Les formulaires présentent des champs obligatoires et des messages de succès ou d’erreur ; le serveur valide les règles métier et les droits. Les cartes s’adaptent aux écrans étroits.

### 6.2 Storyboard - Connexion

```mermaid
flowchart TD
    A["Vue 1 - Accueil public<br/>Randonnées · Connexion · Inscription"] -->|Cliquer sur Connexion| B["Vue 2 - Formulaire<br/>Courriel · Mot de passe · Se connecter"]
    B -->|Soumettre| C{Identifiants valides ?}
    C -->|Non| D["Vue 2 - Message d’erreur<br/>Identifiants invalides"]
    D -->|Corriger| B
    C -->|Oui| E["Vue 3 - Accueil authentifié<br/>Navigation selon le rôle · Déconnexion"]
```

### 6.3 Storyboard - Déconnexion

```mermaid
flowchart TD
    A["Vue 1 - Page authentifiée<br/>Courriel · Déconnexion"] -->|Cliquer sur Déconnexion| B{Session invalidée ?}
    B -->|Oui| C["Vue 2 - Accueil public<br/>Randonnées · Connexion · Inscription"]
    B -->|Erreur| D["Vue 1 - Message d’erreur<br/>Possibilité de réessayer"]
    D --> A
    C -->|Tenter une page protégée| E["Vue 3 - Connexion requise"]
```

### 6.4 Storyboard - Créer une randonnée

```mermaid
flowchart TD
    A["Vue 1 - Accueil organisateur<br/>Créer une randonnée"] -->|Cliquer| B["Vue 2 - Formulaire de création<br/>Titre · Description · Sentier<br/>Départ · Date limite · Durée · Capacité"]
    B -->|Choisir le sentier| C["Vue 2 - Détails du sentier<br/>Difficulté · Point de départ · Saison"]
    C -->|Créer| D{Validation serveur}
    D -->|Refus| E["Vue 2 - Message d’erreur<br/>Corriger les informations"]
    E --> B
    D -->|Acceptation| F["Vue 3 - Confirmation de création<br/>Voir les randonnées · Créer une autre randonnée"]
    F -->|Voir les randonnées| G["Vue 4 - Liste actualisée<br/>Nouvelle randonnée ouverte"]
    F -->|Créer une autre| B
```

### 6.5 Storyboard - S’inscrire à une randonnée

Flux : authentification, adhésion active, niveau compatible et confirmation ; inscription ou position d’attente communiquée par courriel.

```mermaid
flowchart TD
    A["Vue 1 - Randonnées accessibles<br/>Difficulté · Date · Places · Action S’inscrire"] -->|Sélectionner| B["Vue 2 - Confirmation<br/>Informations de la randonnée<br/>Confirmer · Retour"]
    B -->|Retour| A
    B -->|Confirmer| C{Conditions métier satisfaites ?}
    C -->|Non| D["Vue 2 - Message de refus<br/>Motif de l’erreur"]
    D --> A
    C -->|Oui| E{Place disponible ?}
    E -->|Oui| F["Vue 3 - Inscription confirmée<br/>Confirmation envoyée par courriel"]
    E -->|Non| G["Vue 3 - Liste d’attente<br/>Position communiquée par courriel"]
    F --> H["Vue 4 - Retour aux randonnées"]
    G --> H
```

Les randonnées complètes admissibles à la liste d’attente sont accessibles aux membres dans la page « Inscriptions » ; la consultation publique reste limitée aux randonnées ouvertes.

## 7. Déclaration relative à l’IA générative

ChatGPT (GPT-6.2) a aidé à implémenter l’infrastructure Kotlin/Spring Boot, la persistance JPA, la sécurité, les transactions et le frontend Angular, ainsi qu’à rédiger la documentation et les storyboards. Son outil de génération d’images a produit la maquette filaire de la section 6.1 à partir des exigences et de la structure de CAR-HMS.

Les résultats ont été contrôlés par compilation, tests Gradle et Angular et essais manuels des fonctionnalités déjà vérifiées. Les 84 tests Kotlin et les 8 tests Angular ont réussi ; les accès concurrents n’ont pas été testés. La maquette et les storyboards doivent être relus par l’équipe avant la remise.

Claude Code (modèle Claude Sonnet 5.5, Anthropic) a produit, à la demande de Mehdi Semmar, le code des inscriptions, annulations, fermeture, rappel et rapport (contrôleurs et interface), les adaptateurs CCN, Open-Meteo et SMTP, le planificateur, les fichiers Docker, le README et la mise à jour des sections 4, 5, 6, 8 et 9 de ce document. Vérification : `./gradlew test`, tests et compilation Angular, et un scénario automatisé contre l’API de la pile Docker Compose, incluant les pannes météo et courriel. L’interface ajoutée et ce texte doivent être relus et essayés par l’équipe avant la remise.

## 8. Démonstration

Lien vers la vidéo : **[à ajouter]**

## 9. Références

- Énoncé du livrable 3 et cahier des charges CAR-HMS, SEG 3502, automne 2026.
- Commission de la capitale nationale, [Paths and Trails](https://open.canada.ca/data/en/dataset/bbe5770e-a82c-4a8f-a344-0e895f3e2c40), Licence du gouvernement ouvert - Canada.
- [Open-Meteo](https://open-meteo.com/en/docs), prévisions météorologiques.
- [Mailpit](https://mailpit.axllent.org/), serveur SMTP de test.
- [Spring Boot](https://docs.spring.io/spring-boot/), [Spring Security](https://docs.spring.io/spring-security/reference/), [Angular](https://angular.dev/), [PostgreSQL](https://www.postgresql.org/docs/), [Docker Compose](https://docs.docker.com/compose/).
- [Guide de déclaration de l’usage de l’IA](https://llm-guidelines.org/guidelines/declare-usage/).
