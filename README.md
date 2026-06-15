# jroom36-notes

Note Management with Semantic Search

Spring Boot 4.x application using Java 25 preview features, WebFlux, Qdrant vector database, and Ollama embeddings.

## Prerequisites

- Java 25 (with preview features, Temurin `25.0.2-tem` via SDK Man)
- Docker & Docker Compose
- Ollama running at `localhost:11434`
- Python 3 (for `init-qdrant` dimension detection)

## Quick Start

```bash
make up      # full setup: Qdrant → init → build → run
```

After the first time:

```bash
make dev     # Qdrant + app (skip setup/build)
```

## Ollama Models

The default embedding model is `qwen3-embedding:4b` (2560-dim). Install it:

```bash
make pull-embeddings-model
```

Available models:

| Model | Dimensions | Size |
|---|---|---|
| `qwen3-embedding:4b` | 2560 | 4.0B |
| `bge-m3` | 1024 | 566MB |
| `nomic-embed-text` | 768 | 137MB |
| `qwen2.5-coder:7b` | 3584 | 7.6B |

Switch models interactively:

```bash
make switch-embeddings-model
```

This lists installed models, updates `EMBEDDINGS_MODEL` in the Makefile, and offers to clean/recreate Qdrant if dimensions differ.

## Make Targets

| Target | Description |
|---|---|
| `make up` | First-time: setup + Qdrant + init + build + run |
| `make dev` | Development: start Qdrant + init + run app |
| `make run-app` | Start Spring Boot application |
| `make build-app` | Build the application JAR |
| `make test-app` | Run tests |
| `make start-qdrant` | Start Qdrant container |
| `make stop-qdrant` | Stop Qdrant container |
| `make restart-qdrant` | Restart Qdrant container |
| `make init-qdrant` | Create Qdrant collection (auto-detects vector dimension) |
| `make clean-qdrant` | Remove Qdrant container and volumes |
| `make switch-embeddings-model` | Interactively switch embedding model |
| `make pull-embeddings-model` | Pull the configured embedding model |
| `make check-embeddings-model` | Check if the embedding model is installed |
| `make check-ollama` | Check if Ollama is running |
| `make check-qdrant` | Check if Qdrant is running |
| `make check-all` | Check all services |
| `make load-test-data` | Load sample notes from `notes-test-data.json` |
| `make test-api` | Test all API endpoints |
| `make docker-build` | Build Docker image |
| `make docker-run` | Full stack with Docker |
| `make docker-stop` | Stop all Docker containers |
| `make logs-qdrant` | View Qdrant logs |
| `make shell-qdrant` | Open shell in Qdrant container |
| `make status` | Show project status |
| `make perf-clean` | Clean Maven and Docker cache |
| `make help` | Show this help message |

## API Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/notes` | Create a note (body: `{"content": "..."}`) |
| GET | `/api/notes/{id}` | Get note by ID |
| GET | `/api/notes` | List all notes (`?page=0&size=20`) |
| PUT | `/api/notes/{id}` | Update a note |
| DELETE | `/api/notes/{id}` | Delete a note |
| POST | `/api/notes/bulk` | Bulk create notes |
| GET | `/api/notes/search?q=...&limit=10` | Semantic search |
| GET | `/api/notes/search/threshold?q=...&threshold=0.5&limit=10` | Search with score threshold |
| GET | `/api/notes/search/stream?q=...&limit=10` | Streaming search (SSE) |

Notes contain only `content` (required) — no title. Embedding vector is generated automatically and stored in Qdrant.

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `EMBEDDINGS_MODEL` | `qwen3-embedding:4b` | Ollama model for embeddings |
| `OLLAMA_HOST` | `http://localhost:11434` | Ollama server URL |
| `QDRANT_HOST` | `localhost` | Qdrant host |
| `QDRANT_PORT` | `6333` | Qdrant REST port |

## Project Structure

```
jroom36-notes/
├── Makefile
├── pom.xml
├── docker-compose.yml
├── Dockerfile
├── notes-test-data.json
├── .env.example
├── .gitignore
└── src/main/
    ├── java/io/github/jroom36/notes/
    │   ├── Jroom36NotesApplication.java
    │   ├── controller/ReactiveNoteController.java
    │   ├── service/ReactiveNoteService.java
    │   ├── service/ReactiveEmbeddingService.java
    │   ├── repository/ReactiveQdrantNoteRepository.java
    │   ├── client/OllamaClient.java
    │   ├── client/QdrantClient.java
    │   ├── model/Note.java
    │   ├── model/NoteRequest.java
    │   ├── model/NoteDocument.java
    │   ├── model/SearchResult.java
    │   ├── config/OllamaConfig.java
    │   ├── config/QdrantConfig.java
    │   ├── config/WebClientConfig.java
    │   └── exception/GlobalErrorHandler.java
    └── resources/
        ├── application.yml
        └── application-docker.yml
```
