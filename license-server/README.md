# Karfarma MBI — Online Licensing

## Product policy
- First registration of a device starts one 30-day trial on the server.
- Annual licenses last 365 days from first activation.
- Perpetual licenses do not expire.
- A license is bound to the first device that activates it.
- Expired trials/licenses retain local business data; only protected app features should be gated.
- The server stores only a SHA-256 hash of each activation code.

## Deploy on Render
The repository root contains `render.yaml`. In Render:
1. Sign in at https://dashboard.render.com/ and connect the GitHub account that can access `izadimbi-wq/Karfarma--MBI-`.
2. Choose **New + → Blueprint**, select this repository and the `main` branch, then apply the blueprint.
3. It creates a Node web service from `license-server/` with a persistent disk at `/var/data`.
4. Add the secret environment variable `LICENSE_PRIVATE_KEY` with the full Ed25519 private PEM (instructions below), then save and deploy.
5. Confirm health check path `/health`. Once live, open `https://<your-service>.onrender.com/health`; expected response contains `"ok":true`.

**Production note:** SQLite requires persistent storage. Render persistent disks require a paid web-service plan and support only one attached service instance. The blueprint uses Starter and a 1 GB disk; check current pricing before applying. Do not use a free instance for production licensing because its filesystem is ephemeral and the process can spin down.

## Signing key pair
Generate keys locally on a trusted computer, never in the repository:
```sh
openssl genpkey -algorithm Ed25519 -out license-private.pem
openssl pkey -in license-private.pem -pubout -out license-public.pem
```
- Put the entire contents of `license-private.pem` into Render's `LICENSE_PRIVATE_KEY` secret.
- Keep the private key offline/private. Never commit it or send it in chat.
- Only `license-public.pem` belongs in the Android app.
- Back up the private key securely. Loss requires a planned signing-key rotation before the app can verify new tokens.

## API and issuing codes
- `POST /v1/trial/start` body: `{"deviceId":"..."}`
- `POST /v1/license/activate` body: `{"deviceId":"...","activationCode":"..."}`
- `POST /v1/license/status` body: `{"deviceId":"..."}`
- `GET /health`

All licensing responses are Ed25519-signed. The Android app must verify signatures against the embedded public key and check product, device ID, status, and expiry locally. Do not expose the issue-code command as a public HTTP endpoint.

Activation codes must be issued in an authenticated server shell/admin environment that accesses the same production database:
```sh
cd license-server
npm install
LICENSE_DB=/var/data/licenses.sqlite npm run issue -- annual
LICENSE_DB=/var/data/licenses.sqlite npm run issue -- perpetual
```
Do not run these commands on a separate machine with an empty database. Do not print codes in public logs.

## Android integration status
Backend deployment is prepared but not yet active. Android still requires the actual Render HTTPS URL and generated public key before trial enforcement can be enabled. It must verify Ed25519 signatures, use a stable Android device identifier, periodically refresh status, show annual/perpetual activation UI, and gate management features without deleting data. Backup/export must remain accessible after expiry.

## Operations
- Use HTTPS only; Render provides an HTTPS `onrender.com` address.
- Keep the SQLite DB at `/var/data/licenses.sqlite`; back it up.
- This service is single-instance by design with its local SQLite disk.
- Test trial start, both license types, device binding, expiry, revoked licenses, and backup/export before distribution.
