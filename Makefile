.PHONY: help setup check-java start-qdrant stop-qdrant restart-qdrant init-qdrant clean-qdrant \
        run-app build-app test-app docker-build docker-run docker-stop \
        check-ollama check-embeddings-model pull-embeddings-model switch-embeddings-model \
        check-qdrant check-all logs-qdrant shell-qdrant \
        dev test-api load-test-data perf-clean status all up

PROJECT_NAME := jroom36-notes
GREEN  := $(shell tput -Txterm setaf 2)
YELLOW := $(shell tput -Txterm setaf 3)
RED    := $(shell tput -Txterm setaf 1)
RESET  := $(shell tput -Txterm sgr0)

JAVA_VERSION := 25.0.2-tem
SDKMAN_INIT := $(HOME)/.sdkman/bin/sdkman-init.sh
EMBEDDINGS_MODEL := qwen3-embedding:4b

# Prepends SDK Man activation to any command if available.
# Ends with ; so the actual command can follow on the same recipe line.
JAVA_ACTIVATE = if [ -f "$(SDKMAN_INIT)" ]; then . "$(SDKMAN_INIT)" && sdk use java $(JAVA_VERSION) > /dev/null 2>&1 && export JAVA_HOME=$$(sdk home java $(JAVA_VERSION) 2>/dev/null); fi;

# Docker daemon check: tries multiple methods.
DOCKER_CHECK = if docker version >/dev/null 2>&1; then true; elif [ -S "$$DOCKER_HOST" ] 2>/dev/null || [ -S /var/run/docker.sock ] 2>/dev/null; then docker version >/dev/null 2>&1 || { echo "$(RED)Docker socket found but daemon unreachable. Try: export DOCKER_HOST=unix:///Users/lx2/.docker/run/docker.sock$(RESET)" >&2; exit 1; }; else echo "$(RED)Docker daemon is not running. Please start Docker Desktop$(RESET)" >&2; echo "  If Docker is running, try: export DOCKER_CONTEXT=desktop-linux" >&2; exit 1; fi

.DEFAULT_GOAL := help

help: ## Show this help message
	@echo '$(GREEN)$(PROJECT_NAME) - Note Management with Semantic Search$(RESET)'
	@echo ''
	@echo '$(YELLOW)━━━ Quick Start ━━━$(RESET)'
	@echo '  First time:  $(GREEN)make up$(RESET)'
	@echo '  After that:  $(GREEN)make dev$(RESET)'
	@echo ''
	@echo '  App:  http://localhost:8080'
	@echo '  Qdrant:  http://localhost:6333 (REST), port 6334 (gRPC)'
	@echo ''
	@echo '$(YELLOW)━━━ Prerequisites ━━━$(RESET)'
	@echo '  Java:     $(JAVA_VERSION) (SDK Man: sdk install java $(JAVA_VERSION))'
	@echo '  Docker:   Docker Desktop or Docker Engine + docker-compose'
	@echo '  Ollama:   Running on localhost:11434'
	@echo ''
	@echo '$(YELLOW)━━━ Required Ollama Model ━━━$(RESET)'
	@echo '  The app uses $(EMBEDDINGS_MODEL) for embeddings.'
	@echo '  Install it: $(GREEN)ollama pull $(EMBEDDINGS_MODEL)$(RESET)'
	@echo '  Verify:     $(GREEN)make check-embeddings-model$(RESET)'
	@echo ''
	@echo '$(YELLOW)━━━ Available Ollama Models ━━━$(RESET)'
	@echo '  nomic-embed-text    - 768-dim embedding model'
	@echo '  qwen3-embedding:4b  - 2560-dim embedding model (4B, currently active)'
	@echo '  bge-m3              - 1024-dim embedding model'
	@echo '  gemma4:e4b          - 8B general-purpose LLM'
	@echo '  qwen2.5-coder:7b    - 3584-dim code embedding (7.6B)'
	@echo '  To switch model: $$ export EMBEDDINGS_MODEL=<model>'
	@echo ''
	@echo '$(YELLOW)━━━ API Endpoints ━━━$(RESET)'
	@echo '  POST   /api/notes                         Create a note'
	@echo '  GET    /api/notes                          List notes (paginated: ?page=0&size=20)'
	@echo '  GET    /api/notes/{id}                     Get note by ID'
	@echo '  PUT    /api/notes/{id}                     Update a note'
	@echo '  DELETE /api/notes/{id}                     Delete a note'
	@echo '  POST   /api/notes/bulk                     Bulk create notes'
	@echo '  GET    /api/notes/search?q=                Semantic search (?q=&limit=10)'
	@echo '  GET    /api/notes/search/threshold?q=      Search with score threshold (?threshold=0.5)'
	@echo '  GET    /api/notes/search/stream?q=         SSE streaming search'
	@echo ''
	@echo '$(YELLOW)━━━ Commands ━━━$(RESET)'
	@echo ''
	@awk 'BEGIN {FS = ":.*## "} /^[a-zA-Z_-]+:.*## / {printf "  $(GREEN)%-20s$(RESET) %s\n", $$1, $$2}' $(MAKEFILE_LIST)
	@echo ''
	@echo '$(YELLOW)━━━ Java Version ━━━$(RESET)'
	@echo '  Requires:  Java $(JAVA_VERSION)'
	@echo '  SDK Man:   sdk install java $(JAVA_VERSION)'
	@echo '  Activate:  $$ source $$HOME/.sdkman/bin/sdkman-init.sh && sdk use java $(JAVA_VERSION)'

