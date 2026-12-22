package com.archit.authsystem.service;

import ai.onnxruntime.*;
import jakarta.annotation.PreDestroy;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Uncased WordPiece, mean pooling and L2 normalization for all-MiniLM-L6-v2. */
@Service
public class SentenceEncoder {
    private final Map<String,Integer> vocabulary = new HashMap<>();
    private final Map<String,float[]> cache = Collections.synchronizedMap(new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,float[]> e) { return size() > 1024; }
    });
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+|[^\\s\\p{L}\\p{N}]");
    private OrtSession session;
    private OrtEnvironment env;

    public SentenceEncoder(@Value("${portal.models:.models}") String directory) {
        Path root = Path.of(directory);
        if (!Files.exists(root.resolve("model.onnx"))) return;
        try (var options = new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(2);
            var lines = Files.readAllLines(root.resolve("vocab.txt"));
            for (int i = 0; i < lines.size(); i++) vocabulary.put(lines.get(i), i);
            env = OrtEnvironment.getEnvironment();
            session = env.createSession(root.resolve("model.onnx").toString(), options);
        } catch (Exception | LinkageError unavailable) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Local encoder unavailable, using word matching", unavailable);
        }
    }

    public boolean enabled() { return session != null; }

    private long[] tokenize(String text) {
        var ids = new ArrayList<Integer>();
        ids.add(101);
        var matcher = TOKEN.matcher(Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", ""));
        while (matcher.find() && ids.size() < 255) {
            String word = matcher.group();
            int start = 0;
            int mark = ids.size();
            while (start < word.length() && ids.size() < 255) {
                int end = Math.min(word.length(), start + 100);
                Integer id = null;
                while (end > start) {
                    id = vocabulary.get((start == 0 ? "" : "##") + word.substring(start, end));
                    if (id != null) break;
                    end--;
                }
                if (id == null) {
                    ids.subList(mark, ids.size()).clear();
                    ids.add(100);
                    break;
                }
                ids.add(id);
                start = end;
            }
        }
        ids.add(102);
        return ids.stream().mapToLong(Integer::longValue).toArray();
    }

    private float[] encode(String text) {
        float[] known = cache.get(text);
        if (known != null) return known;
        long[] ids = tokenize(text);
        long[] mask = new long[ids.length];
        Arrays.fill(mask, 1);
        try (var input = OnnxTensor.createTensor(env, new long[][]{ids});
             var attention = OnnxTensor.createTensor(env, new long[][]{mask});
             var types = OnnxTensor.createTensor(env, new long[1][ids.length]);
             var result = session.run(Map.of("input_ids", input, "attention_mask", attention, "token_type_ids", types))) {
            float[][] tokens = ((float[][][]) result.get(0).getValue())[0];
            float[] out = new float[tokens[0].length];
            for (float[] token : tokens) for (int i = 0; i < out.length; i++) out[i] += token[i];
            double norm = Math.sqrt(dot(out, out));
            if (norm > 0) for (int i = 0; i < out.length; i++) out[i] /= norm;
            cache.put(text, out);
            return out;
        } catch (OrtException e) {
            throw new IllegalStateException("Could not encode this text", e);
        }
    }

    private double dot(float[] a, float[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) sum += a[i] * b[i];
        return sum;
    }

    public double similarity(String a, String b) {
        if (enabled()) return dot(encode(a), encode(b));
        Set<String> left = new HashSet<>(Arrays.asList(a.split("\\s+")));
        Set<String> right = new HashSet<>(Arrays.asList(b.split("\\s+")));
        double length = Math.sqrt(left.size() * right.size());
        left.retainAll(right);
        return left.size() / Math.max(1, length);
    }

    @PreDestroy void close() throws OrtException { if (session != null) session.close(); }
}
