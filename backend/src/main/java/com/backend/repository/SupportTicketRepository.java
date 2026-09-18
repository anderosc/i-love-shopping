package com.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.SupportTicket;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
}