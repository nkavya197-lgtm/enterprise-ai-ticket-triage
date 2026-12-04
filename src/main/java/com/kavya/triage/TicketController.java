package com.kavya.triage;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/tickets")
public class TicketController {
    private final TriageService triageService;
    private final AtomicLong ids = new AtomicLong(1);
    private final Map<Long, Ticket> tickets = new ConcurrentHashMap<>();
    private final Map<Long, List<AuditEvent>> auditEvents = new ConcurrentHashMap<>();

    public TicketController(TriageService triageService) {
        this.triageService = triageService;
    }

    @PostMapping
    public Ticket create(@RequestBody TicketRequest request) {
        if (request.title() == null || request.title().isBlank() || request.description() == null || request.description().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title and description are required");
        }
        long id = ids.getAndIncrement();
        Ticket ticket = new Ticket(id, request.title(), request.description(), request.customerName(), request.module(), "NEW", null);
        tickets.put(id, ticket);
        addAudit(id, "CREATED", "Ticket created with status NEW");
        return ticket;
    }

    @GetMapping
    public List<Ticket> list() {
        return tickets.values().stream().toList();
    }

    @GetMapping("/{id}")
    public Ticket get(@PathVariable long id) {
        return findTicket(id);
    }

    @PostMapping("/{id}/triage")
    public Ticket triage(@PathVariable long id) {
        Ticket ticket = findTicket(id);
        TriageService.TriageResult result = triageService.triage(ticket.title(), ticket.description());
        Ticket updated = new Ticket(ticket.id(), ticket.title(), ticket.description(), ticket.customerName(), ticket.module(), "TRIAGED", result);
        tickets.put(id, updated);
        addAudit(id, "TRIAGED", "Category=" + result.category() + ", priority=" + result.priority() + ", source=" + result.source());
        return updated;
    }

    @PatchMapping("/{id}/status")
    public Ticket updateStatus(@PathVariable long id, @RequestBody StatusRequest request) {
        if (request.status() == null || request.status().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        Ticket ticket = findTicket(id);
        Ticket updated = new Ticket(ticket.id(), ticket.title(), ticket.description(), ticket.customerName(), ticket.module(), request.status(), ticket.triageResult());
        tickets.put(id, updated);
        addAudit(id, "STATUS_CHANGED", "Status changed to " + request.status());
        return updated;
    }

    @GetMapping("/{id}/audit")
    public List<AuditEvent> audit(@PathVariable long id) {
        findTicket(id);
        return auditEvents.getOrDefault(id, List.of());
    }

    private Ticket findTicket(long id) {
        Ticket ticket = tickets.get(id);
        if (ticket == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ticket not found");
        }
        return ticket;
    }

    private void addAudit(long ticketId, String eventType, String detail) {
        auditEvents.computeIfAbsent(ticketId, key -> new CopyOnWriteArrayList<>())
                .add(new AuditEvent(eventType, detail, Instant.now().toString()));
    }

    public record TicketRequest(String title, String description, String customerName, String module) {}
    public record StatusRequest(String status) {}
    public record AuditEvent(String eventType, String detail, String createdAt) {}
    public record Ticket(long id, String title, String description, String customerName, String module, String status, TriageService.TriageResult triageResult) {}
}
