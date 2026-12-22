package com.archit.authsystem.controller;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.service.*;
import jakarta.persistence.*;
import java.io.IOException;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Transactional
public class CaseController {
    private final CaseAccess access;
    private final EntityManager db;
    private final CaseJournal journal;

    public CaseController(CaseAccess access, EntityManager db, CaseJournal journal) {
        this.access = access;
        this.db = db;
        this.journal = journal;
    }

    @GetMapping("/grievances/page")
    public List<Grievance> page(Principal p, @RequestParam(defaultValue="mine") String scope,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return access.queue(access.user(p.getName()), scope, page, size);
    }

    @GetMapping("/grievances/{id}")
    public Grievance detail(Principal p, @PathVariable Long id) {
        return access.visible(id, access.user(p.getName()));
    }

    @GetMapping("/notifications")
    public List<Notice> notices(Principal p, @RequestParam(defaultValue="0") int page) {
        if (page < 0 || page > 1000000) throw new IllegalArgumentException("Invalid page");
        return db.createQuery("from Notice where recipient=:u order by id desc", Notice.class)
            .setParameter("u", access.user(p.getName()).getId()).setFirstResult(page * 20).setMaxResults(20).getResultList();
    }

    @PutMapping("/notifications/{id}/read")
    public void read(Principal p, @PathVariable Long id) {
        Notice n = db.find(Notice.class, id);
        if (n == null || !n.recipient.equals(access.user(p.getName()).getId())) throw new NoSuchElementException("Notification not found");
        n.seen = true;
    }

    @GetMapping("/grievances/{id}/history")
    public List<CaseEvent> history(Principal p, @PathVariable Long id) {
        User u = access.user(p.getName());
        Grievance g = access.visible(id, u);
        var events = db.createQuery("from CaseEvent where caseId=:id order by id", CaseEvent.class)
            .setParameter("id", id).getResultList();
        if (!access.staff(u, g)) {
            for (CaseEvent e : events) {
                db.detach(e);
                e.actorId = e.officerId = null;
            }
        }
        return events;
    }

    public record FileInfo(Long id, String filename, String mediaType) {}

    @GetMapping("/grievances/{id}/attachments")
    public List<FileInfo> files(Principal p, @PathVariable Long id) {
        access.visible(id, access.user(p.getName()));
        return db.createQuery("select e.id,e.filename,e.mediaType from Evidence e where caseId=:id order by id", Object[].class)
            .setParameter("id", id).getResultStream().map(r -> new FileInfo((Long)r[0], (String)r[1], (String)r[2])).toList();
    }

    @PostMapping("/grievances/{id}/attachments")
    public FileInfo attach(Principal p, @PathVariable Long id, @RequestParam MultipartFile file) throws IOException {
        User user = access.user(p.getName());
        Grievance g = access.visible(id, user);
        db.refresh(g, LockModeType.PESSIMISTIC_WRITE);
        if (g.getStatus() == GrievanceStatus.CLOSED || files(p, id).size() >= 5) {
            throw new IllegalStateException("Closed case or attachment limit reached");
        }
        if (file.isEmpty() || file.getSize() > 5242880) throw new IllegalArgumentException("File must be 1 byte to 5 MB");
        Evidence e = new Evidence();
        e.caseId = id;
        e.payload = file.getBytes();
        String signature = HexFormat.of().formatHex(e.payload, 0, Math.min(8, e.payload.length));
        String suffix;
        if (signature.startsWith("255044462d")) suffix = "pdf";
        else if (signature.startsWith("ffd8ff")) suffix = "jpg";
        else if (signature.equals("89504e470d0a1a0a")) suffix = "png";
        else throw new IllegalArgumentException("Expected a PDF, JPEG or PNG");
        e.mediaType = switch (suffix) {
            case "pdf" -> "application/pdf";
            case "jpg" -> "image/jpeg";
            default -> "image/png";
        };
        e.filename = "case-" + id + "-" + UUID.randomUUID().toString().substring(0,8) + "." + suffix;
        db.persist(e);
        journal.record(g, "ATTACHMENT_ADDED");
        return new FileInfo(e.id, e.filename, e.mediaType);
    }

    @GetMapping("/grievances/{id}/attachments/{fileId}")
    public ResponseEntity<byte[]> download(Principal p, @PathVariable Long id, @PathVariable Long fileId) {
        access.visible(id, access.user(p.getName()));
        Evidence file = db.find(Evidence.class, fileId);
        if (file == null || !file.caseId.equals(id)) throw new NoSuchElementException("File not found");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename + "\"").body(file.payload);
    }
}
