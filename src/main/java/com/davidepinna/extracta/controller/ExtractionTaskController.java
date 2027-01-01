package com.davidepinna.extracta.controller;

import jakarta.validation.Valid;
import com.davidepinna.extracta.dto.TaskRequestDTO;
import com.davidepinna.extracta.model.ExtractionTask;
import com.davidepinna.extracta.service.ExtractionTaskService;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class ExtractionTaskController {

    private final ExtractionTaskService service;

    public ExtractionTaskController(ExtractionTaskService service) {
        this.service = service;
    }

    // Endpoint para crear una tarea: POST http://localhost:8081/api/tasks
    @PostMapping
    public ResponseEntity<ExtractionTask> createTask(@jakarta.validation.Valid @RequestBody TaskRequestDTO dto) {
        ExtractionTask createdTask = service.createTask(dto);
        // Retornamos un 202 Accepted indicando que la tarea ha sido aceptada pero sigue procesándose
        return ResponseEntity.accepted().body(createdTask);
    }

    // Obtener una tarea por ID: GET http://localhost:8081/api/tasks/{id}
    @GetMapping("/{id}")
    public ResponseEntity<ExtractionTask> getTaskById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTaskById(id));
    }

    // Borrar una tarea por ID: DELETE http://localhost:8081/api/tasks/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteTask(@PathVariable Long id) {
        service.deleteTask(id);

        Map<String, String> response = new java.util.HashMap<>();
        response.put("message", "Tarea eliminada correctamente con id: " + id);
        return ResponseEntity.ok(response);
    }

    // Listar tareas paginadas: GET http://localhost:8081/api/tasks?page=0&size=10&sort=createdAt,desc
    @GetMapping
    public ResponseEntity<Page<ExtractionTask>> getAllTasks(
            @PageableDefault(size = 10, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {

        return ResponseEntity.ok(service.getAllTasks(pageable));
    }
}