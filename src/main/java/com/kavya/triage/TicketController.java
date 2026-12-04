package com.kavya.triage;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/tickets")
public class TicketController {
    private final TriageService triageService;
    private final AtomicLong ids = new AtomicLong(1);
    private final Map<Long, Ticket> tickets = new ConcurrentHashMap<>();

    public TicketController(TriageService triageService) {
        this.triageService = triageService;
    }

    @PostMapping
    public Ticket create(@RequestBody TicketRequest request) {
        long id = ids.getAndIncrement();
        Ticket ticket = new Ticket(id, request.title(), request.description(), request.customerName(), request.module(), "NEW", null);
        tickets.put(id, ticket);
        return ticket;
    }

    @GetMapping
    public List<Ticket> list() {
        return tickets.values().stream().toList();
    }

    @PostMapping("/{id}/triage")
    public Ticket triage(@PathVariable long id) {
        Ticket ticket = tickets.get(id);
        TriageService.TriageResult result = triageService.triage(ticket.title(), ticket.description());
        Ticket updated = new Ticket(ticket.id(), ticket.title(), ticket.description(), ticket.customerName(), ticket.module(), "TRIAGED", result);
        tickets.put(id, updated);
        return updated;
    }

    public record TicketRequest(String title, String description, String customerName, String module) {}
    public record Ticket(long id, String title, String description, String customerName, String module, String status, TriageService.TriageResult triageResult) {}
}
