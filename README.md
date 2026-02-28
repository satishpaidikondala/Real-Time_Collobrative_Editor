# Real-Time Collaborative Editor

A real-time collaborative text editor service built with Java 21, Spring Boot, WebSockets, and PostgreSQL. It implements the Operational Transformation (OT) algorithm to handle concurrent insert and delete edit operations seamlessly across multiple users.

## Prerequisites
- Docker and Docker Compose

## Setup and Run Instructions

1. **Clone the repository**: (If not already cloned)
   ```bash
   git clone <repository_url>
   cd Real-Time_Collobrative_Editor
   ```

2. **Environment Configuration**:
   The `.env.example` file is provided in the repository root. Ensure you have the necessary environment variables set (or Docker Compose will pick up defaults).

3. **Run via Docker Compose**:
   The entire application stack (Java backend and PostgreSQL) can be spun up with a single command:
   ```bash
   docker-compose up --build
   ```
   This will start:
   - **PostgreSQL Database** on port `5432`.
   - **Spring Boot Application** on port `8080` (accessible once the database is healthy).

## API Documentation

### REST API Endpoints

- **Create a Document**
  - **URL**: `POST /api/documents`
  - **Body**: `{"title": "My Doc", "content": "Initial text..."}`
  - **Response**: `201 Created` with document details.

- **List Documents**
  - **URL**: `GET /api/documents`
  - **Response**: `200 OK` array of basic document details `[{"id":"...", "title":"..."}]`.

- **Get Document Details**
  - **URL**: `GET /api/documents/{documentId}`
  - **Response**: `200 OK` with full document details (`id`, `title`, `content`, `version`).

- **List Active Users for Document**
  - **URL**: `GET /api/documents/{documentId}/users`
  - **Response**: `200 OK` array containing the currently connected users (`[{"userId": "...", "username": "..."}]`).

- **Delete Document**
  - **URL**: `DELETE /api/documents/{documentId}`
  - **Response**: `204 No Content` on success.

### WebSocket Endpoint

- **URL**: `ws://localhost:8080/ws`
- **Supported Messages**:
  - `{"type": "JOIN", "documentId": "...", "userId": "...", "username": "..."}`
  - `{"type": "LEAVE", "documentId": "...", "userId": "..."}`
  - `{"type": "CURSOR", "documentId": "...", "userId": "...", "position": <int>}`
  - `{"type": "OPERATION", "documentId": "...", "userId": "...", "operation": {"type": "insert", "position": <int>, "text": "..." }, "clientVersion": <int>}`

## Testing the WebSocket functionality (wscat)

A bash script `test-websocket.sh` is provided in the root directory to automatically test the WebSocket implementation and Operational Transformation conflict resolution:

1. Ensure `wscat` is installed globally (`npm install -g wscat`).
2. Run the platform via `docker-compose up -d`.
3. In a separate terminal run the script:
   ```bash
   chmod +x test-websocket.sh
   ./test-websocket.sh
   ```
   *The script will create a document, launch two background websocket client sessions performing simultaneous insertions causing an OT conflict, process the result, and display the transformed document state.*