check-java: ## Check Java version and activate via SDK Man if available
	@echo "$(GREEN)Checking Java...$(RESET)"
	@if command -v java >/dev/null 2>&1 && java -version 2>&1 | grep -q "25"; then \
		echo "$(GREEN)✓ Java 25 is active$(RESET)"; \
	elif [ -f "$(SDKMAN_INIT)" ]; then \
		echo "$(YELLOW)Activating Java $(JAVA_VERSION) via SDK Man...$(RESET)" && \
		. "$(SDKMAN_INIT)" && sdk use java $(JAVA_VERSION) && \
		echo "$(GREEN)✓ Java $(JAVA_VERSION) activated$(RESET)"; \
	elif command -v sdk >/dev/null 2>&1 || [ -f "$(SDKMAN_INIT)" ]; then \
		echo "$(YELLOW)SDK Man found but Java $(JAVA_VERSION) not installed.$(RESET)" && \
		echo "  Run: sdk install java $(JAVA_VERSION)" && \
		exit 1; \
	else \
		echo "$(RED)✗ Java 25 not found and SDK Man is not installed.$(RESET)" && \
		echo "" && \
		echo "  Install SDK Man:" && \
		echo "    curl -s \"https://get.sdkman.io\" | bash" && \
		echo "" && \
		echo "  Or install Java $(JAVA_VERSION) directly:" && \
		echo "    https://adoptium.net/temurin/releases/?version=25" && \
		exit 1; \
	fi

setup: check-java ## Initial setup - check prerequisites and create environment file
	@echo "$(GREEN)Setting up $(PROJECT_NAME)...$(RESET)"
	@command -v docker >/dev/null 2>&1 || { echo "$(RED)Docker is not installed$(RESET)" >&2; exit 1; }
	@$(DOCKER_CHECK)
	@command -v docker-compose >/dev/null 2>&1 || { echo "$(RED)Docker Compose is not installed$(RESET)" >&2; exit 1; }
	@command -v curl >/dev/null 2>&1 || { echo "$(RED)curl is not installed$(RESET)" >&2; exit 1; }
	@if [ ! -f .env ]; then cp .env.example .env; echo "$(GREEN)Created .env file from template$(RESET)"; fi
	@echo "$(GREEN)✓ Setup complete for $(PROJECT_NAME)$(RESET)"

start-qdrant: ## Start Qdrant container
	@echo "$(GREEN)Starting Qdrant...$(RESET)"
	@$(DOCKER_CHECK)
	@docker-compose up -d qdrant
	@echo "$(GREEN)Waiting for Qdrant to be ready...$(RESET)"
	@until curl -s http://localhost:6333/health > /dev/null; do \
		echo -n "."; \
		sleep 1; \
	done
	@echo "\n$(GREEN)✓ Qdrant is ready and running$(RESET)"

stop-qdrant: ## Stop Qdrant container
	@echo "$(GREEN)Stopping Qdrant...$(RESET)"
	@docker-compose stop qdrant
	@echo "$(GREEN)✓ Qdrant stopped$(RESET)"

restart-qdrant: stop-qdrant start-qdrant ## Restart Qdrant container

