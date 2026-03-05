package org.example.supportservice.repository;

import org.example.supportservice.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    Page<Message> findMessageByTicketId(UUID ticketId, Pageable pageable);
}
