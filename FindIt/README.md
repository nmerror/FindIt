# FindIt — Campus Lost & Found

BUBT • CSE 342 Advanced Programming Lab • Java 21 / Swing / MySQL 8.4 / JDBC / Maven

This is a runnable, source-code first implementation of the Java proposal (not a production deployment). It contains no preconfigured application accounts. All seven proposed tables are present; photos are re-encoded and stored in a local directory, with relative paths in MySQL. The UI uses a minimal light palette, green actions, role-specific navigation and searchable tables with photo previews.

## 1. Install and run on Arch Linux

Use a terminal in your graphical desktop session. Docker is only used to run the **actual Oracle MySQL server**, not the Java GUI. Internet access is needed for the initial package, image and Maven dependency downloads. Do not install MariaDB for this setup.

```bash
sudo pacman -Syu --needed jdk21-openjdk maven docker docker-compose unzip
sudo archlinux-java set java-21-openjdk
java -version
mvn -version
sudo systemctl enable --now docker.service
```

Extract the zip, then enter its `FindIt` folder (the one containing `pom.xml`):

```bash
unzip FindIt.zip
cd FindIt
cp .env.example .env
chmod 600 .env
nano .env
```

Change both example passwords before starting Docker. For this simple local setup, use long random alphanumeric passwords without spaces or shell metacharacters. The app password in `.env` must match the password used to initialize MySQL. Do not commit `.env` to Git.

```bash
sudo docker compose up -d --wait
sudo docker compose ps
set -a
source .env
set +a
mvn clean test
mvn compile exec:java -Dexec.args='--create-admin admin@findit.local Admin'
```

Enter a new **application administrator password** when prompted (at least 8 characters). This is not the MySQL password. If Maven's terminal prompt says input may be visible, use a private terminal. The command creates the admin once; do not run it on every launch. Student accounts are created inside the GUI.

```bash
mvn compile exec:java
```

Use the admin email `admin@findit.local` and the password you just chose. Sign out and register two student accounts for the demonstration. Run the GUI as your regular user, not root. If you use Fish shell, enter `bash` before running the `source` / `set -a` commands.

### Next time

```bash
cd /path/to/FindIt
sudo docker compose up -d --wait
set -a; source .env; set +a
mvn compile exec:java
```

Stop MySQL after closing the GUI with `sudo docker compose stop`. Restart with `up -d --wait`; data remains in the named Docker volume. Never use `docker compose down -v` unless you deliberately want to erase the database. Back up the SQL database and `findit-data/images` together.

### Existing MySQL installation (alternative)

If you already have Oracle MySQL 8.4, do not need Docker. Log in as its DBA, create a `findit` database and a local application SQL user, grant permissions on `findit.*`, then import `database/schema.sql` into `findit` as the DBA. Set `FINDIT_DB_URL=jdbc:mysql://127.0.0.1:3306/findit?sslMode=DISABLED&allowPublicKeyRetrieval=true&connectionTimeZone=UTC` (quote the URL in Bash), `FINDIT_DB_USER` and `FINDIT_DB_PASSWORD` accordingly. The default port for the bundled Docker configuration is **3307**, not 3306. Use TLS with certificate verification for any non-local database deployment.

## 2. IntelliJ IDEA or VS Code

- IntelliJ: File → Open → select `FindIt/pom.xml` (open as project). Select JDK 21 in Project SDK. Wait for Maven dependencies to download. Create an Application run configuration for `edu.bubt.findit.Main`; working directory is project root; enter `FINDIT_DB_PASSWORD` as an environment variable. Start MySQL first. Run Main. Use the terminal command above to provision the administrator.
- VS Code: open `FindIt`, install Extension Pack for Java, select JDK 21, and use the integrated terminal commands above. Maven resolves the JDBC connector. Do not download random JAR files or add libraries manually.

## 3. Demonstration checklist

Use fictitious accounts and objects. This sequence uses all four modules:

