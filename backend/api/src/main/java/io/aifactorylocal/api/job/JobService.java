package io.aifactorylocal.api.job;

import io.aifactorylocal.api.project.ProjectRepository;
import io.aifactorylocal.api.project.ProjectNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class JobService {

    private final JobRepository jobRepository;
    private final ProjectRepository projectRepository;

    public JobService(JobRepository jobRepository, ProjectRepository projectRepository) {
        this.jobRepository = jobRepository;
        this.projectRepository = projectRepository;
    }

    public JobResponse create(CreateJobRequest request) {
        if (!projectRepository.existsById(request.projectId())) {
            throw new ProjectNotFoundException(request.projectId());
        }
        JobEntity job = new JobEntity(request.projectId(), request.type(), request.name().trim(),
                normalizeDescription(request.description()));
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public List<JobResponse> findAll(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
        return jobRepository.findAllByProjectId(projectId, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(JobResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse findById(UUID id) {
        return jobRepository.findById(id).map(JobResponse::from)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    public JobResponse cancel(UUID id) {
        JobEntity job = jobRepository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
        job.cancel();
        return JobResponse.from(jobRepository.save(job));
    }

    private String normalizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
