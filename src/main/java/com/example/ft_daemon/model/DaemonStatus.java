package com.example.ft_daemon.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DaemonStatus {
    private String instanceId;
    private String instanceName;
    private String role; // ACTIVE, STANDBY, UNKNOWN
    private boolean healthy;
    private String lastHeartbeat;
    private int processedMessages;
    private String consulStatus;
    private String rabbitMqStatus;
    private String databaseStatus;
    private String startTime;
    private long uptime; // seconds
    
    // LocalDateTime을 String으로 변환하는 헬퍼 메서드
    public void setLastHeartbeat(LocalDateTime lastHeartbeat) {
        this.lastHeartbeat = lastHeartbeat != null ? 
            lastHeartbeat.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null;
    }
    
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime != null ? 
            startTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null;
    }
}
