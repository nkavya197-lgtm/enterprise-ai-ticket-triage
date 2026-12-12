package com.kavya.triage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/tickets")
public class TicketController {
    private static final Logger log = LoggerFactory.getLogger(TicketController.class);
    private static final Set<String> SORTABLE = Set.of("id", "title", "status", "triageCategory", "triagePriority");

    private final TriageService triageService;
    private final TicketRepository ticketRepository;
    private final AuditEventRepository auditEventRepository;

    public TicketController(TriageService triageService, TicketRepository ticketRepository, AuditEventRepository auditEventRepository) {
        this.triageService = triageService;
        this.ticketRepository = ticketRepository;
        this.auditEventRepository = auditEventRepository;
    }

    @PostMapping
    public TicketResponse create(@RequestBody TicketRequest request, Authentication auth) {
        if (request.title() == null || request.title().isBlank() || request.description() == null || request.description().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title and description are required");
        }
        TicketEntity ticket = ticketRepository.save(new TicketEntity(request.title(), request.description(), request.customerName(), request.module(), "NEW"));
        addAudit(ticket.getId(), "CREATED", "Ticket created with status NEW by " + auth.getName());
        log.info("Ticket {} created by {}", ticket.getId(), auth.getName());
        return toResponse(ticket);
    }

    /**
     * Search + filters + pagination.
     * e.g. GET /tickets?search=login&category=Authentication&priority=HIGH&status=TRIAGED&source=GEMINI&page=0&size=10&sort=id,desc
     */
    @GetMapping
    public PageResponse<TicketResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String source,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,desc") String sort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<TicketEntity> result = ticketRepository.search(
                blankToNull(search), blankToNull(category), blankToNull(priority),
                blankToNull(status), blankToNull(source),
                PageRequest.of(safePage, safeSize, parseSort(sort)));
        return new PageResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable long id) {
        return toResponse(findTicket(id));
    }

    @PostMapping("/{id}/triage")
    public TicketResponse triage(@PathVariable long id, Authentication auth) {
        TicketEntity ticket = findTicket(id);
        TriageService.TriageResult result = triageService.triage(ticket.getTitle(), ticket.getDescription());
        ticket.applyTriage(result);
        TicketEntity saved = ticketRepository.save(ticket);
        addAudit(id, "TRIAGED", "Category=" + result.category() + ", priority=" + result.priority()
                + ", source=" + result.source() + " by " + auth.getName());
        return toResponse(saved);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable long id, @RequestBody StatusRequest request, Authentication auth) {
        if (request.status() == null || request.status().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        TicketEntity ticket = findTicket(id);
        ticket.setStatus(request.status());
        TicketEntity saved = ticketRepository.save(ticket);
        addAudit(id, "STATUS_CHANGED", "Status changed to " + request.status() + " by " + auth.getName());
        return toResponse(saved);
    }

    /** ADMIN only (enforced in SecurityConfig). Audit rows are kept for history. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, Authentication auth) {
        TicketEntity ticket = findTicket(id);
        addAudit(id, "DELETED", "Ticket deleted by " + auth.getName());
        ticketRepository.delete(ticket);
        log.info("Ticket {} deleted by {}", id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/audit")
    public List<AuditResponse> audit(@PathVariable long id) {
        findTicket(id);
        return auditEventRepository.findByTicketIdOrderByIdAsc(id).stream()
                .map(event -> new AuditResponse(event.getEventType(), event.getDetail(), event.getCreatedAt().toString()))
                .toList();
    }

    private Sort parseSort(String sort) {
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!SORTABLE.contains(field)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unsupported sort field: " + field);
        }
        Sort.Direction direction = parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc")
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, field);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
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
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
