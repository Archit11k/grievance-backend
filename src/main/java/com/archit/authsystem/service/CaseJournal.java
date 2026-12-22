package com.archit.authsystem.service;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseJournal {
    private final EntityManager db;
    private final UserRepository users;

    public CaseJournal(EntityManager db, UserRepository users) {
        this.db = db;
        this.users = users;
    }

    @Transactional
    public void record(Grievance g, String action) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        User actor = auth == null ? null : users.findByEmail(auth.getName()).orElse(null);
        CaseEvent event = new CaseEvent();
        event.caseId = g.getId();
        event.trackingId = g.getTrackingId();
        event.action = action;
        event.actorRole = actor == null ? "SYSTEM" : actor.getRole().name();
        event.actorId = actor == null ? null : actor.getId();
        event.officerId = g.getAssignedOfficer() == null ? null : g.getAssignedOfficer().getId();
        db.persist(event);
        Set<Long> recipients = new HashSet<>();
        if (g.getCitizen() != null) recipients.add(g.getCitizen().getId());
        if (event.officerId != null) recipients.add(event.officerId);
        if ("ESCALATED".equals(action)) {
            recipients.addAll(db.createQuery("select u.id from User u where u.role=:role and (u.department is null or u.department=:dept)", Long.class)
                .setParameter("role", Role.ADMIN).setParameter("dept", g.getDepartment()).getResultList());
        }
        for (Long recipient : recipients) {
            Notice notice = new Notice();
            notice.recipient = recipient;
            notice.caseId = event.caseId;
            notice.trackingId = event.trackingId;
            notice.action = action;
            db.persist(notice);
        }
    }
}
