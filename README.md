# File Storage Service

An S3-style file storage backend built with **Spring Boot 3**, featuring **multipart uploads**, **streaming downloads**, **SHA-256 checksums**, and **time-limited presigned URLs** for secure file sharing.

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-brightgreen?style=flat-square&logo=spring)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square&logo=openjdk)](https://openjdk.org/projects/jdk/21/)
[![Storage](https://img.shields.io/badge/Storage-Local%20%7C%20S3-blue?style=flat-square)](https://aws.amazon.com/s3/)

---

## Features

| Feature | Description |
|---------|-------------|
| 📤 **Multipart Upload** | Upload files up to 100MB via HTTP multipart |
| 📥 **Streaming Download** | Files streamed directly from disk — no memory loading |
| 🔐 **Presigned URLs** | Generate time-limited, token-secured share links |
| ✅ **SHA-256 Checksum** | Integrity verification on every upload |
| 🗂️ **File Metadata** | Store description, content type, size, expiry |
| 🌍 **Public/Private** | Toggle public access per file |
| 🐳 **Docker Ready** | Multi-stage Dockerfile with volume mount |

---

## Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+

### Run

```bash
git clone https://github.com/yourusername/file-storage-service.git
cd file-storage-service
mvn spring-boot:run
```

### Upload a File

```bash
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@document.pdf" \
  -F "description=My important document" \
  -F "publicAccess=false"
```

### Download a File

```bash
curl -O -J http://localhost:8080/api/files/{storageKey}/download
```

### Generate a Presigned URL

```bash
curl -X POST http://localhost:8080/api/files/{storageKey}/presigned
```

Returns a time-limited URL like:
```
http://localhost:8080/api/files/abc123/presigned?token=sha256hash...
```

Anyone with this link can download the file without authentication.

---

## API Reference

### Upload
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/files/upload` | Upload a file (multipart) |

**Parameters:**
- `file` (required) — the file to upload
- `description` (optional) — file description
- `publicAccess` (optional, default false) — allow unauthenticated access
- `expiresAt` (optional) — file expiry timestamp

### Download
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/files/{storageKey}/download` | Download file directly |
| GET | `/api/files/{storageKey}/presigned?token=...` | Download via presigned URL |

### Management
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/files` | List all uploaded files |
| GET | `/api/files/{id}` | Get file metadata |
| POST | `/api/files/{storageKey}/presigned` | Generate presigned URL |
| DELETE | `/api/files/{id}` | Delete file (storage + metadata) |

---

## Swap to Real S3

The project uses local filesystem storage by default. To use AWS S3 or MinIO:

1. Add the AWS SDK dependency to `pom.xml`:
```xml
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
    <version>2.25.0</version>
</dependency>
```

2. Replace `StorageService.java` methods with S3 `PutObject`, `GetObject`, and `DeleteObject` calls.

3. Presigned URL generation becomes a single SDK call:
```java
PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(r -> r
    .signatureDuration(Duration.ofHours(1))
    .getObjectRequest(req -> req.bucket("my-bucket").key(storageKey))
);
```

The `FileService` layer requires **zero changes**.

---

## Project Structure

```
file-storage-service/
├── controller/       # REST endpoints
├── dto/              # Request/Response objects
├── exception/        # Global error handling
├── model/            # StoredFile entity
├── repository/       # Spring Data JPA
├── service/          # Storage engine + business logic
└── resources/
    └── application.yml
```

---

## Docker

```bash
docker build -t file-storage .
docker run -p 8080:8080 -v $(pwd)/uploads:/app/uploads file-storage
```

---

## Tech Stack

- **Spring Boot 3.3** — Web, Data JPA, Validation
- **H2 Database** — File metadata storage
- **SHA-256** — Checksum verification
- **Lombok** — Boilerplate reduction

---

## License

MIT

---

<p align="center">Built with Spring Boot & Streaming I/O</p>
