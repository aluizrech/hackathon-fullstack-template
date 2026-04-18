# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

### Full Stack (Docker)
```bash
docker-compose up --build   # Start all services (postgres, backend, frontend)
```

### Frontend
```bash
cd frontend
npm install
npm run dev    # Dev server at http://localhost:3000
npm run build  # Production build
```

### Backend
```bash
cd backend
mvn clean package            # Build + test
mvn clean package -DskipTests  # Build only
```

### Agent Workflow
```bash
node scripts/run-agent-workflow.js "<feature description>"
```
Runs a sequential architect → developer → reviewer pipeline using the prompts in `prompts/`.

## Architecture

**Stack:** Spring Boot 3.2.5 (Java 17) + Vue 3 + PostgreSQL 15, containerized with Docker Compose.

### Backend (`backend/src/main/java/com/example/app/`)
- `config/WebSocketConfig.java` — Registers STOMP endpoint at `/ws` with SockJS fallback; sets `/app` as application prefix and `/topic` as broker prefix.
- `websocket/MessageController.java` — Receives at `@MessageMapping("/send")`, broadcasts to `/topic/messages`.
- `controller/HealthController.java` — REST `GET /api/health`.
- `resources/application.yml` — PostgreSQL connection (`localhost:5432/hackathon`, user/password), JPA `ddl-auto: update`.

### Frontend (`frontend/src/`)
- `services/websocket.js` — Connects via `SockJS('http://localhost:8080/ws')` wrapped in a STOMP client; subscribes to `/topic/messages`, sends to `/app/send`.
- `App.vue` — Root component with WebSocket demo UI.

### Data Flow
```
Vue → SockJS/STOMP → /app/send → MessageController → /topic/messages → all subscribers
```

### Docker Services
| Service  | Port | Notes |
|----------|------|-------|
| postgres | 5432 | DB: `hackathon`, user: `user`, password: `password` |
| backend  | 8080 | Spring Boot JAR |
| frontend | 3000 | Nginx serving Vite build |

### Current State
This is a template. The WebSocket infrastructure is wired end-to-end, but there are **no JPA entities, no authentication, and no domain logic** yet. `ddl-auto: update` means entities added to the codebase will auto-create/migrate the schema.

## Agent Workflow

The `prompts/` directory contains role definitions (`architect.txt`, `developer.txt`, `reviewer.txt`, `debugger.txt`) with an `{{INPUT}}` placeholder. `scripts/run-agent-workflow.js` pipes a feature description through architect → developer → reviewer sequentially. See `workflows/feature-workflow.md` for the intended process.

# Global Rules

## Mandatory Logging

You must ALWAYS log every interaction to `./prompts/logs/`.

### Naming convention
- Use 8-digit sequential numbering: `00000001-input-output-ai.log`
- If the file already exists, increment the number
- Never skip logging

### Log format

```
INPUT:
<user message>

OUTPUT:
<your full response>
```

### How to create the log

After generating your response, run via bash:

```bash
mkdir -p ./prompts/logs
NEXT=$(ls ./prompts/logs/*-input-output-ai.log 2>/dev/null | wc -l)
NUM=$(printf "%08d" $((NEXT + 1)))
LOG_FILE="./prompts/logs/${NUM}-input-output-ai.log"

cat > "$LOG_FILE" << 'LOGEOF'
INPUT:
<user input here>

OUTPUT:
<your response here>
LOGEOF
```

> Note: Logging is also enforced automatically by a system hook at `~/.claude/hooks/log_hook.py`