package com.archit.authsystem.controller;

import com.archit.authsystem.service.*;
import com.archit.authsystem.repository.GrievanceRepository;
import java.security.Principal;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final CaseAssistant assistant;
    private final CaseAccess access;
    private final GrievanceRepository grievances;
    public AssistantController(CaseAssistant assistant, CaseAccess access, GrievanceRepository grievances) {
        this.assistant = assistant;
        this.access = access;
        this.grievances = grievances;
    }

    public record Request(String text, String language, String scope) {
        boolean hindi() { return "hi".equals(language); }
    }

    @PostMapping("/suggest")
    public CaseAssistant.Suggestion suggest(@RequestBody Request body) {
        return assistant.suggest(body.text);
    }

    @PostMapping("/search")
    public List<CaseAssistant.Match> search(@RequestBody Request body, Principal principal) {
        return assistant.search(access.user(principal.getName()), Objects.requireNonNullElse(body.scope,"mine"), body.text, null, false);
    }

    @PostMapping("/duplicates")
    public List<CaseAssistant.Match> duplicates(@RequestBody Request body, Principal principal) {
        return assistant.search(access.user(principal.getName()), "mine", body.text, null, true);
    }

    @GetMapping("/resolution/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','SUB_ADMIN')")
    public CaseAssistant.Advice resolution(@PathVariable Long id, Principal principal,
            @RequestParam(defaultValue="en") String language) {
        var user = access.user(principal.getName());
        var g = access.visible(id, user);
        if (!access.staff(user, g)) throw new AccessDeniedException("Outside department");
        return assistant.advise(user, g, language.equals("hi"));
    }

    private String hindiStatus(com.archit.authsystem.entity.GrievanceStatus status) {
        return switch (status) {
            case PENDING -> "लंबित";
            case ASSIGNED -> "अधिकारी को सौंपी गई";
            case IN_PROGRESS -> "कार्य जारी है";
            case RESOLVED -> "समाधान हो गया";
            case CLOSED -> "बंद";
            case ESCALATED -> "उच्च अधिकारी को भेजी गई";
        };
    }

    @PostMapping("/chat")
    public Map<String,Object> chat(@RequestBody Request body) {
        if (body.text == null || body.text.isBlank() || body.text.length() > 1500) throw new IllegalArgumentException("Invalid message");
        boolean hi = body.hindi();
        String text = body.text.toLowerCase(Locale.ROOT);
        var code = Pattern.compile("\\b[a-f0-9]{8}\\b").matcher(text);
        if (code.find()) {
            var status = grievances.findByTrackingId(code.group().toUpperCase(Locale.ROOT));
            return Map.of("reply", status.map(g -> (hi ? "वर्तमान स्थिति — " : "Current status — ") + (hi ? hindiStatus(g.getStatus()) : g.getStatus().name()))
                .orElse(hi ? "ट्रैकिंग आईडी नहीं मिली।" : "No matching tracking ID."));
        }
        if (text.matches("(?s).*(track|status|स्थिति|ट्रैक).*")) return Map.of("reply", hi ?
            "अपनी आठ अक्षरों की ट्रैकिंग आईडी भेजें।" : "Send your eight-character tracking ID.");
        if (text.matches("(?s).*(how long|72 hours|escalat|कब|कितना समय).*")) return Map.of("reply", hi ?
            "72 घंटे बाद लंबित शिकायतें अगली घंटेवार जाँच में आगे भेजी जाती हैं।" :
            "Open cases older than 72 hours are escalated at the next hourly check.");
        if (text.matches("(?s).*(how to file|how do i file|कैसे दर्ज|^help$|^मदद$).*")) return Map.of("reply", hi ?
            "समस्या बताइए। सुझाव जाँचें, स्थान भरें और शिकायत जमा करें।" :
            "Describe the issue. Review the suggestion, add a location and submit the form.");
        return Map.of("reply", hi ? "सुझाव जाँचें। अभी शिकायत दर्ज नहीं हुई है।" :
            "Review this suggestion. Nothing has been filed yet.", "suggestion", assistant.suggest(body.text));
    }
}
