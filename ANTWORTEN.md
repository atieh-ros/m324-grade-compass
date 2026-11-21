# M324 – Aufgaben 2 (Software Tests) und 3 (Linting)

> Alle Zahlen stammen aus den eigenen Läufen vom 20.11.2026 (`make test`, JaCoCo, SonarQube Community Build 26.11).

---

## 2 Software Tests

### Tests ausführen

**Wie viele Tests werden ausgeführt? Wie viele schlagen fehl?**
Im Originalprojekt: **44 Tests, 0 Failures, 0 Errors** (`BUILD SUCCESS`).
Zusammensetzung: CreateSubjectRequestTest 9 (inkl. 6 parametrisierte Fälle), SubjectRepositoryTest 8, SubjectControllerTest 9, SubjectIntegrationTest 7, SubjectServiceTest 6, GradeServiceTest 4, GradeCompassApplicationTests 1.

**Makefile mit `test` und `clean`** → siehe `Makefile` im Hauptverzeichnis:

```makefile
test:
	mvn -f backend/pom.xml test
clean:
	mvn -f backend/pom.xml clean
```

`-f` gibt an, wo das `pom.xml` liegt, so kann `make test` im Hauptverzeichnis ausgeführt werden.

**Testklassen den Testarten zuordnen**

| Testklasse | Testart | Erkennbar an |
|---|---|---|
| SubjectServiceTest, GradeServiceTest | Unit Test | `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks` |
| CreateSubjectRequestTest | Unit Test | keine Spring-Annotation, nur der Validator |
| SubjectControllerTest (neu: GradeControllerTest) | Controller Test | `@WebMvcTest`, `@MockitoBean`, `MockMvc` |
| SubjectRepositoryTest | Repository Test | `@DataJpaTest` |
| SubjectIntegrationTest, GradeCompassApplicationTests (neu: GradeIntegrationTest) | Integration Test | `@SpringBootTest` |

### Test Coverage

JaCoCo ist im `backend/pom.xml` eingetragen. Report: `backend/target/site/jacoco/index.html`.

**Line / Branch Coverage vorher (Originalprojekt, 44 Tests):**

| Package | Line Coverage | Branch Coverage |
|---|---|---|
| subject | 59.5 % (25 von 42 Zeilen) | 33.3 % (2 von 6) |
| grade | 89.5 % (34 von 38 Zeilen) | 83.3 % (5 von 6) |

**Nicht abgedeckte Stellen (vorher):**
1. `SubjectService.update(...)`: komplett rot (kein Test)
2. `SubjectService.delete(...)`: komplett rot
3. `SubjectController.update(...)` und `delete(...)`: rot
4. `GradeController.create(...)` und `list()`: rot, nur der Konstruktor lief beim Start des Spring-Kontexts (es gab keinen Controller- oder Integration-Test für Noten)
5. `GradeService.create`: der `catch`-Block wurde nie ausgeführt
6. `Grade.setValue(...)`: wird nirgends aufgerufen

### Unit Tests für SubjectService
→ `SubjectServiceTest`: `update_changesNameAndTrimsIt`, `update_unknownId_throwsNotFoundAndDoesNotSave`, `update_nameExistsOnOtherSubject_throwsConflictAndDoesNotSave`, `delete_existingId_deletesSubject`, `delete_unknownId_throwsNotFoundAndDoesNotDelete`

### Unit Tests für GradeService
→ `GradeServiceTest`:
- Grenzwerte mit `@ParameterizedTest`: 1.0 und 6.0 gültig, 0.99 und 6.01 abgelehnt
- Rundung: 4.456 → 4.46
- Exception im Repository: `create_repositoryThrows_exceptionIsPropagatedToCaller`

**Was stellst du fest?** Der Test schlug fehl: Die Exception kam **nicht** beim Aufrufer an.
**Ursache:** In `GradeService.create` war ein leerer `catch`-Block:
```java
try { grade = repository.save(grade); } catch (Exception e) { }
```
Der Fehler wurde verschluckt, und der Service gab eine Note zurück, die gar nicht gespeichert wurde (der Client erhält 201, obwohl nichts in der DB steht).
**Korrektur:** `try/catch` entfernt → `return GradeResponse.from(repository.save(grade));`

### Controller Tests
→ `GradeControllerTest` (neu): POST gültig → 201; POST ohne `subjectId` / ohne `value` → 400 und Service nicht aufgerufen; GET → alle Noten.
→ `SubjectControllerTest` ergänzt: PUT 200 / 404 / 400 (ungültiger Name), DELETE 204 / 404.

