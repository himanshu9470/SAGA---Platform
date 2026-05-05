package com.agentplatform.api;

import com.agentplatform.compensation.CompensationEntry;
import com.agentplatform.compensation.CompensationRegistry;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST API for querying compensation entries — feeds the web dashboard.
 */
@RestController
@RequestMapping("/api/compensations")
@CrossOrigin(origins = "*")
@Transactional(readOnly = true)
public class CompensationController {

    @PersistenceContext
    private EntityManager em;

    @GetMapping
    public List<Map<String, Object>> listAll() {
        List<CompensationEntry> entries = em.createQuery(
                "SELECT e FROM CompensationEntry e ORDER BY e.createdAt DESC",
                CompensationEntry.class)
                .setMaxResults(100)
                .getResultList();

        return entries.stream().map(this::toMap).collect(Collectors.toList());
    }

    @GetMapping("/agent/{agentId}")
    public List<Map<String, Object>> byAgent(@PathVariable String agentId) {
        List<CompensationEntry> entries = em.createQuery(
                "SELECT e FROM CompensationEntry e WHERE e.agentId = :agentId ORDER BY e.createdAt DESC",
                CompensationEntry.class)
                .setParameter("agentId", agentId)
                .getResultList();

        return entries.stream().map(this::toMap).collect(Collectors.toList());
    }

    private Map<String, Object> toMap(CompensationEntry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("agentId", e.getAgentId());
        m.put("stepName", e.getStepName());
        m.put("commandType", e.getCommandType());
        m.put("commandPayload", e.getCommandPayload());
        m.put("executed", e.isExecuted());
        m.put("retryCount", e.getRetryCount());
        m.put("createdAt", e.getCreatedAt() != null ? e.getCreatedAt().toString() : null);
        m.put("executedAt", e.getExecutedAt() != null ? e.getExecutedAt().toString() : null);
        return m;
    }
}
