package com.portfolio.service;

import com.portfolio.model.HistoricalDay;
import com.portfolio.model.Quote;
import org.json.*;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class AlphaVantageService {

    private static final String BASE = "https://www.alphavantage.co/query";
    private static final long   CACHE_TTL_MS     = 15 * 60 * 1000L;  // 15 min
    private static final long   HIST_CACHE_TTL   = 60 * 60 * 1000L;  // 1 h (compact)
    private static final long   HIST_FULL_TTL    = 6  * 60 * 60 * 1000L;

    private final StorageService storage;
    private final HttpClient http;

    // In-memory quote cache: ticker → (quote, timestamp)
    private final Map<String, long[]> quoteTsMap = new ConcurrentHashMap<>();
    private final Map<String, Quote>  quoteCache = new ConcurrentHashMap<>();

    // Rate limiter: track last 5 request timestamps
    private final Deque<Long> reqTimes = new ArrayDeque<>();

    public AlphaVantageService(StorageService storage) {
        this.storage = storage;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    private String apiKey() {
        return storage.getSetting("apiKey", "demo");
    }

    // ─── Rate limiter ─────────────────────────────────────────────────────────

    private synchronized void rateLimit() throws InterruptedException {
        long now = System.currentTimeMillis();
        // Remove timestamps older than 1 minute
        reqTimes.removeIf(t -> now - t > 60_000);
        if (reqTimes.size() >= 5) {
            long oldest = reqTimes.peekFirst();
            long wait = 60_100 - (now - oldest);
            if (wait > 0) Thread.sleep(wait);
            reqTimes.removeIf(t -> System.currentTimeMillis() - t > 60_000);
        }
        reqTimes.addLast(System.currentTimeMillis());
    }

    private String fetch(String url) throws Exception {
        rateLimit();
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) throw new IOException("HTTP " + resp.statusCode());
        String body = resp.body();
        if (body.contains("\"Note\"") || body.contains("rate limit")) throw new RateLimitException();
        if (body.contains("\"Error Message\"")) throw new IOException("API error: " + new JSONObject(body).getString("Error Message"));
        return body;
    }

    private String buildUrl(String... params) {
        StringBuilder sb = new StringBuilder(BASE).append("?apikey=")
            .append(URLEncoder.encode(apiKey(), StandardCharsets.UTF_8));
        for (int i = 0; i < params.length - 1; i += 2) {
            sb.append("&").append(params[i]).append("=")
              .append(URLEncoder.encode(params[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    // ─── Symbol Search ────────────────────────────────────────────────────────

    public List<Map<String, String>> searchSymbol(String keywords) {
        List<Map<String, String>> results = new ArrayList<>();
        if (keywords == null || keywords.isBlank()) return results;
        try {
            String body = fetch(buildUrl("function", "SYMBOL_SEARCH", "keywords", keywords));
            JSONArray matches = new JSONObject(body).optJSONArray("bestMatches");
            if (matches == null) return results;
            for (int i = 0; i < matches.length(); i++) {
                JSONObject m = matches.getJSONObject(i);
                Map<String, String> item = new LinkedHashMap<>();
                item.put("symbol", m.optString("1. symbol"));
                item.put("name",   m.optString("2. name"));
                item.put("type",   m.optString("3. type"));
                item.put("region", m.optString("4. region"));
                results.add(item);
            }
        } catch (RateLimitException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Symbol search failed: " + e.getMessage());
        }
        return results;
    }

    // ─── Quote ────────────────────────────────────────────────────────────────

    public Quote getQuote(String symbol) {
        symbol = symbol.toUpperCase();

        // Return fresh in-memory cache if within TTL
        if (quoteCache.containsKey(symbol)) {
            long ts = quoteTsMap.getOrDefault(symbol, new long[]{0})[0];
            if (System.currentTimeMillis() - ts < CACHE_TTL_MS) {
                Quote q = quoteCache.get(symbol);
                q.setFromCache(true);
                return q;
            }
        }

        try {
            String body = fetch(buildUrl("function", "GLOBAL_QUOTE", "symbol", symbol));
            JSONObject gq = new JSONObject(body).optJSONObject("Global Quote");
            if (gq == null || gq.optString("05. price").isEmpty()) {
                return cachedOrNull(symbol, true);
            }
            Quote q = new Quote();
            q.setSymbol(gq.optString("01. symbol", symbol));
            q.setPrice(parseDouble(gq.optString("05. price")));
            q.setChange(parseDouble(gq.optString("09. change")));
            q.setChangePct(parseDouble(gq.optString("10. change percent").replace("%", "")));
            q.setVolume(parseLong(gq.optString("06. volume")));
            q.setLatestDay(gq.optString("07. latest trading day"));
            quoteCache.put(symbol, q);
            quoteTsMap.put(symbol, new long[]{System.currentTimeMillis()});
            return q;
        } catch (RateLimitException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Quote failed for " + symbol + ": " + e.getMessage());
            return cachedOrNull(symbol, true);
        }
    }

    private Quote cachedOrNull(String symbol, boolean stale) {
        Quote cached = quoteCache.get(symbol);
        if (cached != null) { cached.setFromCache(true); cached.setStale(stale); }
        return cached;
    }

    // ─── Daily History ────────────────────────────────────────────────────────

    public List<HistoricalDay> getDailyHistory(String symbol, boolean full) {
        symbol = symbol.toUpperCase();
        String outputsize = full ? "full" : "compact";
        long ttl = full ? HIST_FULL_TTL : HIST_CACHE_TTL;

        // File cache
        List<HistoricalDay> cached = storage.getCachedHistorical(symbol, outputsize, ttl);
        if (cached != null) return cached;

        // Offline: return stale if any
        List<HistoricalDay> stale = storage.getCachedHistorical(symbol, outputsize, Long.MAX_VALUE);

        try {
            String body = fetch(buildUrl("function", "TIME_SERIES_DAILY", "symbol", symbol, "outputsize", outputsize));
            JSONObject series = new JSONObject(body).optJSONObject("Time Series (Daily)");
            if (series == null) return stale;
            List<HistoricalDay> list = new ArrayList<>();
            for (String date : series.keySet()) {
                JSONObject d = series.getJSONObject(date);
                list.add(new HistoricalDay(date,
                    parseDouble(d.optString("1. open")),
                    parseDouble(d.optString("2. high")),
                    parseDouble(d.optString("3. low")),
                    parseDouble(d.optString("4. close")),
                    parseLong(d.optString("5. volume"))
                ));
            }
            list.sort(Comparator.comparing(HistoricalDay::getDate));
            storage.cacheHistorical(symbol, outputsize, list);
            return list;
        } catch (RateLimitException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("History failed for " + symbol + ": " + e.getMessage());
            return stale;
        }
    }

    // ─── Company Overview (sector) ───────────────────────────────────────────

    public Map<String, String> getOverview(String symbol) {
        try {
            String body = fetch(buildUrl("function", "OVERVIEW", "symbol", symbol));
            JSONObject obj = new JSONObject(body);
            if (!obj.has("Symbol")) return Map.of();
            Map<String, String> result = new LinkedHashMap<>();
            result.put("name",     obj.optString("Name"));
            result.put("sector",   obj.optString("Sector", "Other"));
            result.put("industry", obj.optString("Industry"));
            return result;
        } catch (Exception e) {
            return Map.of();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0; }
    }

    private long parseLong(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0; }
    }

    public static class RateLimitException extends RuntimeException {
        public RateLimitException() { super("API rate limit reached"); }
    }
}
