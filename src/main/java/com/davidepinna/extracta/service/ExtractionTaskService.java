package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.TaskRequestDTO;
import com.davidepinna.extracta.exception.ResourceNotFoundException;
import com.davidepinna.extracta.model.ExtractionTask;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.ExtractionTaskRepository;
import com.davidepinna.extracta.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ExtractionTaskService {

    private final ExtractionTaskRepository repository;
    private final CompanyRepository companyRepository;
    private final CurrentUser currentUser;

    public ExtractionTaskService(ExtractionTaskRepository repository,
                                 CompanyRepository companyRepository,
                                 CurrentUser currentUser) {
        this.repository = repository;
        this.companyRepository = companyRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public ExtractionTask createTask(TaskRequestDTO dto) {
        ExtractionTask task = new ExtractionTask();
        task.setCompany(companyRepository.getReferenceById(currentUser.companyId()));
        task.setName(dto.getName());
        task.setDescription(dto.getDescription());
        task.setRawContent(dto.getRawContent());
        task.setType(dto.getType());
        task.setStatus("PROCESSING");
        ExtractionTask savedTask = repository.save(task);
        executeRegexAnalysis(savedTask.getId(), dto.getRawContent(), dto.getType().getRegex());
        return savedTask;
    }

    @Async
    @Transactional
    public void executeRegexAnalysis(Long taskId, String rawContent, String regex) {
        repository.findById(taskId).ifPresent(task -> {
            try {
                List<String> matches = new ArrayList<>();
                Matcher matcher = Pattern.compile(regex).matcher(rawContent);
                while (matcher.find()) {
                    matches.add(matcher.group());
                }
                task.setExtractedData(matches.isEmpty()
                        ? "No matches found for extraction type: " + task.getType()
                        : String.join(", ", matches));
                task.setStatus("COMPLETED");
            } catch (Exception e) {
                task.setStatus("FAILED");
                task.setExtractedData("Internal processing error: " + e.getMessage());
            }
            repository.save(task);
        });
    }

    @Transactional(readOnly = true)
    public Page<ExtractionTask> getAllTasks(Pageable pageable) {
        return repository.findAllByCompanyId(currentUser.companyId(), pageable);
    }

    @Transactional(readOnly = true)
    public ExtractionTask getTaskById(Long id) {
        return repository.findByIdAndCompanyId(id, currentUser.companyId())
                .orElseThrow(() -> new ResourceNotFoundException(id));
    }

    @Transactional
    public void deleteTask(Long id) {
        ExtractionTask task = getTaskById(id);
        repository.delete(task);
    }
}