### Integration Test
→ `GradeIntegrationTest` (neu): erstellen + Liste, Wert 7 → 400 und nichts gespeichert, Rundung 4.456 → 4.46 in der DB.

**Note für nicht existierendes Fach?** Aktuell wird sie mit **201** gespeichert (Test `create_forUnknownSubject_isCurrentlyAccepted` dokumentiert das).
**Sinnvoll?** Nein. Es entstehen verwaiste Noten, die keinem Fach gehören. Besser: Der `GradeService` prüft mit `SubjectRepository.existsById(...)` und liefert 404 (oder 400), zusätzlich wäre ein Foreign Key in der Datenbank sinnvoll.

### Tests optimieren
- Im `SubjectControllerTest` wurden die drei Tests (leer, nur Leerzeichen, fehlend) zu `post_invalidName_returns400AndDoesNotCallService` (`@ParameterizedTest` mit `@ValueSource`) zusammengefasst.
- **Langsamste Testklasse:** die Integration Tests (`SubjectIntegrationTest`, `GradeIntegrationTest`, `GradeCompassApplicationTests`), weil `@SpringBootTest` die ganze Applikation inkl. Datenbank startet. Spring cached den Kontext, deshalb bezahlt meist die erste Klasse die Startzeit. Ändern: Logik wenn möglich mit schnellen Unit Tests prüfen, wenige Integration Tests behalten und keine unterschiedlichen Kontext-Konfigurationen verwenden (sonst wird der Kontext neu gestartet).
- **Coverage nachher** (Ziel: Line ≥ 90 %, Branch 100 %): **subject: Line 100 %, Branch 100 %**; **grade: Line 93.5 %, Branch 100 %** → Ziel erreicht. Nicht abgedeckt ist nur `Grade.setValue(...)` und der geschützte Konstruktor für JPA.

Anzahl Tests nachher: **73, alle erfolgreich** (`BUILD SUCCESS`, ca. 1 Minute).

---

## 3 Linting

### Code Analyse durchführen
1. `make sonar-start` → http://localhost:9000 (admin/admin, Passwort ändern)
2. Token erstellen: Administration → Security → Users → Update tokens
3. `make linting SONAR_TOKEN=dein_token`

`sonar-project.properties` liegt im Hauptverzeichnis. `.scannerwork/` und `.sonar/` stehen im `.gitignore`.
Der Token steht **nicht** im Makefile, er wird als Parameter übergeben.

**Ergebnis mit Standard-Profil (Sonar way core), Analyse vom 20.11.2026:**

| Kennzahl | Wert |
|---|---|
| Quality Gate | **Passed** |
| Lines of Code | 1.1k |
| Coverage (nur Backend) | **96.0 %** (84 Zeilen zu decken) |
| Duplications | 0.0 % |
| Security (Vulnerabilities) | 0 (Rating A) |
| Reliability (Bugs) | **2** (Rating C) |
| Maintainability (Code Smells) | 0 (Rating A) |
| Security Hotspots | 0 |

**Wo sind die Befunde?** Beide im **Frontend**, Schweregrad *Medium*:
- `frontend/src/app/grades/grade.service.ts`, Zeile 15
- `frontend/src/app/subjects/subject.service.ts`, Zeile 10

Befund: *Simplify this regular expression to reduce its runtime, as it has super-linear performance due to backtracking* (Regex mit Backtracking → kann bei langen Eingaben sehr langsam werden, ReDoS).

Hinweis: Das Backend hat 0 Befunde, weil die Backend-Befunde (siehe Tabelle unten) vor dieser Analyse bereits korrigiert wurden.
**Nach Profil `Sonar way comprehensive` für alle Sprachen:** **10 Befunde: 3 im Backend, 7 im Frontend**

Aktive Regeln: CSS 30 → 49, HTML 36 → 61, Java 263 → 608, TypeScript 199 → 440.

