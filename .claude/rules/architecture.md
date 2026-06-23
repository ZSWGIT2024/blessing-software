# Architecture

## Backend (`src/main/java/com/itheima/`)

Standard Spring Boot layered architecture with ~33 controllers, ~51 service impls, ~44 mappers (MyBatis XML):

| Layer | Package | Role |
|-------|---------|------|
| Controller | `controller/` | REST endpoints |
| Service | `service/` + `impl/` | Business logic |
| Mapper | `mapper/` | MyBatis data access (`mapper/*.xml` in resources) |
| Entity | `pojo/` | Domain objects |
| Document | `document/` | Elasticsearch document models |
| Repository (ES) | `es/` | Elasticsearch repositories |
| DTO | `dto/` | Request/response objects |
| Config | `config/` | Spring config classes |
| WebSocket | `websocket/` | Real-time messaging |

**Key modules:** Article/Category, Comment, Media/Upload, User/Auth, Social/Follow/Friend, Group/World Chat, VIP/Payment, Points/Exp/Level, Admin, Feedback, Emoji, Favorites, Danmaku, AvatarFrame, Search (Elasticsearch).

**Auth:** Custom JWT via `LoginInterceptor` (not Spring Security). `AuthService` issues tokens, `ThreadLocalUtil` stores user claims.

**Real-time:** WebSocket at `/ws/chat` via `ChatWebSocketHandler`, auth via `ChatWebSocketInterceptor`.

## Frontend (`frontend/src/`)

Vue 3 Composition API + Pinia:

| Directory | Purpose |
|-----------|---------|
| `api/` | Axios modules per domain |
| `stores/` | Pinia stores (userInfo, token, room) |
| `utils/` | requests.js (axios), websocket.js |
| `views/` | Page components |
| `components/` | Reusable components |
| `composables/` | Vue composables |
| `router/` | Vue Router config |

**HTTP Client:** Shared axios instance. Request interceptor attaches Bearer token. Response interceptor handles 401 auto-refresh with request queuing.

**WebSocket:** `WebSocketService` singleton. Supports message, typing, read, online/offline, group, world message types with ping/pong heartbeat.
