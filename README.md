# Campus Lost & Found

Spring Boot 3.5 / Java 17 application for campus lost-item reports, controlled claims, security-desk handover, and administrator oversight.

## Run

Install Java 17+ and Maven, then run:

```sh
mvn spring-boot:run
```

The app listens on port 8082 unless `PORT` is set. It uses a file-based H2 database by default, so data persists across restarts. Set `LOST_FOUND_DB_PATH` to change its location. Uploaded images are stored outside the project under `${user.home}/lost-and-found/uploads`; set `LOST_FOUND_UPLOAD_DIR` to change that directory.

## First administrator

Set `INITIAL_ADMIN_ROLL_NUMBER` and `INITIAL_ADMIN_PASSWORD` before the first launch. The roll number must be exactly 10 letters/digits. The password must be at least 12 characters and include uppercase/lowercase letters, a digit, and a symbol. The application creates this account only if it does not already exist. There are no default accounts or passwords.

Example (use your own secure values):

```sh
export INITIAL_ADMIN_ROLL_NUMBER=ADMIN00001
export INITIAL_ADMIN_PASSWORD='use-a-unique-strong-password'
mvn spring-boot:run
```

After the first launch, remove those environment variables. Use the admin page to create security accounts. Admin credentials should be kept in the deployment's secret/environment-variable manager, never committed to source control.

## Student registration

Open student registration is disabled. Set `REGISTRATION_ALLOWED_ROLL_NUMBERS` to a comma-separated list of campus-approved roll numbers; only those IDs may create student accounts. For larger deployments, connect the registration flow to the institution's verified identity or email-OTP service before opening registration broadly.

## Key workflow

1. A finder files a report and records five private identifying details. Found-item reports begin in `AWAITING_SECURITY`.
2. Security staff record receipt of the physical item. It then becomes claimable.
3. A student provides known details. Matching is exact after case/punctuation normalization; four of five are required by default. Answers and results are recorded for review.
4. Security checks the student's campus ID against the verified claimant record before confirming the physical handover.
5. Pending handovers reopen after seven days by default. Admins can adjust policy, manage users/reports, resolve stuck items, and review audit/activity records.

## Configuration and deployment notes

- `REGISTRATION_ALLOWED_ROLL_NUMBERS`: approved student IDs, comma-separated.
- `INITIAL_ADMIN_ROLL_NUMBER`, `INITIAL_ADMIN_PASSWORD`: one-time first-admin bootstrap.
- `LOST_FOUND_DB_PATH`: H2 database file path (do not put the database in a public web directory).
- `LOST_FOUND_UPLOAD_DIR`: image storage location.
- `PENDING_EXPIRY_CHECK_MS`: how often stale claims are checked (default 15 minutes).
- Put the app behind HTTPS in production and configure proxy-level rate limits for login and registration. The built-in login failure limit is process-local and should not replace edge rate limiting in a multi-instance deployment.
- Take backups of both the H2 database and the upload directory.
- Bootstrap assets are served from the app's local WebJar; pages do not depend on a public CDN.

## Build

```sh
mvn test
mvn package
```
