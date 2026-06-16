# 🔐 RBAC Admin Portal

A full-stack **Role-Based Access Control** web application built with Angular and Spring Boot. Features JWT authentication, Google OAuth2 SSO, and a role-hierarchy system for managing users across an organization.

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=java)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-green?style=flat-square&logo=springboot)
![Angular](https://img.shields.io/badge/Angular-17-red?style=flat-square&logo=angular)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?style=flat-square&logo=mysql)
![JWT](https://img.shields.io/badge/Auth-JWT-black?style=flat-square&logo=jsonwebtokens)

---

## ✨ Features

- **Custom Auth** — Sign up / login with BCrypt-hashed passwords
- **Google OAuth2 SSO** — One-click login via Google, auto-registers new users
- **JWT Security** — Stateless authentication via Bearer tokens + custom `jwtFilter`
- **Role Hierarchy** — Three roles: `ADMIN` → `SUB_ADMIN` → `USER` with enforced access control
- **Dashboard** — Live stats (total users, admins, sub-admins) + recent registrations
- **User Management** — Full CRUD: edit username/role, delete users (self-delete protected)
- **Route Guards** — Angular guards protect pages by role; unauthorized redirects handled
- **HTTP Interceptor** — Automatically attaches JWT to every outgoing API request

---

## 🛠 Tech Stack

| Layer | Technology |
|-------|-----------|
| Frontend | Angular 17 (Standalone Components, Reactive Forms, Routing) |
| Styling | Bootstrap 5 + Bootstrap Icons |
| Backend | Spring Boot 3, Spring Security, Spring Data JPA |
| Language | Java 17, TypeScript |
| Database | MySQL 8 (Hibernate/JPA) |
| Auth | JWT (jjwt library), Google OAuth2 |
| Build | Maven (backend), Angular CLI (frontend) |

---

## 📁 Project Structure

```
rbac-portal/
├── backend/                   # Spring Boot application
│   ├── src/main/java/
│   │   └── com/archit/authsystem/
│   │       ├── controller/    # REST endpoints
│   │       ├── service/       # Business logic
│   │       ├── entity/        # JPA entities (User, Role)
│   │       ├── jwt/           # JwtUtil + jwtFilter
│   │       └── config/        # Security config, OAuth2 handler
│   └── src/main/resources/
│       └── application.properties
│
└── frontend/                  # Angular application
    ├── src/app/
    │   ├── pages/             # dashboard, users, sub-admins, reports, settings
    │   ├── services/          # auth.service, user.service
    │   ├── guards/            # auth.guard, role.guard
    │   └── interceptors/      # jwt.interceptor
    └── proxy.conf.json        # Proxies /api → localhost:8080
```

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Node.js 18+ and Angular CLI
- MySQL 8.0 running locally

### Backend Setup

```bash
cd backend

# Configure your DB in src/main/resources/application.properties
spring.datasource.url=jdbc:mysql://localhost:3306/rbac_db
spring.datasource.username=root
spring.datasource.password=yourpassword

# Google OAuth2 (optional)
spring.security.oauth2.client.registration.google.client-id=YOUR_CLIENT_ID
spring.security.oauth2.client.registration.google.client-secret=YOUR_SECRET

# Run
mvn spring-boot:run
```

Backend runs at `http://localhost:8080`

### Frontend Setup

```bash
cd frontend
npm install
ng serve
```

Frontend runs at `http://localhost:4200` (proxied to backend via `proxy.conf.json`)

---

## 🔑 API Endpoints

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/api/users/register` | Public | Register new user |
| POST | `/api/users/login` | Public | Login → returns JWT |
| GET | `/api/users` | ADMIN | Get all users |
| PUT | `/api/users/{id}` | ADMIN | Update user role/username |
| DELETE | `/api/users/{id}` | ADMIN | Delete a user |
| GET | `/api/dashboard/stats` | ADMIN, SUB_ADMIN | Dashboard statistics |
| GET | `/oauth2/authorization/google` | Public | Initiate Google SSO |

---

## 🏗 Architecture

```
Angular (4200)  ──[HTTP + JWT]──▶  Spring Boot (8080)
                                        │
                              ┌─────────┴──────────┐
                              │      jwtFilter      │
                              │  (validates token,  │
                              │  sets SecurityCtx)  │
                              └─────────┬──────────┘
                                        │
                              ┌─────────┴──────────┐
                              │   Spring Security   │
                              │  @PreAuthorize      │
                              │  role-based guards  │
                              └─────────┬──────────┘
                                        │
                                    MySQL DB
```

---

## 👤 Role Permissions

| Feature | USER | SUB_ADMIN | ADMIN |
|---------|------|-----------|-------|
| View dashboard | ✅ | ✅ | ✅ |
| View users | ❌ | ✅ | ✅ |
| Edit user roles | ❌ | ❌ | ✅ |
| Delete users | ❌ | ❌ | ✅ |
| Access settings | ❌ | ❌ | ✅ |

---

## 🔒 Security Notes

- Passwords are hashed with **BCrypt** (never stored in plain text)
- JWT tokens expire after **1 hour**
- Google OAuth2 users are auto-registered with `Role.USER`
- Self-deletion is blocked at both the frontend and backend level
- The JWT secret key should be stored in environment variables in production

---

## 📸 Screenshots

> *(Add screenshots of your Dashboard, Users page, and Login page here)*

---

## 🧑‍💻 Author

**Archit** — B.Tech CSE, Manipal University Jaipur  
[GitHub](https://github.com/Archit11k)

---

## 📄 License

This project is for educational purposes.
