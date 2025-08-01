package com.example.ft_daemon.service;

import com.example.ft_daemon.model.DaemonStatus;
import com.example.ft_daemon.model.ProcessedMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class MonitoringService {
    
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    
    @Autowired
    private ServletWebServerApplicationContext serverContext;

    @Value("${daemon.instance.name:daemon-${random.uuid}}")
    private String instanceName;

    private final String instanceId = UUID.randomUUID().toString();
    private final LocalDateTime startTime = LocalDateTime.now();
    private volatile String currentRole = "UNKNOWN";
    private volatile LocalDateTime lastHeartbeat = LocalDateTime.now();
    private volatile boolean roleInitialized = false;
    
    @Autowired
    private RestTemplate restTemplate;
    private static final String[] PEER_PORTS = {"8080", "8081"};

    public DaemonStatus getCurrentStatus() {
        // 역할이 초기화되지 않았다면 초기화
        if (!roleInitialized) {
            initializeRole();
        }
        
        DaemonStatus status = new DaemonStatus();
        status.setInstanceId(instanceId);
        status.setInstanceName(instanceName);
        status.setRole(currentRole);
        status.setHealthy(isHealthy());
        status.setLastHeartbeat(lastHeartbeat);
        status.setProcessedMessages(0); // Mock data for demo
        status.setConsulStatus(checkConsulStatus());
        status.setRabbitMqStatus(checkRabbitMqStatus());
        status.setDatabaseStatus(checkDatabaseStatus());
        status.setStartTime(startTime);
        status.setUptime(Duration.between(startTime, LocalDateTime.now()).getSeconds());

        return status;
    }

    public List<ProcessedMessage> getRecentMessages(int limit) {
        // Mock data for demo
        return List.of();
    }

    public long getMessageStats(String period) {
        // Mock data for demo
        return switch (period) {
            case "hour" -> 15;
            case "day" -> 350;
            case "week" -> 2400;
            default -> 15;
        };
    }

    public void updateRole(String role) {
        this.currentRole = role;
        this.lastHeartbeat = LocalDateTime.now();
    }

    public void updateHeartbeat() {
        this.lastHeartbeat = LocalDateTime.now();
    }

    private boolean isHealthy() {
        // 최근 30초 이내에 heartbeat이 있으면 healthy
        return Duration.between(lastHeartbeat, LocalDateTime.now()).getSeconds() < 30;
    }

    private String checkConsulStatus() {
        // TODO: Consul 연결 상태 확인 로직
        return "CONNECTED";
    }

    private String checkRabbitMqStatus() {
        // TODO: RabbitMQ 연결 상태 확인 로직
        return "CONNECTED";
    }

    private String checkDatabaseStatus() {
        // Mock data for demo
        return "CONNECTED";
    }

    @Scheduled(fixedRate = 5000) // 5초마다 실행
    public void broadcastStatus() {
        // 하트비트 업데이트
        updateHeartbeat();
        
        // 장애 감지 및 역할 전환 확인
        checkForFailoverIfNeeded();
        
        eventPublisher.publishEvent(new StatusUpdateEvent(getCurrentStatus()));
    }

    public void notifyStatusChange() {
        eventPublisher.publishEvent(new StatusUpdateEvent(getCurrentStatus()));
    }

    private void initializeRole() {
        try {
            int actualPort = getActualServerPort();
            
            // 초기에는 모든 인스턴스가 STANDBY로 시작
            currentRole = "STANDBY";
            log.info("Instance {} initialized as STANDBY (port: {})", instanceId, actualPort);
            
            // 리더 선출 프로세스 시작
            electLeader();
            roleInitialized = true;
        } catch (Exception e) {
            log.error("Failed to initialize role", e);
            currentRole = "UNKNOWN";
        }
    }

    private void electLeader() {
        try {
            // 짧은 대기 후 리더 선출 (다른 인스턴스들이 시작될 시간을 줌)
            Thread.sleep(2000);
            
            int myPort = getActualServerPort();
            boolean shouldBeLeader = true;
            
            // 다른 피어들의 상태 확인
            for (String port : PEER_PORTS) {
                int peerPort = Integer.parseInt(port);
                if (peerPort == myPort) {
                    continue; // 자기 자신은 제외
                }
                
                try {
                    String healthUrl = "http://localhost:" + port + "/api/monitoring/status";
                    DaemonStatus peerStatus = restTemplate.getForObject(healthUrl, DaemonStatus.class);
                    
                    if (peerStatus != null && peerStatus.isHealthy()) {
                        // 더 낮은 포트 번호를 가진 피어가 있으면 리더가 되지 않음
                        if (peerPort < myPort) {
                            shouldBeLeader = false;
                            log.info("Found active peer with lower port {}, staying as STANDBY", peerPort);
                            break;
                        }
                        // 같은 포트이거나 더 높은 포트의 피어가 ACTIVE라면 대기
                        else if ("ACTIVE".equals(peerStatus.getRole())) {
                            shouldBeLeader = false;
                            log.info("Found ACTIVE peer on port {}, staying as STANDBY", peerPort);
                            break;
                        }
                    }
                } catch (Exception e) {
                    log.debug("Cannot connect to peer on port {}: {}", port, e.getMessage());
                }
            }
            
            if (shouldBeLeader) {
                currentRole = "ACTIVE";
                log.info("Instance {} elected as ACTIVE (port: {})", instanceId, myPort);
                notifyStatusChange();
            }
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Leader election interrupted", e);
        } catch (Exception e) {
            log.error("Error during leader election", e);
        }
    }

    private int getActualServerPort() {
        try {
            return serverContext.getWebServer().getPort();
        } catch (Exception e) {
            log.warn("Failed to get actual server port, using default 8080", e);
            return 8080;
        }
    }

    // 역할을 수동으로 변경하는 메서드 (장애 시뮬레이션용)
    public void switchRole() {
        String newRole = "ACTIVE".equals(currentRole) ? "STANDBY" : "ACTIVE";
        log.info("Role switched from {} to {} for instance {}", currentRole, newRole, instanceId);
        updateRole(newRole);
        notifyStatusChange();
    }

    // 장애 감지 및 자동 전환 로직
    private void checkForFailoverIfNeeded() {
        if ("STANDBY".equals(currentRole)) {
            // STANDBY인 경우, ACTIVE 인스턴스의 상태를 확인
            boolean activeIsDown = !isActivePeerHealthy();
            if (activeIsDown) {
                log.warn("ACTIVE instance is down! Promoting STANDBY to ACTIVE");
                updateRole("ACTIVE");
                notifyStatusChange();
            }
        } else if ("ACTIVE".equals(currentRole)) {
            // ACTIVE인 경우, 더 낮은 포트의 피어가 복구되었는지 확인
            checkForHigherPriorityPeer();
        }
    }

    private void checkForHigherPriorityPeer() {
        int myPort = getActualServerPort();
        
        for (String port : PEER_PORTS) {
            int peerPort = Integer.parseInt(port);
            if (peerPort >= myPort) {
                continue; // 자기보다 높거나 같은 포트는 무시
            }
            
            try {
                String healthUrl = "http://localhost:" + port + "/api/monitoring/status";
                DaemonStatus peerStatus = restTemplate.getForObject(healthUrl, DaemonStatus.class);
                
                if (peerStatus != null && peerStatus.isHealthy()) {
                    log.info("Higher priority peer on port {} is back online, stepping down to STANDBY", peerPort);
                    updateRole("STANDBY");
                    notifyStatusChange();
                    return;
                }
            } catch (Exception e) {
                // 연결 실패는 정상 (피어가 다운된 상태)
            }
        }
    }

    // 다른 피어의 Health 상태 확인
    private boolean isActivePeerHealthy() {
        int myPort = getActualServerPort();
        
        for (String port : PEER_PORTS) {
            if (port.equals(String.valueOf(myPort))) {
                continue; // 자기 자신은 제외
            }
            
            try {
                String healthUrl = "http://localhost:" + port + "/api/monitoring/status";
                DaemonStatus peerStatus = restTemplate.getForObject(healthUrl, DaemonStatus.class);
                
                if (peerStatus != null && "ACTIVE".equals(peerStatus.getRole()) && peerStatus.isHealthy()) {
                    log.debug("ACTIVE peer on port {} is healthy", port);
                    return true;
                }
            } catch (Exception e) {
                log.debug("Failed to check peer health on port {}: {}", port, e.getMessage());
            }
        }
        
        log.debug("No healthy ACTIVE peer found");
        return false;
    }

    // 내부 이벤트 클래스
    public static class StatusUpdateEvent {
        private final DaemonStatus status;
        
        public StatusUpdateEvent(DaemonStatus status) {
            this.status = status;
        }
        
        public DaemonStatus getStatus() {
            return status;
        }
    }
}