1. Register owner and finder accounts in the GUI. Sign in as the owner. Report a black wallet lost today, category Accessories, location UNKNOWN; optionally add a photo and a public description without secret marks.
2. Sign out, sign in as administrator, select Review reports, select the wallet, open details/photos and approve with a note. Sign out.
3. Sign in as finder. In Dashboard search for the wallet; select its LOST row and choose **I found this**. Enter found location (e.g. Library), date, public description and optional photograph. Submit.
4. Sign in as admin and approve the new FOUND report. Only approved reports are public. Search for wallet to confirm both are listed.
5. Sign in as owner. Open Matches and inspect the pair or select the found item in Dashboard and click **This is mine**. Enter private evidence (e.g. identifying mark inside the wallet), optionally attach an image. Claim appears as PENDING in My claims. A student must have an approved lost report to submit a claim, even for an already-found item; the app guides them to create one if needed.
6. Sign in as admin. Open Manage claims, select claim, view private evidence, approve. Both reports become MATCHED; competing pending claims for either report are rejected. After the actual physical handover, select the approved claim and click Confirm handover with a note. Claims and reports become RETURNED, and a unique return record is written in one transaction.
7. Check Summary and verify My reports/My claims as the owner. Test report rejection, editing/resubmission, filtering, invalid inputs and invalid login.

## 4. Architecture and team modules

```text
Swing forms and FindItFrame
          |
          v
AuthDao / ReportDao / MatchDao / ClaimDao interfaces
          |
          v
JDBC implementations --> PreparedStatements --> MySQL 8.4
          |
          +--> ImageStore (local JPEG files)
```

| Proposal segment | Responsibility | Source |
|---|---|---|
| 1 | Sadikul Basar: authentication, dashboard, roles | AuthDao.java, Passwords.java, Main.java, FindItFrame.java (login/dashboard) |
| 2 | Muntasir Al Simum: reporting, locations, images | ReportDao.java, ReportForm.java, ImageStore.java |
| 3 | Rajmohan Chandra Shil: matching and claims | Matching.java, MatchDao.java, ClaimDao.java (submit/list) |
| 4 | Md. Nurul Azom Arif: verification, decisions, returns | ReportDao.java (review), ClaimDao.java (decide/handover/summary), admin screens in FindItFrame.java |

The names/roles are taken from the proposal and shared project information; this is a suggested code ownership split, not evidence that team members already implemented the code.

## 5. Relational database

`database/schema.sql` is the schema, not a diagram-only document. It contains seven InnoDB tables, primary and foreign keys, unique constraints, checks, indexes and two reporting views. The app uses INSERT, SELECT, UPDATE, search/filter and JOINs (no user-facing hard delete).

| Table | Primary key | Main relationships |
|---|---|---|
| users | user_id | One user to many reports, claims, reviews and handovers |
| item_reports | report_id | Owner FK to users; LOST/FOUND; date; location precision; status |
| item_images | image_id | Report FK; optional claim FK for private evidence |
| matches | match_id | Two report FKs (one lost, one found); unique pair |
| claims | claim_id | Match and claimant FKs; decision maker FK; unique active claimant per pair |
| admin_reviews | review_id | Report and administrator FKs; review history |
| return_records | return_id | Unique claim FK; administrator FK; handover time/note |

Rules that span multiple tables (e.g. correct lost/found types, report ownership, only approving pending claims) are enforced in the Java DAO transaction layer. `public_reports` and `recovery_summary` are SQL views, not extra tables. Transactions lock the reports before claim approval and handover; the return record's unique key prevents duplicate returns. MySQL may abort a competing transaction on deadlock; retry after refreshing. Images are stored outside SQL as UUID filenames; they are not URLs or database BLOBs. Each report can have multiple photos by adding a photo on edit. Existing photos are retained; removal of individual photos is not implemented.

