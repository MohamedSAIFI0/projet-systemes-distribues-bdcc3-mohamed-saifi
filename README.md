Created By : Mohamed SAIFI, Mohammed EL HIMAR, Laila NINEFLAS
Supervied By : Mohamed YOUSSFI

# Projet E-Bank — Parcours Sécurisé de Demande de Crédit

Application distribuée E-Bank complétée avec un parcours complet et sécurisé de demande de crédit, depuis le dépôt par le client (via **Angular** ou **Telegram + MCP**) jusqu'à la décision du conseiller, avec **Keycloak (OIDC / OAuth 2.0)**, **Apache Kafka** et l'extension **Journal d'audit**.

---

## Architecture

![Schéma d'architecture E-Bank](docs/architecture.svg)

### Services et ports

| Service | Port | Base de données | Rôle |
| --- | ---: | --- | --- |
| `discovery-service` | `8761` | — | Serveur Eureka |
| `gateway-service` | `9999` | — | API Gateway WebFlux + CORS (`http://localhost:4200`) |
| `customer-service` | `8056` | H2 (`customer-db`) | Service client existant (MCP server) |
| `ebank-service` | `8057` | H2 (`accounts-db`) | Service comptes bancaires existant (MCP server) |
| `ebank-bot` | `8058` | — | Chatbot Spring AI + client MCP + Bot Telegram |
| `credit-service` | `8060` | H2 file (`./data/credit-db`) | Demandes de crédit, liaison Telegram, serveur MCP, producteur Kafka |
| `notification-service` | `8061` | H2 file (`./data/notification-db`) | Consommateur Kafka idempotent des décisions client |
| `audit-service` | `8062` | H2 file (`./data/audit-db`) | **Extension** : journal d'audit Kafka indépendant |
| `ebank-frontend` | `4200` | — | Interface Angular 19 connectée à Keycloak (OIDC PKCE) |
| `kafka` (Docker) | `9092` | Volume `kafka_data` | Broker Apache Kafka 3.9 (mode KRaft) |
| `keycloak` (Docker) | `8080` | Realm importé | Serveur d'identité `ebank-realm` |

### Extension choisie : Journal d'audit (`audit-service`)

Un consommateur Kafka indépendant (`audit-service-group`) écoute les deux topics `credit.created` et `credit.decided` et conserve de manière idempotente (clé unique `eventId`) la chronologie complète de chaque demande. Le conseiller peut consulter l'historique détaillé par référence depuis l'interface Angular (`GET /api/audit/{reference}`, réservé au rôle `CONSEILLER`).

---

## Configuration Apache Kafka

- **Broker** : `localhost:9092` (Apache Kafka 3.9 en mode KRaft, sans Zookeeper).
- **Clé de partitionnement** : la référence de la demande (`CRD-YYYYMMDD-XXXXXX`).
- **Publication garantie après commit DB** : `credit-service` publie via `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`.
- **Identifiant unique d'événement** : chaque message JSON contient un `eventId` (UUID).
- **Idempotence** : `notification-service` et `audit-service` imposent une contrainte `UNIQUE` sur `eventId` et ignorent tout événement déjà traité.

### Topics et groupes de consommateurs

| Topic | Producteur | Consommateur(s) | Groupe Kafka |
| --- | --- | --- | --- |
| `credit.created` | `credit-service` | `audit-service` | `audit-service-group` |
| `credit.decided` | `credit-service` | `notification-service`, `audit-service` | `notification-service-group`, `audit-service-group` |

Exemple de charge utile sur `credit.decided` :

```json
{
  "eventId": "9f8c7a30-4c9d-4c8d-a92d-1a2b3c4d5e6f",
  "eventType": "CREDIT_DECIDED",
  "occurredAt": "2026-12-20T16:15:00Z",
  "reference": "CRD-20261220-AB12CD",
  "clientId": "<keycloak-sub>",
  "clientName": "Mohamed Saifi",
  "montant": 120000.00,
  "dureeMois": 48,
  "canal": "TELEGRAM",
  "statut": "ACCEPTEE",
  "motif": "Revenus stables et taux d'endettement conforme",
  "decidedBy": "Karim El Amrani",
  "createdAt": "2026-12-20T16:10:00Z",
  "decidedAt": "2026-12-20T16:15:00Z"
}
```

---

## Comptes de démonstration Keycloak

Realm : `ebank-realm` — Client public Angular : `ebank-angular` (Authorization Code + PKCE S256).

| Identifiant | Mot de passe | Rôle | Nom affiché | Usage |
| --- | --- | --- | --- | --- |
| `client1` | `client123` | `CLIENT` | Mohamed Saifi | Dépôt Angular & Telegram, suivi et notifications |
| `client2` | `client123` | `CLIENT` | Imane Benali | Vérification d'isolation entre clients (`403`) |
| `conseiller1` | `conseiller123` | `CONSEILLER` | Karim El Amrani | Tableau de bord, décisions et journal d'audit |

Console d'administration Keycloak : `http://localhost:8080` (`admin` / `admin`).

---

## Étapes de lancement

### 1. Démarrer Kafka et Keycloak

```powershell
docker compose up -d
docker compose ps
```

### 2. Démarrer les microservices backend (dans des terminaux séparés)

```powershell
.\mvnw.cmd -f discovery-service\pom.xml spring-boot:run
.\mvnw.cmd -f gateway-service\pom.xml spring-boot:run
.\mvnw.cmd -f credit-service\pom.xml spring-boot:run
.\mvnw.cmd -f notification-service\pom.xml spring-boot:run
.\mvnw.cmd -f audit-service\pom.xml spring-boot:run
```

Services existants (optionnels pour la consultation comptes/clients via le bot) :

```powershell
.\mvnw.cmd -f customer_service\pom.xml spring-boot:run
.\mvnw.cmd -f ebank-service\pom.xml spring-boot:run
```

### 3. Démarrer le chatbot Telegram (`ebank-bot`)

Renseignez votre token BotFather dans l'environnement :

```powershell
$env:TELEGRAM_BOT_ENABLED = "true"
$env:TELEGRAM_BOT_TOKEN = "<votre-token-telegram>"
.\mvnw.cmd -f ebank-bot\pom.xml spring-boot:run
```

> Les appels MCP entre `ebank-bot` et `credit-service` sont protégés par l'en-tête interne `X-MCP-API-KEY` (`MCP_INTERNAL_API_KEY`).

### 4. Démarrer l'interface Angular

```powershell
cd ebank-frontend
npm install
npm start
```

Ouvrez ensuite `http://localhost:4200`.

---

## Scénarios de démonstration et de test

1. **Dépôt depuis Angular (`client1`)** : connectez-vous, saisissez un montant et une durée, confirmez dans la fenêtre de récapitulatif et notez la référence `CRD-...`.
2. **Association et dépôt depuis Telegram (`client1`)** :
   - Dans l'espace Angular, générez un code temporaire de liaison Telegram.
   - Envoyez `/link <CODE>` au bot Telegram.
   - Demandez un crédit (montant + durée), vérifiez le récapitulatif, puis confirmez explicitement (`OUI` / `CONFIRMER`). Notez la seconde référence.
   - Vérifiez que les deux demandes (Angular et Telegram) apparaissent dans l'espace Angular de `client1`.
3. **Échange Telegram interrompu avant confirmation** :
   - Commencez une demande de crédit sur Telegram, puis envoyez `/annuler` ou arrêtez avant de confirmer.
   - Vérifiez qu'aucune nouvelle demande n'apparaît dans Angular ni en base.
4. **Décision du conseiller (`conseiller1`)** :
   - Ouvrez le tableau de bord conseiller et vérifiez les compteurs (`En attente`, `Acceptées`, `Refusées`), le délai moyen de traitement et le filtre de période.
   - Traitez la demande issue de Telegram avec un motif.
   - Vérifiez que la décision est conservée (une seconde tentative de décision renvoie `409 Conflict`).
   - Vérifiez la mise à jour du tableau de bord et du statut dans l'espace de `client1`.
5. **Contrôle d'accès côté serveur** :
   - Avec le token JWT de `client2`, appelez `GET http://localhost:9999/api/credits/<reference-client1>` → **`403 Forbidden`**.
   - Avec le token JWT de `client1`, appelez `GET http://localhost:9999/api/credits/dashboard` ou `POST http://localhost:9999/api/credits/<ref>/decision` → **`403 Forbidden`**.
6. **Résilience et idempotence Kafka** :
   - Arrêtez `notification-service`.
   - Traitez une demande depuis l'espace conseiller.
   - Redémarrez `notification-service` : vérifiez que `client1` reçoit bien sa notification.
   - Rejouez exactement le même message JSON dans le topic `credit.decided` :
     ```powershell
     docker exec -i ebank-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic credit.decided --property parse.key=true --property key.separator=:
     ```
     Collez `CRD-20261220-AB12CD:{"eventId":"<meme-eventId>",...}`.
   - Vérifiez qu'aucun doublon n'apparaît dans les notifications de `client1`.
7. **Extension — Journal d'audit (`conseiller1`)** :
   - Depuis le tableau de bord conseiller, cliquez sur **Historique** sur une demande traitée pour afficher les événements `CREDIT_CREATED` et `CREDIT_DECIDED` enregistrés par `audit-service`.

---

## Tests unitaires

```powershell
.\mvnw.cmd -f credit-service\pom.xml test
.\mvnw.cmd -f notification-service\pom.xml test
.\mvnw.cmd -f audit-service\pom.xml test
.\mvnw.cmd -f ebank-bot\pom.xml test -Dtest=TelegramBotServiceTest
```

---

## Interface & Parcours de bout en bout

L’interface Angular (`ebank-frontend`) propose un parcours séparé par rôle avec une barre latérale sombre, des icônes `lucide-angular`, un simulateur de crédit en temps réel, un centre de notifications dans l’en-tête (`GET /api/notifications/me/unread-count`) et la persistance des codes de liaison Telegram actifs après rechargement (`GET /api/credits/telegram/link-status`).

### 1. Authentification Keycloak (OIDC / PKCE)
![Connexion Keycloak](docs/screenshots/01-login-keycloak.png)

### 2. Simulateur & Dépôt de crédit (`client1` — `/client/simulateur`)
![Simulateur de crédit](docs/screenshots/02-client-simulator.png)

### 3. Suivi des demandes (`client1` — `/client/demandes`)
![Mes demandes](docs/screenshots/03-client-demandes.png)

### 4. Liaison Telegram persistante (`client1` — `/client/telegram`)
![Liaison Telegram](docs/screenshots/04-client-telegram.png)

### 5. Tableau de bord Conseiller (`conseiller1` — `/conseiller/tableau-de-bord`)
![Tableau de bord Conseiller](docs/screenshots/05-advisor-dashboard.png)

### 6. Décision & Historique du dossier (`conseiller1`)
![Historique du dossier](docs/screenshots/06-advisor-audit-drawer.png)