| Bereich | Datei | Regel | Befund |
|---|---|---|---|
| Backend | GradeServiceTest.java L97 | java:S5778 | Lambda in `assertThatThrownBy` enthält mehr als einen Aufruf, der eine Exception werfen kann |
| Backend | SubjectRepositoryTest.java L59 | java:S5778 | dito |
| Backend | SubjectRepositoryTest.java L77 | java:S5778 | dito |
| Frontend | dashboard.html L17 | Web:S6819 | `<output>` statt `role="status"` verwenden (Barrierefreiheit) |
| Frontend | dashboard.ts L5 | typescript:S1128 | ungenutzter Import `Observable` |
| Frontend | dashboard.ts L66 | typescript:S1854 | Wert von `startedAt` wird nie gelesen |
| Frontend | grade.service.ts L15 | typescript:S8786 | Regex mit Backtracking (Reliability) |
| Frontend | grades.html L18 | Web:S7927 | zugänglicher Name ist nicht Teil des sichtbaren Labels (High) |
| Frontend | grades.ts L92 | typescript:S1854 | Wert von `unusedCopy` wird nie gelesen |
| Frontend | subject.service.ts L10 | typescript:S8786 | Regex mit Backtracking (Reliability) |

**Korrektur der 3 Backend-Befunde (java:S5778):** Das Objekt wird jetzt vor dem Lambda erstellt, damit im Lambda nur noch der Aufruf steht, der die Exception werfen soll. Sonst ist unklar, ob die Exception vom Konstruktor oder von der getesteten Methode kommt, und der Test könnte aus dem falschen Grund grün sein:
```java
CreateGradeRequest request = new CreateGradeRequest(1L, 5.0);
assertThatThrownBy(() -> service.create(request))...
```

### Befunde im Backend korrigieren (bereits umgesetzt)

| Datei | Befund | Entscheid |
|---|---|---|
| GradeService | leerer `catch`-Block (java:S108) | korrigiert: entfernt, Fehler wird weitergegeben |
| GradeService | `System.out.println` | korrigiert: SLF4J-Logger |
| GradeService | ungenutzte Variable `unusedVariable`, ungenutztes Feld `unusedCounter` | korrigiert: entfernt |
| GradeService | `public static` nicht-finales Feld `DEFAULT_COMMENT` | korrigiert: entfernt |
| GradeService | Raw Types `List` / `ArrayList` | korrigiert: Stream mit `toList()` |
| GradeService | Wildcard-Import und doppelte Imports | korrigiert |
| GradeService | auskommentierter Code (`average`) | korrigiert: entfernt |
| GradeService | `if` ohne geschweifte Klammern, Magic Numbers | korrigiert: Klammern, Konstanten `MIN_GRADE` / `MAX_GRADE` |
| GradeService | unnötiges `Double.valueOf` | korrigiert |
| GradeService, GradeController | Feld `repository` / `service` nicht `final` | korrigiert |
| GradeController | ungenutzter Import `IOException`, Wildcard-Import | korrigiert |
| Grade | öffentliches Feld `Comment` (Namenskonvention + public field) | korrigiert: entfernt, wurde nie gelesen |
| Grade, Subject | Feld `Id` verletzt die Namenskonvention | korrigiert: `id` (Typ `Long`) |
| Grade | `TODO`-Kommentare | korrigiert: entfernt, als Backlog-Punkte notiert (Datum, Gewichtung) |
| Subject, SubjectController | Wildcard-Imports | korrigiert |
| GradeCompassApplicationTests | Test ohne Assertion | korrigiert: `assertThat(context).isNotNull()` |

Nach der Korrektur (inkl. der 3 S5778-Befunde): Analyse erneut ausgeführt → **Backend: 0 Befunde** ✔. Es bleiben 7 Befunde, alle im Frontend (2 Reliability, 5 Maintainability). Tests: weiterhin 73 erfolgreich.

**Befund aus Aufgabe 2:** der leere `catch`-Block in `GradeService` (java:S108). Es ist derselbe Fehler, den der Test `create_repositoryThrows_exceptionIsPropagatedToCaller` gefunden hat.

### Tests oder Code Analyse?
- **Nur ein Test findet:** falsche Logik, z. B. wenn die Rundung auf eine statt zwei Nachkommastellen geschieht oder der Grenzwert 6.0 abgelehnt wird. Der Code ist sauber, rechnet aber falsch.
- **Nur SonarQube findet:** ein hart codiertes Passwort, ungenutzte Variablen, Raw Types, Duplikate. Alle Tests laufen grün, trotzdem ist der Code unsicher oder schlecht wartbar.
- **Ergänzung:** Tests prüfen das **Verhalten** (macht der Code das Richtige?), die Code Analyse prüft die **Qualität und Sicherheit** (ist der Code sauber, sicher, wartbar?). Zudem liefert JaCoCo die Coverage, welche SonarQube anzeigt.

### Zugangsdaten im Code
Die Klasse mit `private static final String PASSWORD = "Sup3rS3cret!";` wurde (als `AdminConfigUnsafe`) ins Backend eingefügt und analysiert.