init-qdrant: ## Initialize Qdrant collection and indexes
	@echo "$(GREEN)Initializing Qdrant collection for $(PROJECT_NAME)...$(RESET)"
	@dim=$$(curl -s http://localhost:11434/api/tags | python3 -c "import sys,json; ms=json.load(sys.stdin)['models']; dim=next((m['details'].get('embedding_length') for m in ms if m['name'].startswith('$(EMBEDDINGS_MODEL)')), None); print(dim or 768)") && \
	 echo "  Using vector dimension: $$dim (from model $(EMBEDDINGS_MODEL))" && \
	 curl -s -X PUT http://localhost:6333/collections/notes \
		-H "Content-Type: application/json" \
		-d "{\"vectors\": {\"size\": $$dim, \"distance\": \"Cosine\"}}" > /dev/null && \
	 echo "$(GREEN)✓ Collection 'notes' created with size $$dim$(RESET)"
	@echo "$(GREEN)Creating index on created_at field...$(RESET)"
	@curl -s -X PUT http://localhost:6333/collections/notes/index \
		-H "Content-Type: application/json" \
		-d '{"field_name": "created_at", "field_type": "datetime"}' > /dev/null
	@echo "$(GREEN)✓ Index on 'created_at' created$(RESET)"

clean-qdrant: ## Remove Qdrant container and volumes
	@echo "$(RED)Removing Qdrant container and volumes...$(RESET)"
	@docker-compose down -v
	@echo "$(GREEN)✓ Qdrant cleaned$(RESET)"

run-app: check-java ## Run Spring Boot application locally
	@echo "$(GREEN)Starting $(PROJECT_NAME) Spring Boot application...$(RESET)"
	@$(JAVA_ACTIVATE) export QDRANT_HOST=localhost && \
	 export QDRANT_PORT=6334 && \
	 export OLLAMA_HOST=http://localhost:11434 && \
	 export EMBEDDINGS_MODEL=$(EMBEDDINGS_MODEL) && \
	 mvn spring-boot:run -Dspring-boot.run.profiles=default

build-app: check-java ## Build Spring Boot application JAR
	@echo "$(GREEN)Building $(PROJECT_NAME)...$(RESET)"
	@$(JAVA_ACTIVATE) mvn clean package -DskipTests
	@echo "$(GREEN)✓ Build complete: target/$(PROJECT_NAME)-1.0.0.jar$(RESET)"

test-app: check-java ## Run tests
	@echo "$(GREEN)Running tests for $(PROJECT_NAME)...$(RESET)"
	@$(JAVA_ACTIVATE) mvn test

docker-build: build-app ## Build Docker image for Spring app
	@echo "$(GREEN)Building Docker image for $(PROJECT_NAME)...$(RESET)"
	@docker build -t $(PROJECT_NAME):latest .
	@echo "$(GREEN)✓ Docker image built: $(PROJECT_NAME):latest$(RESET)"

docker-run: ## Run full stack with Docker (Qdrant + Spring app)
	@echo "$(GREEN)Starting full stack with Docker...$(RESET)"
	@docker-compose up -d
	@echo "$(GREEN)Waiting for services...$(RESET)"
	@sleep 10
	@make init-qdrant
	@echo "$(GREEN)✓ Full stack is running for $(PROJECT_NAME)$(RESET)"
	@echo "$(YELLOW)Application available at: http://localhost:8080$(RESET)"

docker-stop: ## Stop all Docker containers
	@echo "$(GREEN)Stopping all containers...$(RESET)"
	@docker-compose down
	@echo "$(GREEN)✓ All containers stopped$(RESET)"

check-ollama: ## Check if Ollama is running
	@echo "$(GREEN)Checking Ollama...$(RESET)"
	@curl -s http://localhost:11434/api/tags > /dev/null && \
		echo "$(GREEN)✓ Ollama is running at localhost:11434$(RESET)" || \
		echo "$(RED)✗ Ollama is not running. Please start Ollama first$(RESET)"

pull-embeddings-model: ## Pull the Ollama embedding model
	@echo "$(GREEN)Pulling $(EMBEDDINGS_MODEL)...$(RESET)"
	@ollama pull $(EMBEDDINGS_MODEL)

switch-embeddings-model: check-ollama ## Interactively switch the Ollama embedding model
	@echo "$(GREEN)Available Ollama models:$(RESET)" && \
	echo && \
	models=$$(curl -s http://localhost:11434/api/tags | python3 -c "import sys,json; [print(m['name'].replace(':latest','')) for m in json.load(sys.stdin)['models']]") && \
	PS3="Select model: " && \
	select model in $$models; do \
		if [ -n "$$model" ]; then \
			sed -i '' 's/^EMBEDDINGS_MODEL := .*/EMBEDDINGS_MODEL := '"$$model"'/' $(MAKEFILE_LIST) && \
			echo "$(GREEN)✓ Switched to model: $$model$(RESET)"; \
			echo ""; \
			printf "Clear Qdrant data (embeddings will be incompatible)? [y/N] "; \
			read ans; \
			case "$$ans" in \
				[Yy]|[Yy][Ee][Ss]) \
					$(MAKE) clean-qdrant && $(MAKE) start-qdrant && $(MAKE) init-qdrant; \
					echo "$(GREEN)✓ Qdrant reinitialized for new model$(RESET)"; \
					;; \
			esac; \
			echo "  Run 'make run-app' to start with the new model"; \
			break; \
		fi; \
	done

check-embeddings-model: check-ollama ## Check that the required Ollama embedding model is installed
	@echo "$(GREEN)Checking model $(EMBEDDINGS_MODEL)...$(RESET)"
	@curl -s http://localhost:11434/api/tags | grep -q "$(EMBEDDINGS_MODEL)" && \
		echo "$(GREEN)✓ Model $(EMBEDDINGS_MODEL) is installed$(RESET)" || \
		(echo "$(RED)✗ Model $(EMBEDDINGS_MODEL) is not installed. Run: make pull-embeddings-model$(RESET)" && exit 1)

check-qdrant: ## Check if Qdrant is running
	@echo "$(GREEN)Checking Qdrant...$(RESET)"
	@curl -s http://localhost:6333/health > /dev/null && \
		echo "$(GREEN)✓ Qdrant is running at localhost:6333/6334$(RESET)" || \
		echo "$(RED)✗ Qdrant is not running. Run 'make start-qdrant'$(RESET)"

check-all: check-java check-ollama check-embeddings-model check-qdrant ## Check all services

logs-qdrant: ## View Qdrant logs
	@docker-compose logs -f qdrant

shell-qdrant: ## Open shell in Qdrant container
	@docker-compose exec qdrant /bin/bash

test-api: ## Test all API endpoints
	@echo "$(GREEN)Testing API endpoints for $(PROJECT_NAME)...$(RESET)"
	@echo "\n$(YELLOW)1. Creating note...$(RESET)"
	@curl -s -X POST http://localhost:8080/api/notes \
		-H "Content-Type: application/json" \
		-d '{"title":"Test Note for $(PROJECT_NAME)","content":"This is a test note for semantic search"}' | jq '.'
	@echo "\n$(YELLOW)2. Getting all notes...$(RESET)"
	@curl -s "http://localhost:8080/api/notes" | jq '.'
	@echo "\n$(YELLOW)3. Semantic search...$(RESET)"
	@curl -s "http://localhost:8080/api/notes/search?q=test&limit=5" | jq '.'
	@echo "\n$(GREEN)✓ API test complete for $(PROJECT_NAME)$(RESET)"

load-test-data: ## Load sample notes into the application
	@echo "$(GREEN)Loading test data into $(PROJECT_NAME)...$(RESET)"
	@curl -s -X POST http://localhost:8080/api/notes/bulk \
		-H "Content-Type: application/json" \
		-d @notes-test-data.json | jq '.'
	@echo "$(GREEN)✓ Test data loaded$(RESET)"

up: setup start-qdrant init-qdrant build-app run-app ## First time: full setup + build + start all services
	@echo "$(GREEN)✓ $(PROJECT_NAME) is up and running at http://localhost:8080$(RESET)"

dev: start-qdrant init-qdrant run-app ## Start development environment (Qdrant + App, skip setup/build)

perf-clean: ## Clean Maven and Docker cache
	@echo "$(GREEN)Cleaning caches for $(PROJECT_NAME)...$(RESET)"
	@$(JAVA_ACTIVATE) mvn clean
	@docker system prune -f
	@echo "$(GREEN)✓ Caches cleaned$(RESET)"

status: ## Show project status
	@echo "$(GREEN)=== $(PROJECT_NAME) Status ===$(RESET)"
	@echo "$(YELLOW)Project:$(RESET) $(PROJECT_NAME)"
	@echo "$(YELLOW)Directory:$(RESET) $(PWD)"
	@echo ""
	@make check-all

all: setup start-qdrant init-qdrant build-app ## Complete project setup
	@echo "$(GREEN)✓ $(PROJECT_NAME) fully setup and ready$(RESET)"
	@echo "$(YELLOW)Next steps:$(RESET)"
	@echo "  1. Run 'make run-app' to start the application"
	@echo "  2. Run 'make test-api' in another terminal to test"
	@echo "  3. Run 'make help' to see all commands"
