# Karfarma MBI — Online Licensing

## Product policy
- First registration of a device starts one 30-day trial on the server.
- Annual licenses last 365 days from first activation.
- Perpetual licenses do not expire.
- A license is bound to the first device that activates it.
- Expired trials/licenses retain local business data; only protected app features should be gated.
- The server stores only a SHA-256 hash of each activation code.

## Deploy
Requires Node.js 20+, persistent disk for SQLite, HTTPS, and environment variables:
- `LICENSE_PRIVATE_KEY`: Ed25519 PEM private key. Keep it only on the server.
- `PORT`: optional, defaults to 8080.
- `LICENSE_DB`: optional SQLite file path on persistent storage.

Generate an Ed25519 key pair:
```sh
openssl genpkey -algorithm Ed25519 -out license-private.pem
openssl pkey -in license-private.pem -pubout -out license-public.pem
```
Never put the private key in the Android app or Git repository. The public key is embedded in the Android client to verify signed entitlement tokens.

Install and run:
```sh
npm install
LICENSE_PRIVATE_KEY="$(cat license-private.pem)" npm start
```

Issue codes on the server:
```sh
npm run issue -- annual
npm run issue -- perpetual
```
Deliver the printed code to the customer through a secure channel.

## API
- `POST /v1/trial/start` body: `{"deviceId":"..."}`
- `POST /v1/license/activate` body: `{"deviceId":"...","activationCode":"..."}`
- `POST /v1/license/status` body: `{"deviceId":"..."}`
- `GET /health`

All licensing responses are Ed25519-signed. The Android app must verify signatures against the embedded public key and check product, device ID, status, and expiry locally. Fail closed for protected features when the server cannot validate an expired entitlement; do not erase or lock the user's data/export/backup.

## Important deployment requirements
Use HTTPS only, persistent encrypted backups for the SQLite database, monitoring, and rate limiting at the hosting edge. Back up the database before upgrades. Do not expose the issue-code command as a public HTTP endpoint.

## Android integration still required
Set the deployed HTTPS base URL and embed only the public key in the Android client. The client must create a stable per-installation/device identifier, call trial/start on first launch, periodically refresh status, provide activation UI for annual/perpetual codes, and gate app features without deleting data. Do not ship trial enforcement until the backend is deployed and the Android signature-verification flow is tested.