**Wie reagiert SonarQube?** Es meldet **2 Vulnerabilities** (Software Quality *Security*, Schweregrad *Medium*):
- Zeile 10: *'PASSWORD' detected in this expression, review this potentially hard-coded password.*
- Zeile 13: *'password' detected in this expression, review this potentially hard-coded password.*

**Welche Regel?** `java:S2068` – *Credentials should not be hard-coded*.
(In dieser SonarQube-Version sind Security Hotspots *deprecated*; der Befund erscheint deshalb nicht unter Security Hotspots, sondern direkt als Vulnerability im Tab *Issues*.)

**Quality Gate:** **Failed**. Die Bedingung des Quality Gates *Sonar way* verlangt, dass **neuer Code 0 Issues** hat; es gab 2 neue Issues (1 condition failed).

**Vorschlag von SonarQube:** Passwörter nicht im Code speichern, sondern aus einer Konfigurationsdatei, Umgebungsvariable oder einem Secret Store (Vault) laden. Ein Passwort, das schon im Code / Git war, gilt als kompromittiert und muss geändert werden.

**Korrektur umgesetzt:** `AdminConfig` liest das Passwort über `@Value("${app.admin.password:}")`; in `application.properties` steht `app.admin.password=${ADMIN_PASSWORD:}`. Ohne gesetztes Passwort ist niemand Admin. Tests: `AdminConfigTest` (4 Tests). Die unsichere Klasse wurde danach entfernt.

**HTML-Regeln:** Unter *Policies → Quality Profiles → HTML* sind die Regeln einsehbar (Sonar way core: 36 Regeln, Sonar way comprehensive: 61 Regeln).

**Gewählte Regel:** Bilder brauchen einen zugänglichen Namen (`alt`-Attribut) – Barrierefreiheit, Tags `accessibility` und `wcag2-a`.

**Überprüfung in einem neuen Projekt** (`html-test`, Datei `index.html` mit `<img src="logo.png">` ohne `alt`):
1. Erste Analyse mit dem Standard-Profil *Sonar way core* → **0 Befunde**. Die Regel ist in diesem Profil nicht aktiv. Ein neues Projekt bekommt automatisch das Default-Profil.
2. Profil für HTML auf *Sonar way comprehensive* geändert, Analyse wiederholt → **1 Befund** in `index.html`, Zeile 10: *This `<img>` lacks an accessible name; add an "alt" attribute (or "aria-label"/"aria-labelledby")…* (Software Quality *Reliability*, Schweregrad *Low*, 5 min Aufwand).

**Erkenntnis:** Ob eine Regel greift, hängt vom zugewiesenen Quality Profile ab. Mit `<img src="logo.png" alt="Logo">` verschwindet der Befund.

### Dokumentation prüfen (im Web-GUI)
1. Quality Profiles → Java → `Sonar way core` → **Extend** → neues Profil, z. B. `Sonar way core + Javadoc`
2. Regel *Public types, methods and fields (API) should be documented with Javadoc* (java:S1176) aktivieren
3. Projects → Notenkompass dem neuen Profil zuweisen, `make linting` ausführen

**Anzahl Befunde:** **0** Javadoc-Befunde (Regel `java:S1176`). Insgesamt bleiben 7 Befunde, alle im Frontend.
**Grund:** Die Regel hat den Parameter `forClasses = **.api.**` (und `exclusion = **.internal.**`). Geprüft werden also nur Klassen in einem Package namens `api`. Der Notenkompass hat die Packages `ch.bbzw.m324.grade_compass.subject` und `...grade`, kein `api`-Package → keine Klasse wird geprüft. Damit die Regel greift, muss `forClasses` z. B. auf `**` gesetzt werden.
**Analyse mit `forClasses = **` (alle Klassen):** **32 Javadoc-Befunde** im Backend, verteilt auf 14 Dateien (z. B. SubjectController 6, GradeController 4, GradeService 4, SubjectRepository 3; je 1–2 in AdminConfig, CorsConfig, GradeCompassApplication, Grade, Subject und den Records).

**SubjectService:** **0 Befunde**, weil die Klasse bereits vollständig mit Javadoc dokumentiert ist (Klasse, Konstruktor, `create`, `findAll`, `update`, `delete`). Getter und Setter (z. B. `getName()`) meldet die Regel nicht; sie sind standardmässig ausgenommen.

---

## Nicht umgesetzt (Zusatzaufgaben)
- `SubjectPostgresTest` mit Testcontainers (braucht Docker während `mvn test`)
