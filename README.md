# TaskFlow — Full-Stack Task Management Application

A production-ready, full-stack task management and team collaboration platform.

**Stack:** React (Vite) + Tailwind CSS · **Java 17 + Spring Boot + MongoDB (Spring Data)** · STOMP/SockJS WebSocket · JWT Auth

> This backend was rewritten from Node.js/Express to **Java (Spring Boot)**. It uses the
> same MongoDB database and the same REST API contract, so the React frontend works
> against it unmodified except for the real-time transport (see the note below).

## Features

- **Authentication & Authorization** — JWT-based auth, role-based access control (Admin & Member), implemented with Spring Security
- **Task Management** — Full CRUD, assignment, status (To Do / In Progress / Review / Done), priority levels, due dates, tags, comments
- **Search, Filter, Sort & Pagination** — on the tasks list (by title/description, status, priority, assignee, due date; sortable; paginated) via dynamic MongoTemplate queries
- **Real-Time Collaboration** — STOMP over SockJS powers live task updates, presence (online/offline), and instant notifications
- **Notification System** — In-app notification center with unread counts, mark-as-read, and live pushes
- **Dashboard** — Stats cards, status/priority breakdown charts, 7-day completion trend, recent tasks
- **Activity Log** — Auditable history of actions across the workspace (admins see everything, members see their own)
- **Profile Page** — Update name, avatar, bio, and password
- **Team Management (Admin)** — Promote/demote roles, activate/deactivate, remove users
- **Responsive UI** — Works cleanly on mobile, tablet, and desktop

## Project Structure

```
task-manager/
├── backend/                         # Java 17 + Spring Boot
│   ├── pom.xml
│   ├── .env.example
│   └── src/main/
│       ├── java/com/taskflow/backend/
│       │   ├── BackendApplication.java
│       │   ├── config/              # Security, MongoDB auditing, WebSocket/STOMP, DataSeeder
│       │   ├── security/            # JwtUtil, JwtAuthenticationFilter, UserPrincipal, ...
│       │   ├── model/               # User, Task, Comment, Notification, ActivityLog (+ enums)
│       │   ├── repository/          # Spring Data MongoDB repositories
│       │   ├── dto/request|response # Request/response DTOs (serialize as `_id` for frontend compatibility)
│       │   ├── service/             # Auth, User, Task, Notification, Dashboard, ActivityLog, Realtime, Presence
│       │   ├── controller/          # REST controllers
│       │   └── exception/           # Global exception handling
│       └── resources/application.yml
└── frontend/                        # React (unchanged, except SocketContext)
    └── src/
        ├── api/                     # axios instance + endpoint wrappers
        ├── components/
        ├── context/                 # AuthContext, SocketContext (now STOMP/SockJS)
        ├── pages/
        └── utils/helpers.js
```

---

## 1. Prerequisites

- **Java 17** (JDK) — `java -version`
- **Maven 3.9+** — `mvn -version`
- **Node.js 18+** and npm — for the frontend
- **MongoDB** — local install or a free MongoDB Atlas cluster

## 2. Open the Project in VS Code

1. Extract/copy the `task-manager` folder anywhere on your machine.
2. Open VS Code → **File → Open Folder** → select the `task-manager` folder.
3. Install the **Extension Pack for Java** (Microsoft) if you want in-editor Java support.
4. Open two integrated terminals: one for `backend`, one for `frontend`.

## 3. Install Dependencies

**Backend** — Maven downloads dependencies automatically on first build:
```bash
cd backend
mvn clean install -DskipTests
```

**Frontend**:
```bash
cd frontend
npm install
```

## 4. Create the `.env` Files

**backend/.env**:
```bash
cd backend
cp .env.example .env
```
```
PORT=5000
MONGO_URI=mongodb://127.0.0.1:27017/task_manager
JWT_SECRET=replace_this_with_a_long_random_secret_key_min_32_chars
JWT_EXPIRATION_MS=604800000
CLIENT_URL=http://localhost:5173
```
> This is loaded automatically at startup (via the `spring-dotenv` dependency), the same way the old Node backend worked.
> Generate a strong `JWT_SECRET`: `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"` (or any random 32+ character string).

**frontend/.env**:
```bash
cd frontend
cp .env.example .env
```
```
VITE_API_URL=http://localhost:5000/api
VITE_SOCKET_URL=http://localhost:5000
```

## 5. Connect MongoDB

**Option A — Local MongoDB**
1. Install MongoDB Community Edition: https://www.mongodb.com/docs/manual/installation/
2. Start it: `mongod`
3. Keep `MONGO_URI=mongodb://127.0.0.1:27017/task_manager` in `backend/.env`

**Option B — MongoDB Atlas (cloud, recommended for deployment)**
1. Create a free cluster at https://www.mongodb.com/cloud/atlas
2. Create a database user and allow your IP (or `0.0.0.0/0` for testing)
3. Copy the connection string and set it as `MONGO_URI` in `backend/.env`, e.g.:
   ```
   MONGO_URI=mongodb+srv://<user>:<password>@cluster0.xxxxx.mongodb.net/task_manager
   ```

## 6. (Optional) Seed Sample Data

