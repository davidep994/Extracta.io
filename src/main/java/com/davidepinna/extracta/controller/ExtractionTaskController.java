package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.dto.TaskRequestDTO;
import com.davidepinna.extracta.dto.TaskResponse;
import com.davidepinna.extracta.service.ExtractionTaskService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class ExtractionTaskController {

    private final ExtractionTaskService service;

    public ExtractionTaskController(ExtractionTaskService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody TaskRequestDTO dto) {
        return ResponseEntity.accepted().body(TaskResponse.from(service.createTask(dto)));
    }

    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable Long id) {
        return TaskResponse.from(service.getTaskById(id));
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteTask(@PathVariable Long id) {
        service.deleteTask(id);
        return Map.of("message", "Task deleted successfully with id: " + id);
    }

    @GetMapping
    public Page<TaskResponse> getAllTasks(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.getAllTasks(pageable).map(TaskResponse::from);
    }
}
