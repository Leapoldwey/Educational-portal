package org.example.videointegrationservice.repository;
import org.example.videointegrationservice.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    @Modifying
    @Query("delete from OutboxEvent e where e.sentAt < :threshold")
    int deleteOlderThan(@Param("threshold") LocalDateTime threshold);
}
