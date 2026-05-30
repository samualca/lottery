COMPOSE ?= $(shell if command -v docker-compose >/dev/null 2>&1; then echo docker-compose; else echo docker compose; fi)

.PHONY: build up start detached stop down restart logs ps test package clean

build:
	$(COMPOSE) build

up: start

start:
	$(COMPOSE) up --build

detached:
	$(COMPOSE) up --build -d

stop:
	$(COMPOSE) stop

down:
	$(COMPOSE) down

restart:
	$(COMPOSE) down
	$(COMPOSE) up --build

logs:
	$(COMPOSE) logs -f

ps:
	$(COMPOSE) ps

test:
	docker run --rm -v "$(CURDIR)":/app -w /app maven:3.9.9-eclipse-temurin-17 mvn test

package:
	docker run --rm -v "$(CURDIR)":/app -w /app maven:3.9.9-eclipse-temurin-17 mvn package

clean:
	$(COMPOSE) down -v
