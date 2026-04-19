# API specification — Document Processing System

Base URL: `http://localhost:8080` (default). All JSON bodies use UTF-8.

Interactive OpenAPI UI: `http://localhost:8080/swagger-ui.html`  
Raw OpenAPI JSON: `http://localhost:8080/v3/api-docs`

---

## Process control

### `POST /process/start`

Starts a new asynchronous analysis over all `*.txt` files in a directory (non-recursive).

**Request body (JSON)**

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `source_folder` | string | No | Path to an **existing folder** (not a `.docx`/`.pdf` file). Only non-recursive `*.txt` inside that folder are processed. Defaults to `./test-data` from configuration. |
| `batch_size` | integer | No | Files per batch (1–500). Default from `docproc.default-batch-size`. |

**Responses**

| Code | Meaning |
|------|---------|
| `201 Created` | Process created. Body describes initial state (`PENDING`). |
| `400 Bad Request` | `source_folder` does not exist, is not a directory, contains **no `.txt` files** (English error message), or JSON validation failed. |
| `503 Service Unavailable` | Executor queue rejected the task (very rare; process is marked `FAILED`). |

---

### `POST /process/stop/{process_id}`

Stops a running or paused process. Cooperative: in-flight batch may finish; no further batches run.

**Responses**

| Code | Meaning |
|------|---------|
| `200 OK` | Process is now `STOPPED`. |
| `404 Not Found` | Unknown `process_id`. |
| `409 Conflict` | Process is not in `RUNNING` or `PAUSED`. |

---

### `POST /process/pause/{process_id}`

Pauses a `RUNNING` process (`PAUSED`). The worker waits between batches until resumed.

**Responses:** `200 OK`, `404 Not Found`, `409 Conflict` if not `RUNNING`.

---

### `POST /process/resume/{process_id}`

Resumes a `PAUSED` process back to `RUNNING`.

**Responses:** `200 OK`, `404 Not Found`, `409 Conflict` if not `PAUSED`.

---

### `GET /process/status/{process_id}`

Returns the current snapshot for one process (same envelope as results).

**Responses:** `200 OK`, `404 Not Found`.

---

### `GET /process/list`

Returns an array of process snapshots, newest first.

**Response:** `200 OK` — JSON array of process objects.

---

### `GET /process/results/{process_id}`

Same payload as status (full progress and partial/complete results).

**Responses:** `200 OK`, `404 Not Found`.

---

### `GET /process/logs/{process_id}`

Returns persisted activity log lines for the process.

**Response:** `200 OK` — JSON array of `{ "created_at", "level", "message" }`.

**Responses:** `404 Not Found` if the process does not exist.

---

## Response envelope

Each process is represented as:

```json
{
  "process_id": "uuid",
  "status": "RUNNING",
  "progress": {
    "total_files": 10,
    "processed_files": 3,
    "percentage": 30.0
  },
  "started_at": "2024-01-15T10:30:00Z",
  "estimated_completion": "2024-01-15T10:32:00Z",
  "results": {
    "total_words": 1500,
    "total_lines": 75,
    "total_chars": 9200,
    "most_frequent_words": ["the", "of", "and", "to", "a"],
    "files_processed": ["doc1.txt", "doc2.txt"],
    "content_summary": "…"
  }
}
```

`started_at` and `estimated_completion` are omitted when null (e.g. not yet started). `percentage` is rounded to one decimal.

### Status values

`PENDING`, `RUNNING`, `PAUSED`, `COMPLETED`, `FAILED`, `STOPPED`.

---

## WebSocket (real-time hint)

- **URL:** `ws://localhost:8080/ws/process` (or `wss://` behind TLS).
- **Payload:** JSON messages such as `{ "type": "process_updated", "process_id": "<uuid>" }` after progress changes. Clients should call `GET /process/status/{id}` to refresh details.

---

## Error format (RFC 7807 Problem Details)

Errors use Spring’s **`ProblemDetail`**, produced by this app’s `@RestControllerAdvice` (typically **`Content-Type: application/problem+json`**). Boot’s global `spring.mvc.problemdetails.enabled` stays off so these handlers (including malformed JSON) are not overridden by the default servlet error mapping.

Common fields:

| Field | Meaning |
|-------|---------|
| `type` | URI identifying the problem type (often `about:blank` unless customized). |
| `title` | Short human-readable summary (e.g. `Bad Request`, `Not Found`). |
| `status` | HTTP status code (number). |
| `detail` | Specific explanation for this occurrence. |
| `instance` | Optional URI for this specific error (may be `null`). |
| `errorCode` | Extension property: stable machine-readable code (`validation-failed`, `malformed-json`, `application-error`, …). |

Example (`404 Not Found`):

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Unknown process_id: …",
  "instance": null,
  "errorCode": "application-error"
}
```

Validation failures return `400` with `title` **Validation failed** and `detail` listing field errors. Malformed JSON returns `400` with `title` **Invalid JSON** and a `detail` that hints at escaping rules.
