package com.archit.authsystem;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.jwt.JwtUtil;
import com.archit.authsystem.repository.*;
import com.archit.authsystem.service.GrievanceEscalationScheduler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:grievance;MODE=MySQL;NON_KEYWORDS=USER;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class AuthsystemApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JwtUtil jwt;
    @Autowired UserRepository users;
    @Autowired GrievanceRepository grievances;
    @Autowired GrievanceEscalationScheduler scheduler;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;
    private static final String API = "/api/grievances";
    private static final String AUTH = "Authorization";

    private String bearer(String email) {
        return "Bearer " + jwt.generateToken(email);
    }

    @Test
    void registerLoginAndChangePassword() throws Exception {
        String body = """
            {"id":1,"username":"Citizen","email":"new@example.org","password":"example123","role":"ADMIN"}
            """;
        mvc.perform(post("/api/users/register").contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"))
            .andExpect(jsonPath("$.password").doesNotExist());
        String login = mvc.perform(post("/api/users/login").contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        mvc.perform(put("/api/users/change-password").header(AUTH, "Bearer " + json.readTree(login).get("token").asText())
            .contentType("application/json").content("""
                {"currentPassword":"example123","newPassword":"new-secret"}
                """)).andExpect(status().isOk());
        mvc.perform(post("/api/users/register").contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void workflowAndPublicPrivacy() throws Exception {
        String admin = bearer("admin@portal.com");
        String officer = bearer("subadmin@portal.com");
        String citizen = bearer("user@portal.com");
        Long officerId = users.findByEmail("subadmin@portal.com").orElseThrow().getId();
        String result = mvc.perform(post(API).header(AUTH, citizen).contentType("application/json").content("""
            {"id":999,"title":"Private title","category":"Roads and Infrastructure","status":"CLOSED",
             "resolutionNote":"forged","assignedOfficer":{"id":1}}
            """)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.assignedOfficer").isEmpty()).andExpect(jsonPath("$.resolutionNote").isEmpty())
            .andReturn().getResponse().getContentAsString();
        String path = API + "/" + json.readTree(result).get("id").asLong();
        String tracking = json.readTree(result).get("trackingId").asText();
        String response = mvc.perform(get(API + "/track/" + tracking)).andExpect(status().isOk())
            .andExpect(jsonPath("$.trackingId").value(tracking)).andExpect(jsonPath("$.citizen").doesNotExist())
            .andExpect(jsonPath("$.assignedOfficer").doesNotExist()).andExpect(jsonPath("$.title").doesNotExist())
            .andReturn().getResponse().getContentAsString();
        assertEquals(5, json.readTree(response).size());
        mvc.perform(put(path + "/close").header(AUTH, admin)).andExpect(status().isConflict());
        mvc.perform(put(path + "/assign").header(AUTH, admin).param("officerId",
            users.findByEmail("user@portal.com").orElseThrow().getId().toString())).andExpect(status().isBadRequest());
        mvc.perform(put(path + "/assign").header(AUTH, admin).param("officerId", officerId.toString()))
            .andExpect(status().isOk());
        mvc.perform(put(path + "/in-progress").header(AUTH, officer)).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(put(path + "/resolve").header(AUTH, officer).param("note", "   ")).andExpect(status().isBadRequest());
        mvc.perform(put(path + "/resolve").header(AUTH, officer).param("note", "Fixed")).andExpect(status().isOk());
        mvc.perform(put(path + "/close").header(AUTH, admin)).andExpect(status().isOk());
        mvc.perform(put(path + "/assign").header(AUTH, admin).param("officerId", officerId.toString()))
            .andExpect(status().isConflict());
    }

    @Test
    void unassignedOfficerCannotWorkOrSeeUnscopedQueue() throws Exception {
        User officer = users.findByEmail("subadmin@portal.com").orElseThrow();
        Grievance g = new Grievance();
        g.setStatus(GrievanceStatus.ASSIGNED);
        g.setDepartment(officer.getDepartment());
        g.setAssignedOfficer(users.findByEmail("admin@portal.com").orElseThrow());
        grievances.saveAndFlush(g);
        String token = bearer(officer.getEmail());
        mvc.perform(put(API + "/" + g.getId() + "/resolve").header(AUTH, token).param("note", "Fixed"))
            .andExpect(status().isForbidden());
        officer.setDepartment(null);
        users.saveAndFlush(officer);
        mvc.perform(get(API).header(AUTH, token)).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void assignedOfficerCanStillResolveDirectly() throws Exception {
        User officer = users.findByEmail("subadmin@portal.com").orElseThrow();
        Grievance g = new Grievance();
        g.setStatus(GrievanceStatus.ASSIGNED);
        g.setDepartment(officer.getDepartment());
        g.setAssignedOfficer(officer);
        grievances.saveAndFlush(g);
        String path = API + "/" + g.getId() + "/resolve";
        mvc.perform(put(path).header(AUTH, bearer("user@portal.com")).param("note", "Done"))
            .andExpect(status().isForbidden());
        mvc.perform(put(path).header(AUTH, bearer(officer.getEmail())).param("note", "Done"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.resolvedAt").isNotEmpty());
    }

    @Test
    void onlyOverdueOpenCasesEscalate() {
        for (GrievanceStatus status : GrievanceStatus.values()) {
            Grievance g = new Grievance();
            g.setStatus(status);
            grievances.save(g);
        }
        em.flush();
        jdbc.update("update grievance set filed_at = ?", LocalDateTime.now().minusHours(73));
        em.clear();
        Grievance fresh = new Grievance();
        fresh.setStatus(GrievanceStatus.PENDING);
        grievances.saveAndFlush(fresh);
        scheduler.escalateOverdueGrievances();
        assertEquals(4L, grievances.countByStatus(GrievanceStatus.ESCALATED));
        assertEquals(1L, grievances.countByStatus(GrievanceStatus.PENDING));
    }
}
