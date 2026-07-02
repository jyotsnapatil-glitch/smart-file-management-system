# Smart File Management System

A simplified, self-hosted alternative to Google Drive. Users can register, log in, and securely **upload, organize, tag, search, and manage files** through a REST API. Built with **Java, Spring Boot, Spring Security (JWT), Spring Data JPA, and MySQL**.

## ✨ Key Features

- **User authentication & authorization** — JWT-based auth with Spring Security; role-based access control (`ROLE_USER`, `ROLE_ADMIN`) ensures users can only access and manage their own files.
- **File upload & metadata management** — stores file name, size, type, upload date, folder hierarchy, and user-defined tags in MySQL via Spring Data JPA.
- **Duplicate file detection** — every upload is hashed with **SHA-256**; if a file with an identical hash already exists for that user, the system flags it as a duplicate and **avoids storing a second physical copy**, improving storage efficiency.
- **Folder hierarchy** — nested folders (parent/child) for organizing files, similar to a real file system.
- **Tagging** — attach custom tags to files for flexible organization.
- **Search** — search files by name, type, or tag.
- **Secure download** — download original file content, protected by ownership checks.
- **Content-addressable storage** — physical files on disk are named by their content hash, so identical content is only ever stored once regardless of how many metadata records point to it.

## 🏗️ Tech Stack

| Layer          | Technology                              |
|----------------|------------------------------------------|
| Language       | Java 17                                   |
| Framework      | Spring Boot 3.3                           |
| Security       | Spring Security + JJWT (JWT)              |
| Persistence    | Spring Data JPA (Hibernate)               |
| Database       | MySQL 8                                   |
| Build Tool     | Maven                                     |
| Testing        | JUnit 5, H2 (in-memory)                   |
| Containerization | Docker / Docker Compose                 |

## 📁 Project Structure

```
smart-file-management-system/
├── src/main/java/com/sfms/
│   ├── config/          # Security config, CORS, storage properties
│   ├── controller/       # REST controllers (Auth, File, Folder)
│   ├── dto/              # Request/response DTOs
│   ├── entity/           # JPA entities (User, FileMetadata, Folder, Role)
│   ├── exception/        # Custom exceptions + global exception handler
│   ├── repository/       # Spring Data JPA repositories
│   ├── security/         # JWT provider, filter, UserDetails implementation
│   └── service/          # Business logic (duplicate detection lives here)
├── src/main/resources/
│   └── application.properties
├── src/test/              # Unit & context tests
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

## 🔍 How Duplicate Detection Works

1. When a file is uploaded, `FileStorageService` streams the content through a **SHA-256** digest to compute its hash — the file is never fully loaded into memory just for hashing.
2. `FileService` checks whether the current user already owns a non-duplicate file with that same hash (`FileMetadataRepository.findFirstByFileHashAndOwnerAndDuplicateFalse`).
3. **If a match is found:** a new metadata row is still created (so the user sees the upload in their file list, e.g. re-uploaded into a different folder with different tags), but it is flagged `duplicate = true` and no new bytes are written to disk.
4. **If no match is found:** the content is stored on disk under a name derived from its hash (`<hash>.<ext>`), which means storage is naturally deduplicated at the byte level too — even across different users.
5. On delete, the physical file is only removed from disk if no other metadata record still references that hash.

This mirrors real-world deduplication strategies used by production storage systems.

## 🚀 Getting Started

### Prerequisites
- JDK 17+
- Maven 3.8+
- MySQL 8 (or use Docker Compose, see below)

### 1. Clone & configure
```bash
git clone https://github.com/<your-username>/smart-file-management-system.git
cd smart-file-management-system
```

Set environment variables (or edit `src/main/resources/application.properties` directly):

```bash
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
export JWT_SECRET=some-long-random-secret-at-least-256-bits
```

### 2. Run with Maven
```bash
mvn spring-boot:run
```
The API will be available at `http://localhost:8080`.

### 3. Or run everything with Docker Compose
```bash
docker compose up --build
```
This spins up MySQL and the app together — no local MySQL install needed.

### 4. Run tests
```bash
mvn test
```

## 📡 API Reference

All endpoints are prefixed with `/api`. Endpoints other than `/api/auth/**` require a `Authorization: Bearer <token>` header.

### Auth
| Method | Endpoint             | Description         |
|--------|-----------------------|---------------------|
| POST   | `/api/auth/register`  | Register a new user |
| POST   | `/api/auth/login`     | Log in, returns JWT |

**Register**
```json
POST /api/auth/register
{
  "username": "aditi",
  "email": "aditi@example.com",
  "password": "SecurePass123"
}
```

**Login**
```json
POST /api/auth/login
{
  "username": "aditi",
  "password": "SecurePass123"
}
```
Response:
```json
{
  "token": "eyJhbGciOi...",
  "username": "aditi",
  "tokenType": "Bearer"
}
```

### Folders
| Method | Endpoint                        | Description                    |
|--------|----------------------------------|---------------------------------|
| POST   | `/api/folders`                   | Create a folder (optional `parentId`) |
| GET    | `/api/folders/root`              | List top-level folders          |
| GET    | `/api/folders/{id}/subfolders`   | List subfolders of a folder     |
| DELETE | `/api/folders/{id}`              | Delete a folder                 |

### Files
| Method | Endpoint                        | Description                              |
|--------|----------------------------------|-------------------------------------------|
| POST   | `/api/files`                     | Upload a file (`multipart/form-data`: `file`, optional `folderId`, `tags`) |
| GET    | `/api/files`                     | List all files owned by the user           |
| GET    | `/api/files/folder/{folderId}`   | List files in a specific folder             |
| GET    | `/api/files/{id}`                | Get metadata for a single file              |
| GET    | `/api/files/{id}/download`       | Download the file content                    |
| GET    | `/api/files/search?query=`       | Search files by name or type                  |
| GET    | `/api/files/search/tag?tag=`     | Search files by tag                            |
| GET    | `/api/files/duplicates`          | List files flagged as duplicates                |
| PATCH  | `/api/files/{id}/tags`           | Add tags to a file (body: `{"tags": ["a","b"]}`) |
| PATCH  | `/api/files/{id}/rename?newName=`| Rename a file                                     |
| PATCH  | `/api/files/{id}/move?folderId=` | Move a file to another folder                       |
| DELETE | `/api/files/{id}`                | Delete a file                                        |

**Example upload with curl**
```bash
curl -X POST http://localhost:8080/api/files \
  -H "Authorization: Bearer <token>" \
  -F "file=@/path/to/document.pdf" \
  -F "folderId=1" \
  -F "tags=work,important"
```

## 🔒 Security Notes

- Passwords are hashed with **BCrypt**.
- All file/folder endpoints verify the requesting user is the resource **owner** before returning or mutating data (`AccessDeniedCustomException` otherwise).
- JWT is stateless — no server-side session is kept; the token's signature and expiry are validated on every request via `JwtAuthenticationFilter`.
- Admin-only routes are gated with `hasRole("ADMIN")` and method-level security is enabled (`@EnableMethodSecurity`) for finer-grained control if extended.

## 🗺️ Possible Extensions

- File versioning (store multiple versions of the same logical file)
- Sharing files/folders between users with granular permissions
- Trash / soft-delete with restore
- Async virus scanning on upload
- Object storage backend (S3-compatible) instead of local disk

## 📄 License

MIT — see [LICENSE](LICENSE).
