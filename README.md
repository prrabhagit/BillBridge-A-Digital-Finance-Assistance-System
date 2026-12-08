ARCHITECTURE

flowchart LR
  SPA[React + TypeScript SPA] -->|REST /api/v1, JWT| API
  subgraph Backend[Spring Boot modular monolith]
    API[Controllers] --> SVC[Services]
    SVC --> FRAUD[fraud: dup hashing, OCR, flags]
    SVC --> STORE[storage: local / S3 signed URLs]
    SVC --> AUDIT[audit log]
  end
  SVC --> PG[(PostgreSQL)]
  STORE --> OBJ[(MinIO / S3, private)]


  
