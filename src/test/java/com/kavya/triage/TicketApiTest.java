package com.kavya.triage;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TicketApiTest {

    @Autowired MockMvc mvc;

    private String createTicket(String title, String description) throws Exception {
        String body = mvc.perform(post("/tickets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"description\":\"" + description + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"id\":(\\d+).*", "$1");
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void userCanCreateAndListTicketsWithPagination() throws Exception {
        createTicket("Login OTP delayed", "OTP emails arrive late");
        mvc.perform(get("/tickets").param("search", "OTP").param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(empty())))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void unfilteredListWithNoParamsReturnsTickets() throws Exception {
        // Regression: GET /tickets with no search/filter params must not error.
        // The old JPQL (:param IS NULL OR ...) query failed on PostgreSQL
        // because it cannot infer the type of null-bound parameters.
        createTicket("Unfiltered list regression", "Visible with no filters");
        mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(empty())))
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.page").value(0));
        mvc.perform(get("/tickets").param("search", "").param("category", "")
                        .param("priority", "").param("status", "").param("source", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(empty())));
    }

    @Test
    @WithMockUser(username = "agent", roles = "AGENT")
    void agentCanTriageWithRuleFallbackAndFilterByCategory() throws Exception {
        String id = createTicket("Payment stuck", "Checkout payment pending");
        mvc.perform(post("/tickets/" + id + "/triage").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRIAGED"))
                .andExpect(jsonPath("$.triageResult.category").value("Payments"))
                .andExpect(jsonPath("$.triageResult.source").value("RULE"));
        mvc.perform(get("/tickets").param("category", "Payments").param("source", "RULE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].triageResult.category", everyItem(equalTo("Payments"))));
        mvc.perform(get("/tickets/" + id + "/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventType", hasItems("CREATED", "TRIAGED")));
    }

    @Test
    @WithMockUser(username = "agent", roles = "AGENT")
    void agentCanChangeStatus() throws Exception {
        String id = createTicket("Slow dashboard", "Dashboard is slow to load");
        mvc.perform(patch("/tickets/" + id + "/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void userCannotTriageOrChangeStatusOrDelete() throws Exception {
        String id = createTicket("Invoice wrong", "Billing total mismatch");
        mvc.perform(post("/tickets/" + id + "/triage").with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/tickets/" + id + "/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/tickets/" + id).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanDeleteTicket() throws Exception {
        String id = createTicket("Duplicate ticket", "Please remove");
        mvc.perform(delete("/tickets/" + id).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/tickets/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("ticket not found"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void dashboardStatsAndMe() throws Exception {
        mvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.byStatus").exists())
                .andExpect(jsonPath("$.aiTriagedPercent").exists());
        mvc.perform(get("/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void blankTitleIsRejected() throws Exception {
        mvc.perform(post("/tickets").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"description\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }
}
