# Grievance Management API

Spring Boot 3.3.5 backend for citizen complaints, department routing, officer assignment and resolution. Uses Java 17, Spring Security, JWT, Google OAuth2, Spring Data JPA and MySQL. The Angular client lives separately.

## Local setup

1. Install JDK 17 and create a MySQL database. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `DB_PASSWORD`.
2. Set `JWT_SECRET` to a random secret of at least 32 bytes. Configure `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` with the Google callback at `http://localhost:8080/login/oauth2/code/google`. The OAuth handler redirects to the local Angular client on port 4200.
3. Run `./mvnw spring-boot:run`. The default port is 8080. Override it with `PORT`.
4. Run `./mvnw test` for the isolated H2 tests. They do not require a running MySQL server.

**Deployment warning** — DataInitializer creates demo accounts with fixed passwords. Disable demo seeding and remove or secure existing demo accounts before exposing the app. Review the OAuth redirect and CORS origins for your deployment. Hibernate uses schema update on startup.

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

## 🧑‍💻 Author

**Archit** — B.Tech CSE, Manipal University Jaipur  
[GitHub](https://github.com/Archit11k)

---

## 📄 License

This project is for educational purposes.