From the `backend` folder, with MongoDB reachable:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=seed
```
This clears and reloads:
| Role   | Email               | Password   |
|--------|---------------------|------------|
| Admin  | admin@example.com   | admin123   |
| Member | alice@example.com   | member123  |
| Member | bob@example.com     | member123  |

Plus 5 sample tasks. Stop the process (Ctrl+C) once seeding finishes — it's a one-time job. **Note:** the first user ever registered with `role: "admin"` in the request body also automatically becomes an admin (bootstrap rule) — after that, only existing admins can promote others via the Team page.

## 7. Run Both Frontend and Backend

**Backend** (from `backend/`):
```bash
mvn spring-boot:run
```
Runs on `http://localhost:5000`.

**Frontend** (from `frontend/`):
```bash
npm run dev
```
Runs on `http://localhost:5173`. Open that URL in your browser.

Log in with the seeded admin account, or register a new account (defaults to the `member` role).

## 8. Test APIs with Postman

Base URL: `http://localhost:5000/api`

Key endpoints (identical contract to the previous Node version):
| Method | Endpoint                        | Description                     | Auth        |
|--------|----------------------------------|----------------------------------|-------------|
| POST   | `/auth/register`                | Register a new user              | Public      |
| POST   | `/auth/login`                   | Login, returns JWT               | Public      |
| GET    | `/auth/me`                      | Get current user                 | Bearer      |
| GET    | `/tasks?search=&status=&priority=&sortBy=&order=&page=&limit=` | List tasks (filters/search/sort/pagination) | Bearer |
| POST   | `/tasks`                        | Create task                      | Bearer      |
| GET    | `/tasks/:id`                    | Get single task                  | Bearer      |
| PUT    | `/tasks/:id`                    | Update task                      | Bearer      |
| DELETE | `/tasks/:id`                    | Delete task                      | Bearer      |
| POST   | `/tasks/:id/comments`           | Add a comment                    | Bearer      |
| GET    | `/users`                        | List users                       | Bearer      |
| PUT    | `/users/profile`                | Update own profile                | Bearer      |
| PUT    | `/users/:id`                    | Update role/status (admin)       | Bearer/Admin|
| DELETE | `/users/:id`                    | Delete user (admin)              | Bearer/Admin|
| GET    | `/notifications`                | List notifications               | Bearer      |
| PUT    | `/notifications/:id/read`       | Mark one as read                 | Bearer      |
| PUT    | `/notifications/read-all`       | Mark all as read                 | Bearer      |
| GET    | `/dashboard/stats`              | Dashboard statistics              | Bearer      |
| GET    | `/activity`                     | Activity log                     | Bearer      |
| GET    | `/health`                       | Health check                     | Public      |

**Steps in Postman:**
1. `POST /api/auth/login` with `{ "email": "admin@example.com", "password": "admin123" }` → copy the `token` from the response.
2. In subsequent requests, add header `Authorization: Bearer <token>`.
3. Import into a Postman Collection, or set the token as a collection variable for convenience.

## 9. Real-time transport note (important)

The original Node backend used **Socket.IO**. Java doesn't speak that exact wire
protocol, so this Spring Boot backend exposes real-time updates over
**STOMP/SockJS** instead, at `ws://localhost:5000/ws`:
- `/topic/tasks` — broadcast task created/updated/deleted events
- `/topic/presence` — broadcasts the list of currently-online user ids
- `/user/queue/notifications` — private per-user notification push

The frontend's `src/context/SocketContext.jsx` has already been updated to use
`@stomp/stompjs` + `sockjs-client` instead of `socket.io-client`, so no extra work
is needed — just run `npm install` as usual.

## 10. Deploy the Project

**Backend (Render / Railway / Fly.io / a VPS):**
1. Push the `backend` folder to a Git repository.
2. Build command: `mvn clean package -DskipTests`. Start command: `java -jar target/backend.jar`.
3. Set environment variables (`MONGO_URI`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `CLIENT_URL` = your deployed frontend URL, `PORT` if required by the platform).
4. Use MongoDB Atlas as your database (see step 5, Option B).

**Frontend (Vercel / Netlify):**
1. Push the `frontend` folder to a Git repository.
2. Import the project; framework preset: Vite. Build command: `npm run build`. Output directory: `dist`.
3. Set environment variables `VITE_API_URL` and `VITE_SOCKET_URL` to your deployed backend's URL (e.g. `https://your-api.onrender.com/api` and `https://your-api.onrender.com`).
4. Deploy — Vercel/Netlify will give you a public URL.

**After deploying both:**
- Update `CLIENT_URL` in the backend's environment variables to match your deployed frontend URL exactly (CORS + STOMP handshake depend on this).
- Redeploy the backend if you change env vars after the first deploy.

---

## Troubleshooting

- **"MongoDB connection error" / connection refused** — confirm `mongod` is running locally, or that your Atlas IP allowlist/user credentials are correct.
- **Build fails on `mvn clean install`** — confirm `java -version` reports 17+ and `mvn -version` reports 3.9+; Maven needs internet access on first run to download dependencies from Maven Central.
- **CORS errors in the browser** — make sure `CLIENT_URL` in `backend/.env` exactly matches the URL the frontend is served from (including protocol and port).
- **Socket not connecting / no live updates** — check `VITE_SOCKET_URL` points at the backend root (not `/api`), and that you're logged in (the STOMP `CONNECT` frame sends the JWT for auth).
- **401 errors after login** — the JWT may have expired; log out and log back in, or increase `JWT_EXPIRATION_MS`.
- **`mvn spring-boot:run` fails with "package does not exist"** — run `mvn clean install -DskipTests` first to let Maven resolve dependencies, then retry.
