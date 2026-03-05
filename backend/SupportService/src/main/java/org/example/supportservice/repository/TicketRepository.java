package org.example.supportservice.repository;

import org.example.supportservice.entity.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    Page<Ticket> findTicketsByUserId(UUID userId, Pageable pageable);

    @Query("select t from Ticket t where t.assignedToId = :assignedToId and t.status = 'IN_PROGRESS'")
    Page<Ticket> findTicketByAssignedToIdAndStatusInProgress(@Param("assignedToId") UUID assignedToId, Pageable pageable);

    @Query("select t from Ticket t where t.status = 'OPEN'")
    Page<Ticket> findOpenTickets(Pageable pageable);
}
