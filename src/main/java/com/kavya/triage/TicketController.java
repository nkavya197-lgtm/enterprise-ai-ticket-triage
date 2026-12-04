package com.kavya.triage;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {
    private final TriageService triageService;
    private final TicketRepository ticketRepository;
    private final AuditEventRepository auditEventRepository;

    public TicketController(TriageService triageService, TicketRepository ticketRepository, AuditEventRepository auditEventRepository) {
        this.triageService = triageService;
        this.ticketRepository = ticketRepository;
        this.auditEventRepository = auditEventRepository;
    }

    @PostMapping
    public TicketResponse create(@RequestBody TicketRequest request) {
        if (request.title() == null || request.title().isBlank() || request.description() == null || request.description().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title and description are required");
        }
        TicketEntity ticket = ticketRepository.save(new TicketEntity(request.title(), request.description(), request.customerName(), request.module(), "NEW"));
        addAudit(ticket.getId(), "CREATED", "Ticket created with status NEW");
        return toResponse(ticket);
    }

    @GetMapping
    public List<TicketResponse> list() {
        return ticketRepository.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable long id) {
        return toResponse(findTicket(id));
    }

    @PostMapping("/{id}/triage")
    public TicketResponse triage(@PathVariable long id) {
        TicketEntity ticket = findTicket(id);
        TriageService.TriageResult result = triageService.triage(ticket.getTitle(), ticket.getDescription());
        ticket.applyTriage(result);
        TicketEntity saved = ticketRepository.save(ticket);
        addAudit(id, "TRIAGED", "Category=" + result.category() + ", priority=" + result.priority() + ", source=" + result.source());
        return toResponse(saved);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable long id, @RequestBody StatusRequest request) {
        if (request.status() == null || request.status().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        TicketEntity ticket = findTicket(id);
        ticket.setStatus(request.status());
        TicketEntity saved = ticketRepository.save(ticket);
        addAudit(id, "STATUS_CHANGED", "Status changed to " + request.status());
        return toResponse(saved);
    }

    @GetMapping("/{id}/audit")
    public List<AuditResponse> audit(@PathVariable long id) {
        findTicket(id);
        return auditEventRepository.findByTicketIdOrderByIdAsc(id).stream()
                .map(event -> new AuditResponse(event.getEventType(), event.getDetail(), event.getCreatedAt().toString()))
                .toList();
    }

    private TicketEntity findTicket(long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ticket not found"));
    }

    private void addAudit(long ticketId, String eventType, String detail) {
        auditEventRepository.save(new AuditEventEntity(ticketId, eventType, detail));
    }

    private TicketResponse toResponse(TicketEntity ticket) {
        TriageService.TriageResult triageResult = ticket.getTriageCategory() == null ? null :
                new TriageService.TriageResult(ticket.getTriageCategory(), ticket.getTriagePriority(), ticket.getTriageNextAction(), ticket.getTriageSource());
        return new TicketResponse(ticket.getId(), ticket.getTitle(), ticket.getDescription(), ticket.getCustomerName(), ticket.getModule(), ticket.getStatus(), triageResult);
    }

    public record TicketRequest(String title, String description, String customerName, String module) {}
    public record StatusRequest(String status) {}
    public record AuditResponse(String eventType, String detail, String createdAt) {}
    public record TicketResponse(long id, String title, String description, String customerName, String module, String status, TriageService.TriageResult triageResult) {}
}
