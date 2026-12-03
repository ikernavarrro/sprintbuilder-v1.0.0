package com.sprintbuilder.controller.api;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthRestController {

    private final Environment environment;

    public HealthRestController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> checkHealth() {
        String[] perfiles = environment.getActiveProfiles();
        String perfilActivo = (perfiles.length > 0) ? String.join(",", perfiles) : "default";

        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "application", "SprintBuilder",
            "profile", perfilActivo,
            "timestamp", LocalDateTime.now().toString()
        ));
    }
}