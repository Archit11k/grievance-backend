# Grievance Management API

Spring Boot 3.3.5 backend for citizen complaints, department routing, officer assignment and resolution. Uses Java 17, Spring Security, JWT, Google OAuth2, Spring Data JPA and MySQL. The Angular client lives separately.

## Local setup

1. Install JDK 17 and create a MySQL database. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `DB_PASSWORD`.
2. Set `JWT_SECRET` to a random secret of at least 32 bytes. Configure `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` with the Google callback at `http://localhost:8080/login/oauth2/code/google`. Set `PORTAL_FRONTEND_URL` to the Angular origin (default http://localhost:4200). For the current Angular development server use http://localhost:4201 and set backend `PORT=8081`. Deploy the updated login page before using the new OAuth fragment redirect.
3. Run `./mvnw spring-boot:run`. The default port is 8080. Override it with `PORT`.
4. Run `./mvnw test` for the isolated H2 tests. They do not require a running MySQL server.

**Deployment warning** — Demo seeding is off by default. Enable `PORTAL_DEMO=true` only on isolated development databases. Remove or secure any existing demo accounts before exposing the app. Rotate previously committed secrets and set fresh environment values. JWT_SECRET is required. Review the OAuth redirect and CORS origins for your deployment. Hibernate uses schema update on startup.

## Accounts

Use `Authorization: Bearer <token>` on protected endpoints. Login tokens last one hour. Google sign-in begins at `/oauth2/authorization/google`.

| Method and path under /api/users | Access and behavior |
| --- | --- |
| POST /register | Public. Send username, email and password. Creates a USER without a department. |
| POST /login | Public. Send email and password for a token, role and department. |
| PUT /change-password | Signed in. Send currentPassword and newPassword. |
| GET /api/users (base path) | ADMIN and SUB_ADMIN can list users. |
| PUT /{id} | ADMIN edits username, role and department. |
| DELETE /{id} | ADMIN deletes another user. |
| PUT /{id}/department?department=PUBLIC_WORKS | ADMIN sets a department. |
| GET /officers-by-department?department=PUBLIC_WORKS | ADMIN lists matching sub-admins. |
| GET /growth | ADMIN views daily registrations for seven days. |

## Grievances

All paths below use the /api/grievances prefix. Staff means ADMIN or SUB_ADMIN.

| Method and path | Access and behavior |
| --- | --- |
| POST (base path) | Signed in. Submit title, description, category, location and priority. Title is required. |
| GET /mine | Signed in. Lists your filings. |
| GET /track/{trackingId} | Public. Returns only trackingId, status, department, filedAt and resolvedAt. Use /mine for private details. |
| GET (base path) | Staff see their department. Only an ADMIN without a department sees all cases. |
| GET /assigned | Staff see their own assignments within their scope. Sub-admins without a department have empty queues. |
| PUT /{id}/assign?officerId=2 | ADMIN assigns or reassigns an open case to a matching SUB_ADMIN. |
| PUT /{id}/in-progress | Assigned officer in the same department or ADMIN starts assigned work. |
| PUT /{id}/resolve?note=Fixed | Assigned officer in the same department or ADMIN records a nonblank note of up to 1,000 characters. |
| PUT /{id}/close | ADMIN closes a resolved case. |
| GET /stats | ADMIN gets overall counts by status. |
| GET /department-stats | ADMIN gets counts by department and status. |

Roads and Infrastructure routes to PUBLIC_WORKS, Water Supply to WATER_RESOURCES, Electricity to ELECTRICITY, Sanitation to SANITATION and Public Safety to PUBLIC_SAFETY. Other categories go to GENERAL_ADMINISTRATION.

Cases start PENDING. Assignment sets ASSIGNED. IN_PROGRESS is optional before RESOLVED. Only RESOLVED can become CLOSED. Every hour, PENDING, ASSIGNED and IN_PROGRESS cases older than 72 hours from filing become ESCALATED. Escalation retains the officer. Unassigned escalations require assignment before work or resolution. Reassignment does not reset the filing time.

Invalid input returns 400, forbidden actions 403, missing records 404 and invalid transitions or data conflicts 409. Existing login failures return a message with a null token.

## Case inbox and assistant

Run `./setup-model.sh` from the project root before starting the server to download and checksum the quantized [MiniLM model and vocabulary](https://huggingface.co/Xenova/all-MiniLM-L6-v2). Keep the resulting ignored .models folder beside the running app or set PORTAL_MODELS to its absolute path. The model runs on the CPU via ONNX Runtime. No provider key is needed. Without the files, matching uses word overlap. Run `./mvnw test` with the files present and `./mvnw -Dportal.models=target/model-disabled test` for fallback coverage.

The Angular filing assistant supports typed English and Hindi, tracking ID lookup, filing help and optional browser dictation. Speech recognition requires a supported browser, microphone permission and HTTPS or localhost. Audio may go to the browser vendor. Text analysis is local. MiniLM is English-oriented. Hindi uses a limited civic vocabulary and translated prompts. Check the suggested category, urgency and extractive summary before applying them. A suggestion never submits, rejects, merges or resolves a case.

All routes below require a bearer token. The original array endpoints still work.

| Method and path | Behavior |
| --- | --- |
| GET /api/grievances/page?scope=mine&page=0&size=10 | Newest first. Staff can use team or assigned. Maximum size 100. |
| GET /api/grievances/{id} | Owner or authorized department staff. |
| GET /api/grievances/{id}/history | Events from this release onward. No backfilled events. |
| GET or POST /api/grievances/{id}/attachments | List metadata or upload a multipart file named file. Up to five JPEG, PNG or PDF files, 5 MB each. Closed cases are read-only. |
| GET /api/grievances/{id}/attachments/{fileId} | Download as an attachment. Signature checks are not malware scanning. |
| GET /api/notifications?page=0 | In-app inbox, 20 per page. |
| PUT /api/notifications/{id}/read | Mark a personal notice as read. |
| POST /api/assistant/suggest | Send a JSON text field for category, department, priority and summary. |
| POST /api/assistant/duplicates | Compare text with the caller’s own filings. |
| POST /api/assistant/search | Send text and scope. Returns up to eight matches from the latest 100 authorized cases. Scores indicate similarity, not probability. |
| GET /api/assistant/resolution/{id}?language=en | Staff only. Department checklist and related cases for human review. |
| POST /api/assistant/chat | Send text and language (en or hi). Task-specific help, tracking or filing suggestions. |

The inbox uses CaseEvent, Notice and Evidence tables created by Hibernate schema update. Back up MySQL before rollout. Attachments are binary data in the database. Size storage, backups and MySQL packet limits accordingly. No email or SMS provider is configured.

## 🧑‍💻 Author

**Archit** — B.Tech CSE, Manipal University Jaipur  
[GitHub](https://github.com/Archit11k)

---

## 📄 License

This project is for educational purposes.
