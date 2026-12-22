package com.archit.authsystem.service;

import com.archit.authsystem.entity.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class CaseAssistant {
    private final SentenceEncoder encoder;
    private final CaseAccess access;
    private record Topic(String category, String examples, String steps, String hindi) {}
    private static final List<Topic> TOPICS = List.of(
        new Topic("Water Supply", "water supply pipe burst low pressure leak drinking water tap shortage",
            "Check supply pressure and leaks. Arrange inspection with the water team.",
            "पानी का दबाव और रिसाव जाँचें। जल विभाग से निरीक्षण कराएँ।"),
        new Topic("Electricity", "electricity power outage blackout transformer exposed electrical wire streetlight",
            "Ask the electricity team to assess hazards and verify service restoration.",
            "बिजली विभाग से खतरे और आपूर्ति की जाँच कराएँ।"),
        new Topic("Roads and Infrastructure", "road pothole pavement broken bridge footpath highway surface damage",
            "Check the location and request a site inspection from public works.",
            "स्थान जाँचें और लोक निर्माण विभाग से निरीक्षण कराएँ।"),
        new Topic("Sanitation", "garbage rubbish waste trash sewer sewage sanitation blocked drain collection",
            "Verify collection schedules and arrange a sanitation inspection.",
            "कचरा संग्रह का समय जाँचें और सफाई निरीक्षण कराएँ।"),
        new Topic("Public Safety", "public safety crime assault theft harassment unsafe traffic danger",
            "Assess immediate risk and refer to the appropriate safety team.",
            "तत्काल जोखिम का आकलन करें और सुरक्षा दल को सूचित करें।"),
        new Topic("Other", "administration documents certificate permit public office delay",
            "Verify the responsible office and request a documented update.",
            "संबंधित कार्यालय की पुष्टि करें और लिखित जानकारी माँगें।"));
    private static final Map<String,String> TERMS = Map.ofEntries(
        Map.entry("पानी","water"), Map.entry("जल आपूर्ति","water supply"), Map.entry("रिसाव","leak"),
        Map.entry("पाइप","pipe"), Map.entry("बिजली","electricity"), Map.entry("तार","wire"),
        Map.entry("सड़क","road"), Map.entry("गड्ढ","pothole"), Map.entry("कचरा","garbage"),
        Map.entry("सफाई","sanitation"), Map.entry("नाली","drain"), Map.entry("चोरी","theft"),
        Map.entry("सुरक्षा","safety"), Map.entry("खतरा","danger"), Map.entry("आग","fire"),
        Map.entry("बाढ़","flood"), Map.entry("घायल","injury"), Map.entry("बंद","outage"));

    public CaseAssistant(SentenceEncoder encoder, CaseAccess access) {
        this.encoder = encoder;
        this.access = access;
    }

    private String normalize(String raw) {
        String text = raw.toLowerCase(Locale.ROOT).replaceAll("\\S+@\\S+|\\d[\\d -]{8,}\\d", " ");
        for (var e : TERMS.entrySet()) text = text.replace(e.getKey(), " " + e.getValue() + " ");
        return text.replaceAll("\\s+", " ").trim();
    }

    public record Suggestion(String category, Department department, String priority, String summary, String engine) {}
    public record Match(Long id, String trackingId, String title, GrievanceStatus status, int score) {}
    public record Advice(String steps, List<Match> related, String engine) {}

    public String engine() { return encoder.enabled() ? "MiniLM" : "Keyword fallback"; }

    public Suggestion suggest(String raw) {
        Checks.required(raw, "Description", 1500);
        String text = normalize(raw);
        String category = "Other";
        double best = encoder.enabled() ? .27 : .05;
        for (Topic topic : TOPICS) {
            double score = encoder.similarity(text, topic.examples);
            if (score > best) {
                category = topic.category;
                best = score;
            }
        }
        String priority = text.matches("(?s).*\\b(fire|injury|electrocution|explosion|live wire|immediate danger)\\b.*") ? "Urgent"
            : text.matches("(?s).*\\b(flood\\w*|burst|outage|danger|exposed|unsafe|severe|no water)\\b.*") ? "High" : "Medium";
        if (priority.equals("Medium") && encoder.enabled()) {
            double risk = encoder.similarity(text, "Severe service disruption causing a dangerous public health hazard");
            if (risk > .50) priority = "High";
        }
        String summary = Arrays.stream(raw.trim().split("(?<=[.!?।])\\s+|\\n+")).limit(8)
            .max(Comparator.comparingDouble(line -> encoder.similarity(text, normalize(line)))).orElse(raw);
        if (summary.length() > 220) summary = summary.substring(0, 217) + "...";
        return new Suggestion(category, GrievanceService.mapCategoryToDepartment(category), priority, summary, engine());
    }

    public String body(Grievance g) {
        return Objects.toString(g.getTitle(), "") + " " + Objects.toString(g.getDescription(), "") + " " + Objects.toString(g.getLocation(), "");
    }

    public List<Match> search(User user, String scope, String query, Long exclude, boolean duplicates) {
        Checks.required(query, "Search text", 1600);
        String text = normalize(query);
        if (text.isBlank()) return List.of();
        int threshold = duplicates ? (encoder.enabled() ? 70 : 55) : 15;
        return access.queue(user, scope, 0, 100).stream()
            .filter(g -> !g.getId().equals(exclude))
            .map(g -> {
                String value = normalize(body(g));
                double score = encoder.similarity(text, value);
                if (!duplicates && (value.contains(text) || text.equalsIgnoreCase(g.getTrackingId()))) score = 1;
                return new Match(g.getId(), g.getTrackingId(), g.getTitle(), g.getStatus(), (int)Math.round(score * 100));
            }).filter(m -> m.score >= threshold)
            .sorted(Comparator.comparingInt(Match::score).reversed()).limit(8).toList();
    }

    public Advice advise(User user, Grievance g, boolean hindi) {
        var topic = TOPICS.stream().filter(t -> t.category.equals(g.getCategory())).findFirst()
            .orElse(TOPICS.get(TOPICS.size()-1));
        String steps = (hindi ? topic.hindi : topic.steps) + (hindi
            ? " कार्रवाई और परिणाम की पुष्टि करने के बाद ही समाधान लिखें।"
            : " Confirm the outcome and record actual work before resolving.");
        return new Advice(steps, search(user, "team", body(g), g.getId(), false), engine());
    }
}
