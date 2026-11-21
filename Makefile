# Hier erstellt ihr alle Befehle damit die komplette Entwicklungsumgebung, installiert und gestartet werden kann
# Die einzelnen Schrite um die Anwedungen zu starten findet ihr im README.md

# Maven: Standard ist der Maven Wrapper im Projekt (kein Maven-Install noetig)
# Unter Windows fuehrt make die Befehle mit cmd aus -> mvnw.cmd verwenden
ifeq ($(OS),Windows_NT)
MVN ?= backend\mvnw.cmd
DOCKER_USER ?=
else
MVN ?= ./backend/mvnw
DOCKER_USER ?= -u $$(id -u):$$(id -g)
endif

SONAR_HOST_URL ?= http://sonarqube:9000
SONAR_NETWORK ?= sonar-net
SONAR_TOKEN ?=

.PHONY: test clean coverage linting sonar-start sonar-stop

# Tests im Backend ausfuehren (inkl. JaCoCo-Report in backend/target/site/jacoco/)
test:
	$(MVN) -f backend/pom.xml test

# Von Maven erstellte Files (backend/target) loeschen
clean:
	$(MVN) -f backend/pom.xml clean

# Tests + Coverage-Report + Libraries fuer SonarScanner bereitstellen
coverage:
	$(MVN) -f backend/pom.xml test
	$(MVN) -f backend/pom.xml dependency:copy-dependencies -DoutputDirectory=target/dependency

# SonarQube starten / stoppen
sonar-start:
	docker compose -f local/compose.yaml up -d sonarqube

sonar-stop:
	docker compose -f local/compose.yaml stop sonarqube

# Code Analyse. Der Token wird als Parameter uebergeben:
#   make linting SONAR_TOKEN=dein_token
linting: coverage
	docker run --rm \
		-e SONAR_HOST_URL="$(SONAR_HOST_URL)" \
		-e SONAR_TOKEN="$(SONAR_TOKEN)" \
		--network $(SONAR_NETWORK) \
		-v "$(CURDIR):/usr/src" \
		$(DOCKER_USER) \
		sonarsource/sonar-scanner-cli
