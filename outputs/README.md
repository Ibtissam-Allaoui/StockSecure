# StockSecure

Application de gestion de stock avec une API Java 21 / Spring Boot, une interface React et une base PostgreSQL. Les rôles ADMIN et EMPLOYE sont vérifiés côté API. Les mouvements enregistrent l’utilisateur connecté et les sorties sont protégées par verrou transactionnel pour éviter les stocks négatifs en accès concurrent. Les produits peuvent avoir une image référencée par une URL HTTPS.

## Démarrage local

Copiez `.env.example` vers `.env`, puis remplacez impérativement les valeurs secrètes. Pour générer un secret JWT : `openssl rand -base64 48` (utiliser une chaîne d’au moins 32 octets). En environnement de développement, `CORS_ALLOWED_ORIGINS=https://localhost`.

```sh
docker compose --env-file .env -f docker-compose.yml -f docker-compose.dev.yml up --build -d
```

Compose ajoute PostgreSQL au fichier de production, expose le site en HTTPS sur `https://localhost` et redirige HTTP. Le service Postgres n’est pas publié sur l’hôte. Certificats à créer avant le démarrage HTTPS :

```sh
mkdir -p nginx/certs
openssl req -x509 -nodes -days 365 -newkey rsa:2048 -keyout nginx/certs/privkey.pem -out nginx/certs/fullchain.pem -subj "/CN=localhost" -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
```

Le navigateur affichera un avertissement pour le certificat auto-signé. En production, monter un certificat valide dans `nginx/certs/fullchain.pem` et `nginx/certs/privkey.pem`.

## Configuration

| Variable | Rôle |
|---|---|
| `JWT_SECRET` | Clé HMAC JWT d’au moins 32 octets |
| `JWT_EXPIRATION_MS` | Durée de validité JWT en millisecondes |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Connexion PostgreSQL de l’API (base externe en production) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Compte ADMIN bootstrap (mot de passe fort, 12 caractères minimum conseillé) |
| `CORS_ALLOWED_ORIGINS` | Origines autorisées séparées par virgules |
| `LOCK_DURATION_MINUTES` | Durée de verrouillage après cinq échecs |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Identifiants PostgreSQL du compose de développement |

Le compte ADMIN est créé au démarrage uniquement si son email n’existe pas. Identifiants de test : ceux définis par `ADMIN_EMAIL` et `ADMIN_PASSWORD` dans `.env`. Créez un employé depuis l’interface ADMIN.

## Vérifications API

```sh
# Public
curl -k https://localhost/api/health
# 401 : token absent
curl -k -i https://localhost/api/products
# Connexion ADMIN : récupérer le token dans la réponse
curl -k -X POST https://localhost/api/auth/login -H 'Content-Type: application/json' -d '{"email":"admin@example.com","password":"VOTRE_MOT_DE_PASSE"}'
# Avec un token EMPLOYE et un ID produit existant : 403
curl -k -i -X DELETE https://localhost/api/products/1 -H 'Authorization: Bearer TOKEN_EMPLOYE'
```

Les endpoints de mutation produit et de gestion des utilisateurs renvoient 403 à un EMPLOYE. Les ressources protégées sans jeton JWT valide renvoient 401. Le login utilise un message générique et verrouille le compte pour la durée configurée après cinq échecs consécutifs.

## Tests, arrêt et logs

```sh
cd backend && mvn test
cd ..
docker compose --env-file .env -f docker-compose.yml -f docker-compose.dev.yml ps
docker compose --env-file .env -f docker-compose.yml -f docker-compose.dev.yml logs -f
docker compose --env-file .env -f docker-compose.yml -f docker-compose.dev.yml down
```

Pour supprimer aussi la base locale et son volume : ajoutez `-v` à `down`.