```mermaid
erDiagram
 users ||--o{ item_reports : submits
 users ||--o{ claims : requests
 users ||--o{ admin_reviews : performs
 users ||--o{ return_records : confirms
 item_reports ||--o{ item_images : contains
 item_reports ||--o{ matches : lost_side
 item_reports ||--o{ matches : found_side
 matches ||--o{ claims : receives
 claims |o--o{ item_images : private_evidence
 claims ||--o| return_records : produces
 item_reports ||--o{ admin_reviews : reviewed
```

## 6. Matching and OOP

Rule-based scoring (not AI): item name 40%, category 25%, color 15%, date up to 15%, location up to 5%. When either location is unknown, normalize the score over the remaining 95 points. Names/colors/categories/locations use case-insensitive token-set overlap. A found date before lost date yields zero. Automatic suggestions use a 45% threshold; a manual link can still be reviewed regardless of score. A score is never ownership proof. For this classroom dataset, matching scans approved lost/found reports; use indexed candidate selection for larger deployment.

Classes/objects: `User`, `ItemReport`, `ItemImage`, `Match`, `Claim` records encapsulate immutable model data with private fields and accessors. `ReportForm` is an abstract base; `LostReportForm` and `FoundReportForm` inherit it and override type/validation. `ReportDao.search` is overloaded. DAO interfaces provide abstraction; JDBC classes implement them. `ArrayList` and `HashMap` are used in matching. Swing ActionListeners and SwingWorkers handle events and background DB operations. SQL/image/validation exceptions are handled, and PBKDF2-HMAC-SHA256 (600,000 iterations and random salt) hashes user passwords.

## 7. Tests and known limitations

```bash
mvn test                         # JUnit core tests (DB test skipped by default)
scripts/smoke.sh                 # dependency-free Java 21 smoke test
scripts/smoke.sh --gui            # requires graphical session
FINDIT_INTEGRATION_TEST=1 mvn test # live MySQL; use disposable DB, creates test records
```

Authoring environment results: Java 21 compilation succeeded; standalone smoke test passed password, matching, report validation, image read/write and Swing login launch checks. Maven, Docker, MySQL and Maven Central access were unavailable there; JUnit and full JDBC integration were not executed. First run the integration test against a disposable MySQL instance on Arch and verify the demonstration checklist before submission.

This is a trusted, single-workstation classroom application. Direct JDBC and local file storage mean someone with OS/database credentials can bypass the app's role checks; the default connection uses no TLS because it is bound to localhost. Private evidence is hidden from other students by application logic, not an independent server security boundary. Do not deploy the current build to untrusted campus users or store real sensitive evidence without a backend API, stronger DB authorization, protected file storage, TLS and security testing. For a shared database demo across multiple devices the same image storage must also be accessible, but this is not recommended for untrusted clients. No email verification, password reset, automated image matching, notifications, or photo deletion is included. Dashboard uses searchable tables rather than cards for density. Reports with pending claims must be resolved before editing or closing. There is no automated admin provisioning from public registration.

## 8. Troubleshooting

- `Connection refused`: `sudo docker compose ps`; `sudo docker compose logs --tail=100 mysql`. Check port 3307 and that MySQL is ready.
- `Access denied`: source `.env` in the same Bash terminal. MySQL only uses initial password variables on the first creation of the volume. Editing `.env` later does not change existing MySQL passwords.
- `Table ... doesn't exist`: initialization scripts only run on a fresh volume. For an existing database import `database/schema.sql` as DBA. Check logs for SQL errors. Do not delete a volume containing useful data.
- `UnsupportedClassVersionError` or Maven target-release error: `java -version`, `mvn -version`, `archlinux-java status`; select JDK 21.
- GUI doesn't launch: run inside your graphical user session; under Wayland Swing normally uses XWayland, so ensure XWayland is installed/enabled if required. No GUI when using plain SSH without a display.
- Photo not found: run from project root or configure the same absolute `FINDIT_IMAGE_DIR` used at upload time.

References: https://wiki.archlinux.org/title/Docker ; https://archlinux.org/packages/extra/x86_64/jdk21-openjdk/ ; https://hub.docker.com/_/mysql/ ; https://dev.mysql.com/doc/connector-j/en/connector-j-installing-maven.html
