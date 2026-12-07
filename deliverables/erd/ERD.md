# Campus Print Centre — Entity Relationship Diagram (ERD)

## Visual Diagram
- Vector ERD: [erd.svg](erd.svg)

```mermaid
erDiagram
    USERS ||--o{ PRINT_REQUESTS : submits
    USERS {
        int user_id PK "AUTO_INCREMENT"
        varchar_100 full_name "NOT NULL"
        varchar_50 username UK "UNIQUE, NOT NULL"
        varchar_255 password_hash "NOT NULL (bcrypt)"
        enum role "staff_requester | print_operator"
    }
    PRINT_REQUESTS {
        int request_id PK "AUTO_INCREMENT"
        int requester_id FK "NOT NULL -> Users(user_id)"
        varchar_255 document_title "NOT NULL"
        int page_count "NOT NULL"
        int copies "NOT NULL"
        enum print_mode "black_and_white | colour"
        varchar_255 file_path "NOT NULL (uploaded PDF path)"
        enum status "pending | in_progress | ready"
        datetime created_at "NOT NULL, DEFAULT CURRENT_TIMESTAMP"
        datetime deleted_at "NULL until cancelled"
    }
```

## Relationships & Referential Integrity
- **Cardinality (`1 : N`)**: One `Users` record (with role `staff_requester`) can submit zero or many `PrintRequests` records; each `PrintRequests` record belongs to exactly one `Users` record via `requester_id`.
- **Foreign Key Rule**: `CONSTRAINT fk_print_requests_requester FOREIGN KEY (requester_id) REFERENCES Users(user_id) ON DELETE RESTRICT ON UPDATE CASCADE`.
- **Soft-Delete Integrity**: Cancelling a job sets `deleted_at = NOW()` while retaining the database row, the uploaded PDF on disk (`file_path`), and the `requester_id` relationship. Active queries filter `WHERE deleted_at IS NULL`; operator cancelled history queries filter `WHERE deleted_at IS NOT NULL`.
