package io.aifactorylocal.api.job;

import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        UUID projectId,
        JobType type,
        JobStatus status,
        String name,
        String description,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt,
        Instant startedAt,
        Instant finishedAt
) {
    public static JobResponse from(JobEntity job) {
        return new JobResponse(
                job.getId(), job.getProjectId(), job.getType(), job.getStatus(),
                job.getName(), job.getDescription(), job.getErrorMessage(),
                job.getCreatedAt(), job.getUpdatedAt(), job.getStartedAt(), job.getFinishedAt()
        );
    }
}
