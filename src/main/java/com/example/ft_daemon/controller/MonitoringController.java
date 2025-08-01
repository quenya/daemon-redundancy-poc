package com.example.ft_daemon.controller;

import com.example.ft_daemon.model.DaemonStatus;
import com.example.ft_daemon.model.ProcessedMessage;
import com.example.ft_daemon.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/monitoring")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MonitoringController {

    private final MonitoringService monitoringService;

    @GetMapping("/status")
    public ResponseEntity<DaemonStatus> getStatus() {
        return ResponseEntity.ok(monitoringService.getCurrentStatus());
    }

    @GetMapping("/messages/recent")
    public ResponseEntity<List<ProcessedMessage>> getRecentMessages(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(monitoringService.getRecentMessages(limit));
    }

    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        Map<String, Object> stats = Map.of(
            "lastHour", monitoringService.getMessageStats("hour"),
            "lastDay", monitoringService.getMessageStats("day"),
            "lastWeek", monitoringService.getMessageStats("week")
        );
        return ResponseEntity.ok(stats);
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<Void> heartbeat() {
        monitoringService.updateHeartbeat();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/switch-role")
    public ResponseEntity<Map<String, String>> switchRole() {
        monitoringService.switchRole();
        Map<String, String> response = Map.of("message", "Role switched successfully");
        return ResponseEntity.ok(response);
    }
}
