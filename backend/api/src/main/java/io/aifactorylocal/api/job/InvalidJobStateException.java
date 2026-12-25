package io.aifactorylocal.api.job;

import java.util.UUID;

public class InvalidJobStateException extends RuntimeException {

    public InvalidJobStateException(UUID jobId, JobStatus current, JobStatus requested) {
        super("Job " + jobId + " cannot transition from " + current + " to " + requested);
    }
}
