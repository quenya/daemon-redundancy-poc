package com.example.ft_daemon.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedMessage {
    private Long id;
    private String messageId;
    private String content;
    private String processedBy; // daemon instance id
    private LocalDateTime processedAt;
    private String status; // SUCCESS, FAILED
    private String errorMessage;
}
