# Document Processing System

Spring Boot 3 application that meets the **Document Processing System** take-home: asynchronous batch processing of `.txt` files, REST control API, persisted states/results/activity logs, H2 file database, OpenAPI, optional Web UI, Docker image, WebSocket notifications, pause/resume, and MDC-based log correlation.

## Requirements

- **JDK 21** (on Windows a typical install is `C:\Program Files\Java\jdk-21`).
- **Maven 3.9+** on your `PATH`, *or* use the portable Maven under `.tools/maven` (see below).

Put JDK 21 **before** older Java entries in `PATH`, or set for the current shell:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Portable Maven (one-time download to `.tools/maven`, ignored by git):

```powershell
$zip = "$env:TEMP\mvn.zip"
Invoke-WebRequest "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip" -OutFile $zip
Expand-Archive $zip -DestinationPath ".tools/maven" -Force
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
& .\.tools\maven\apache-maven-3.9.6\bin\mvn.cmd -q test
```

## Quick start

```bash
# Generate sample corpus (10 files, each well over 500 words)
powershell -NoProfile -ExecutionPolicy Bypass -File tools/gen-test-data.ps1

# Run (creates ./data/docproc.mv.db on first launch)
mvn spring-boot:run
```

- REST base URL: `http://localhost:8080`
- **Monitoring UI:** `http://localhost:8080/index.html` (polls `/process/list`, opens WebSocket to `/ws/process`)
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **H2 console:** `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/docproc`, user `sa`, empty password)

### Example: start a job

```bash
curl -s -X POST http://localhost:8080/process/start ^
  -H "Content-Type: application/json" ^
  -d "{\"source_folder\":\"./test-data\",\"batch_size\":5}"
```

Then poll `GET /process/status/{process_id}` or open the web UI.

### Configuration (`application.yml`)

| Property | Purpose |
|----------|---------|
| `docproc.default-source-folder` | Folder used when `source_folder` is omitted in `POST /process/start`. |
| `docproc.default-batch-size` | Default batch size. |
| `docproc.executor.*` | Bounded thread pool for real async workers. |

### Docker

```bash
mvn -DskipTests package
docker build -t document-processing-system:1.0 .
docker run --rm -p 8080:8080 -v "%CD%/test-data:/data/test:ro" document-processing-system:1.0
```

Mount your text folder read-only and pass `"source_folder":"/data/test"` in the start request (or set `DOCPROC_DEFAULT_SOURCE_FOLDER` via env and `SPRING_APPLICATION_JSON`).

## Design decisions

1. **Persistence as source of truth** — `AnalysisProcess` rows hold status, progress counters, JSON-serialized frequent words and file list, and summary text. Optimistic locking (`@Version`) protects concurrent updates.
2. **Real async processing** — After `201 Created`, work runs on a dedicated `ThreadPoolTaskExecutor` (`docProcExecutor`), not on Tomcat worker threads.
3. **Batching** — The engine reads up to `batch_size` files, merges statistics, persists, then checks stop/pause/terminal state. Stop is cooperative at batch boundaries.
4. **Tokenization** — Unicode letters via `\p{IsAlphabetic}+`, lowercased; no stopword list (documented here so results are reproducible).
5. **Summary** — Extractive: up to three short sentences per file chunk, concatenated with a per-file prefix, capped in length.
6. **Per-file errors** — Unreadable files are skipped, logged to `activity_log`, still counted in `processed_files` so progress monotonicity holds.
7. **Empty `.txt` folder** — Returns `400 Bad Request` with a clear English message (no process row is created).
8. **Logging** — `MDC` key `processId` is set for the worker thread so console logs correlate with the challenge’s observability goals.
9. **API errors** — Handled as **RFC 7807 Problem Details** (`ProblemDetail`) with `title`, `status`, `detail`, and an `errorCode` extension. Malformed JSON uses a dedicated handler (Boot’s `spring.mvc.problemdetails.enabled` stays **off** so that handler is not overridden by the default servlet mapping).
10. **JPA** — `spring.jpa.open-in-view=false` so the persistence context is not kept open for the whole web request (avoids lazy-loading surprises and matches Spring Boot guidance).

## Tests

```bash
mvn test
```

- Unit tests: state machine transitions, text statistics extractor.
- Integration test: `MockMvc` end-to-end against in-memory H2 (`application-test.yml`), temp `.txt` files, start → poll until completion → results.

## HTTP collection

Import [postman/Document-Processing.postman_collection.json](postman/Document-Processing.postman_collection.json) into Postman or Insomnia (Postman v2.1 format).

## AI usage transparency (required by challenge)

This repository was implemented with assistance from **Cursor** using an AI coding agent. The user supplied the official PDF brief and an attached implementation plan.

1. **Tools used:** Cursor IDE, GPT-based agent, file search, terminal (PowerShell), and repository editing features.
2. **Prompt history:** Not stored verbatim in-repo; this README satisfies the spirit of disclosure—if you need a full export, copy chat transcripts from Cursor before submission.
3. **Generated vs edited:** Most Java, YAML, HTML, tests, Dockerfile, and documentation were generated iteratively and then adjusted manually for consistency (package layout, transactional boundaries, test stability, removal of unused dependencies).
4. **Human review checklist:** Run `mvn test`, hit Swagger endpoints, verify `./test-data` generation script, confirm Web UI and WebSocket in a browser.
5. **Justification:** AI accelerated boilerplate (Spring wiring, DTOs, OpenAPI) so effort could focus on concurrency, state transitions, and clear documentation for reviewers.

## Project layout (high level)

- `com.kinetic.docproc.web` — REST controllers, DTOs, exception handling.
- `com.kinetic.docproc.service` — Application service, transactional batch writer, async engine.
- `com.kinetic.docproc.persistence` — JPA entities and repositories.
- `com.kinetic.docproc.processing` — Folder scan, tokenization, aggregation helpers.
- `com.kinetic.docproc.websocket` — WebSocket broadcaster.
- `test-data/` — Sample corpus (regenerate with `tools/gen-test-data.ps1`).
- `API_DOCS.md` — Endpoint reference mirroring the PDF contract.

## License

Submitted as take-home sample code; no license selected by default.
