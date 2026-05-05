package com.agentplatform.compensation;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

/**
 * JPA-backed compensation registry. Persists compensation commands to
 * PostgreSQL and executes them in LIFO order on saga failure.
 */
@Repository
@Transactional
public class JpaCompensationRegistry implements CompensationRegistry {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void register(String agentId, String stepId, String stepName,
                         CompensationCommand command) {
        CompensationEntry entry = new CompensationEntry(agentId, stepId, stepName, command);
        em.persist(entry);
        em.flush(); // ensure it's written before the next step runs
    }

    @Override
    public List<CompensationEntry> getPendingCompensations(String agentId) {
        return em.createQuery(
                "SELECT e FROM CompensationEntry e " +
                "WHERE e.agentId = :agentId AND e.executed = false " +
                "ORDER BY e.createdAt DESC",
                CompensationEntry.class)
                .setParameter("agentId", agentId)
                .getResultList();
    }

    @Override
    public void markExecuted(String entryId) {
        CompensationEntry entry = em.find(CompensationEntry.class, entryId);
        if (entry != null) {
            entry.markExecuted();
            em.merge(entry);
        }
    }

    @Override
    public void compensateAll(String agentId) {
        List<CompensationEntry> entries = getPendingCompensations(agentId);

        // Results are already ordered by createdAt DESC (newest first = LIFO)
        for (CompensationEntry entry : entries) {
            CompensationCommand command = CommandFactory.from(entry);

            try {
                command.execute();
                markExecuted(entry.getId());
                System.out.println("[COMPENSATION] ✓ Executed: " + entry.getStepName()
                        + " (" + entry.getCommandType() + ")");
            } catch (Exception e) {
                entry.incrementRetryCount();
                em.merge(entry);
                System.err.println("[COMPENSATION] ✗ Failed: " + entry.getStepName()
                        + " — " + e.getMessage()
                        + " (retry #" + entry.getRetryCount() + ")");
                // In production: push to dead-letter queue after max retries
            }
        }
    }
    @Override
    public void clearForAgent(String agentId) {
        em.createQuery("DELETE FROM CompensationEntry e WHERE e.agentId = :agentId")
                .setParameter("agentId", agentId)
                .executeUpdate();
    }

    @Override
    public void markAllCompleted(String agentId) {
        em.createQuery("UPDATE CompensationEntry e SET e.executed = true, "
                        + "e.executedAt = CURRENT_TIMESTAMP "
                        + "WHERE e.agentId = :agentId AND e.executed = false")
                .setParameter("agentId", agentId)
                .executeUpdate();
    }
}
