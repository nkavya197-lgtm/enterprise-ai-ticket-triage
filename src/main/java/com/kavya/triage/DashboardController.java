package com.kavya.triage;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dashboard statistics and current-user info for the UI. */
@RestController
@RequestMapping("/api")
public class DashboardController {
    private final TicketRepository ticketRepository;

    public DashboardController(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        String role = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst().orElse("USER");
        return new MeResponse(auth.getName(), role);
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        long total = ticketRepository.count();
        Map<String, Long> bySource = toMap(ticketRepository.countBySource());
        long triaged = bySource.values().stream().mapToLong(Long::longValue).sum();
        long aiTriaged = bySource.getOrDefault("GEMINI", 0L);
        double aiPercent = triaged == 0 ? 0.0 : Math.round(aiTriaged * 1000.0 / triaged) / 10.0;
        return new StatsResponse(total, triaged, aiTriaged, aiPercent,
                toMap(ticketRepository.countByStatus()),
                toMap(ticketRepository.countByCategory()),
                toMap(ticketRepository.countByPriority()),
                bySource);
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Object[] row : rows) {
            map.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        return map;
    }

    public record MeResponse(String username, String role) {}
    public record StatsResponse(long totalTickets, long triagedTickets, long aiTriagedTickets,
                                double aiTriagedPercent,
                                Map<String, Long> byStatus, Map<String, Long> byCategory,
                                Map<String, Long> byPriority, Map<String, Long> bySource) {}
}
