# TaskFlow Backend (Java / Spring Boot)

Java rewrite of the TaskFlow API. Same MongoDB database and same REST contract the
React frontend already expects — the frontend needed no changes to its `api/` layer.

**Stack:** Java 17 · Spring Boot 3.3 · Spring Data MongoDB · Spring Security (JWT) · STOMP/SockJS WebSocket

## Run locally

```bash
cp .env.example .env      # then edit MONGO_URI / JWT_SECRET
mvn spring-boot:run
```

Seed demo data (admin + 2 members + 5 tasks):
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=seed
```
Then start normally again (the `seed` profile only needs to run once).

## Build a runnable jar
```bash
mvn clean package
java -jar target/backend.jar
```

## Real-time transport note

The original Node backend used Socket.IO. Java can't speak that exact protocol, so this
backend exposes real-time updates over **STOMP/SockJS** at `ws://localhost:5000/ws`
instead:
- Subscribe to `/topic/tasks` for task created/updated/deleted broadcasts.
- Subscribe to `/user/queue/notifications` for private notifications.
- Authenticate the STOMP `CONNECT` frame with header `Authorization: Bearer <jwt>`.

The frontend's `SocketContext.jsx` has been updated accordingly (see the frontend README).

See the root `README.md` for full setup, MongoDB connection, Postman testing, and deployment instructions.
