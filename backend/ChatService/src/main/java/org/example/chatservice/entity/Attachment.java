package org.example.chatservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.chatservice.enums.AttachmentStatus;

import java.time.Instant;
import java.util.UUID;

@Entity
@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "attachments")
public class Attachment {
    @Id
    private UUID id;

    @Column(name = "conversation_id")
    private UUID conversationId;

    @Column(name = "uploader_id", nullable = false)
    private UUID uploaderId;

    @Column(name = "storage_key", nullable = false, length = 1024)
    private String storageKey;

    @Column(nullable = false)
    private String filename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    private Long size;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private AttachmentStatus status;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;
}
