# Deploy PARKOVA

The Render blueprint builds one Java 21 service with the React frontend included.
It uses the existing Supabase database and a 10 GB persistent disk for recordings.
Render requires a paid service for persistent disks. Review the displayed price
before creating the service.

## Prepare accounts and credentials

Use the local administrator's Setup page to set private passwords on the driver,
guard, and administrator accounts. Save the administrator password in a password
manager. The production profile checks these three accounts against their shared
demo passwords and fails startup if an enabled account still uses one.

Keep the showcase and production databases separate. Showcase mode restores
shared demonstration passwords on startup. Store database credentials in the
ignored local .env file or the hosting provider's secret settings.

## Deploy through Render

1. Commit the source changes, Dockerfile, .dockerignore and render.yaml to your
   Git repository. Keep .env, data, media and generated local database files private.
2. In Render, create a Blueprint connected to that repository.
3. Review the service and persistent disk in render.yaml.
4. Provide DB_URL, DB_USER and DB_PASSWORD when prompted.
5. Deploy and wait for /api/ready to return HTTP 200.

Use the Supabase transaction pooler settings already verified locally.

```text
DB_URL=jdbc:postgresql://YOUR_POOLER_HOST:6543/postgres?sslmode=require&prepareThreshold=0
DB_USER=postgres.YOUR_PROJECT_REF
DB_PASSWORD=<new database password>
```

The blueprint sets postgres,production profiles, a five-connection pool, and
PARKING_MEDIA_ROOT=/var/data/media. Render supplies PORT and HTTPS. The production
profile binds to 0.0.0.0 and sets Secure session cookies.

The Docker image runs as user 10001. Its media directory must be writable by that
user. The readiness endpoint checks a database connection and creates and deletes
a temporary file in the media directory. HTTP 503 means one of those checks failed.

## Preserve existing footage

Supabase holds job metadata. The local backend/media directory holds the actual
clips and imported results. Copy its contents to the mounted /var/data/media
directory before opening existing jobs on the hosted instance. Preserve each
job's directory name and relative paths.

After copying, compare file counts and SHA-256 checksums. Keep a backup of the
source media until hosted playback has been verified. Back up PostgreSQL and
media together to keep the metadata and recordings consistent.

## Verify the hosted application

1. Open the HTTPS URL and register a test driver.
2. Log in as admin and verify that Setup, reports and Vision Lab load.
3. Create a booking, attempt an overlapping booking, and verify the conflict.
4. Admit the booked vehicle as guard, submit occupancy observations, and exit.
5. Verify the fee, simulated payment retry, receipt and released slot.
6. Sign in as a different driver and confirm the first driver's receipt is denied.
7. Export a Vision Lab job, process its clips in Colab, and import the matching
   results archive. Verify recorded events against the video in Live Monitor.
8. Restart the hosted service. Confirm the booking still exists and the uploaded
   video still plays. Verify WebSocket updates after reconnecting.

Use one instance with the current in-process WebSocket broker and replay
coordinator. Finish or stop active replays before a deploy. Browser sessions
require sign-in again after a restart.

Driver access to session history, payments and receipts now requires the session's
specific booking. A guard handles walk-in sessions with no linked booking.
The payment gateway remains simulated. Real payment processing needs a provider
integration and settlement reconciliation before charging customers.

## Local container check

```powershell
docker build -t parkova .
docker volume create parkova-media
docker run --rm --name parkova -p 8082:8080 --env-file .env --env SPRING_PROFILES_ACTIVE=postgres --env PARKING_MEDIA_ROOT=/var/data/media --mount source=parkova-media,target=/var/data parkova
```

The postgres profile permits a local HTTP check. The hosted production profile
uses Secure cookies and should be accessed through HTTPS.

Sources

- [Render persistent disks](https://render.com/docs/disks)
- [Render blueprint reference](https://render.com/docs/blueprint-spec)
