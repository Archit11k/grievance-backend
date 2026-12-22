package com.archit.authsystem.service;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class CaseAccess {
    private final EntityManager db;
    private final UserRepository users;

    public CaseAccess(EntityManager db, UserRepository users) {
        this.db = db;
        this.users = users;
    }

    public User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> new AccessDeniedException("Unknown account"));
    }

    public boolean staff(User u, Grievance g) {
        return (u.getRole() == Role.ADMIN && u.getDepartment() == null)
            || (u.getRole() != Role.USER && u.getDepartment() != null && u.getDepartment() == g.getDepartment());
    }

    public Grievance visible(Long id, User user) {
        Grievance g = db.find(Grievance.class, id);
        if (g == null || !(staff(user, g) || (g.getCitizen() != null && user.getId().equals(g.getCitizen().getId())))) {
            throw new NoSuchElementException("Case not found");
        }
        return g;
    }

    public List<Grievance> queue(User user, String scope, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || page > 1000000) throw new IllegalArgumentException("Invalid page or size");
        String where = switch (scope) {
            case "mine" -> "g.citizen=:person";
            case "assigned", "team" -> {
                if (user.getRole() == Role.USER) throw new AccessDeniedException("Staff only");
                String filter = user.getRole() == Role.ADMIN && user.getDepartment() == null ? "1=1" : "g.department=:dept";
                yield scope.equals("assigned") ? filter + " and g.assignedOfficer=:person" : filter;
            }
            default -> throw new IllegalArgumentException("Unknown queue");
        };
        var query = db.createQuery("select g from Grievance g where " + where + " order by g.id desc", Grievance.class);
        if (where.contains(":person")) query.setParameter("person", user);
        if (where.contains(":dept")) query.setParameter("dept", user.getDepartment());
        return query.setFirstResult(page * size).setMaxResults(size).getResultList();
    }
}
