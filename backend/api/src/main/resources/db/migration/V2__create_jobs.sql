CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(2000),
    error_message VARCHAR(4000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    finished_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_jobs_type CHECK (type IN ('DATA_PREPARATION', 'RAG_INGESTION', 'TRAINING', 'EVALUATION')),
    CONSTRAINT chk_jobs_status CHECK (status IN ('QUEUED', 'RUNNING', 'SUCCEEDED', 'FAILED', 'CANCELLED'))
);

CREATE INDEX idx_jobs_project_created_at ON jobs (project_id, created_at DESC);
CREATE INDEX idx_jobs_status_created_at ON jobs (status, created_at DESC);
