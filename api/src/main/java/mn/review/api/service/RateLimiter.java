package mn.review.api.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Нэг дугаар руу илгээх SMS-ийн тоог хязгаарлах, нэг токеныг дахин ашиглахаас сэргийлэх (санах ойд). */
@Component
public class RateLimiter {
    private final Map<String, List<Long>> hits = new ConcurrentHashMap<>();
    private final Map<String, Long> used = new ConcurrentHashMap<>();

    public synchronized boolean allow(String key, int limit, long windowMs) {
        long now = System.currentTimeMillis();
        List<Long> list = new ArrayList<>(hits.getOrDefault(key, List.of()).stream().filter(t -> now - t < windowMs).toList());
        if (list.size() >= limit) {
            hits.put(key, list);
            return false;
        }
        list.add(now);
        hits.put(key, list);
        return true;
    }

    public synchronized boolean consumeOnce(String id, long ttlMs) {
        long now = System.currentTimeMillis();
        used.values().removeIf(exp -> exp < now);
        if (used.containsKey(id)) return false;
        used.put(id, now + ttlMs);
        return true;
    }
}
