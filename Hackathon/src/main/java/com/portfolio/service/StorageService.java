package com.portfolio.service;

import com.portfolio.model.Holding;
import com.portfolio.model.HistoricalDay;
import com.portfolio.model.WatchlistItem;
import org.json.*;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class StorageService {

    private final Path dataDir;
    private final Path holdingsFile;
    private final Path watchlistFile;
    private final Path settingsFile;
    private final Path cacheDir;

    public StorageService() throws IOException {
        dataDir = Paths.get(System.getProperty("user.home"), ".portfolio-manager");
        holdingsFile = dataDir.resolve("holdings.json");
        watchlistFile = dataDir.resolve("watchlist.json");
        settingsFile  = dataDir.resolve("settings.json");
        cacheDir      = dataDir.resolve("cache");
        Files.createDirectories(dataDir);
        Files.createDirectories(cacheDir);
    }

    // ─── Settings ─────────────────────────────────────────────────────────────

    public String getSetting(String key, String defaultValue) {
        JSONObject obj = readJsonObject(settingsFile);
        return obj.optString(key, defaultValue);
    }

    public void setSetting(String key, String value) {
        JSONObject obj = readJsonObject(settingsFile);
        obj.put(key, value);
        writeFile(settingsFile, obj.toString(2));
    }

    // ─── Holdings ─────────────────────────────────────────────────────────────

    public List<Holding> loadHoldings() {
        JSONArray arr = readJsonArray(holdingsFile);
        List<Holding> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            list.add(holdingFromJson(arr.getJSONObject(i)));
        }
        return list;
    }

    public void saveHoldings(List<Holding> holdings) {
        JSONArray arr = new JSONArray();
        for (Holding h : holdings) arr.put(holdingToJson(h));
        writeFile(holdingsFile, arr.toString(2));
    }

    private Holding holdingFromJson(JSONObject o) {
        return new Holding(
            o.getString("id"),
            o.getString("ticker"),
            o.optString("name", o.getString("ticker")),
            o.getDouble("shares"),
            o.getDouble("purchasePrice"),
            LocalDate.parse(o.getString("purchaseDate")),
            o.optString("sector", "Other"),
            o.optString("notes", "")
        );
    }

    private JSONObject holdingToJson(Holding h) {
        JSONObject o = new JSONObject();
        o.put("id", h.getId());
        o.put("ticker", h.getTicker());
        o.put("name", h.getName());
        o.put("shares", h.getShares());
        o.put("purchasePrice", h.getPurchasePrice());
        o.put("purchaseDate", h.getPurchaseDate().toString());
        o.put("sector", h.getSector());
        o.put("notes", h.getNotes());
        return o;
    }

    // ─── Watchlist ────────────────────────────────────────────────────────────

    public List<WatchlistItem> loadWatchlist() {
        JSONArray arr = readJsonArray(watchlistFile);
        List<WatchlistItem> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            list.add(new WatchlistItem(
                o.getString("id"),
                o.getString("ticker"),
                o.optString("name", o.getString("ticker")),
                o.isNull("alertLow") ? null : o.getDouble("alertLow"),
                o.isNull("alertHigh") ? null : o.getDouble("alertHigh"),
                o.optString("notes", "")
            ));
        }
        return list;
    }

    public void saveWatchlist(List<WatchlistItem> items) {
        JSONArray arr = new JSONArray();
        for (WatchlistItem w : items) {
            JSONObject o = new JSONObject();
            o.put("id", w.getId());
            o.put("ticker", w.getTicker());
            o.put("name", w.getName());
            if (w.getAlertLow() != null) o.put("alertLow", w.getAlertLow()); else o.put("alertLow", JSONObject.NULL);
            if (w.getAlertHigh() != null) o.put("alertHigh", w.getAlertHigh()); else o.put("alertHigh", JSONObject.NULL);
            o.put("notes", w.getNotes());
            arr.put(o);
        }
        writeFile(watchlistFile, arr.toString(2));
    }

    // ─── Cache ────────────────────────────────────────────────────────────────

    public void cacheHistorical(String ticker, String outputsize, List<HistoricalDay> data) {
        JSONArray arr = new JSONArray();
        for (HistoricalDay d : data) {
            JSONObject o = new JSONObject();
            o.put("date", d.getDate());
            o.put("open", d.getOpen());
            o.put("high", d.getHigh());
            o.put("low", d.getLow());
            o.put("close", d.getClose());
            o.put("volume", d.getVolume());
            arr.put(o);
        }
        JSONObject wrapper = new JSONObject();
        wrapper.put("ts", System.currentTimeMillis());
        wrapper.put("data", arr);
        Path p = cacheDir.resolve(ticker.toUpperCase() + "_" + outputsize + ".json");
        writeFile(p, wrapper.toString());
    }

    public List<HistoricalDay> getCachedHistorical(String ticker, String outputsize, long maxAgeMs) {
        Path p = cacheDir.resolve(ticker.toUpperCase() + "_" + outputsize + ".json");
        if (!Files.exists(p)) return null;
        try {
            String content = Files.readString(p);
            JSONObject wrapper = new JSONObject(content);
            if (System.currentTimeMillis() - wrapper.getLong("ts") > maxAgeMs) return null;
            JSONArray arr = wrapper.getJSONArray("data");
            List<HistoricalDay> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new HistoricalDay(
                    o.getString("date"),
                    o.getDouble("open"), o.getDouble("high"),
                    o.getDouble("low"),  o.getDouble("close"),
                    o.getLong("volume")
                ));
            }
            return list;
        } catch (Exception e) {
            return null;
        }
    }

    public void clearCache() throws IOException {
        try (var stream = Files.list(cacheDir)) {
            stream.forEach(p -> { try { Files.delete(p); } catch (IOException ignored) {} });
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private JSONObject readJsonObject(Path path) {
        if (!Files.exists(path)) return new JSONObject();
        try { return new JSONObject(Files.readString(path)); }
        catch (Exception e) { return new JSONObject(); }
    }

    private JSONArray readJsonArray(Path path) {
        if (!Files.exists(path)) return new JSONArray();
        try { return new JSONArray(Files.readString(path)); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void writeFile(Path path, String content) {
        try { Files.writeString(path, content); }
        catch (IOException e) { System.err.println("Write failed: " + e.getMessage()); }
    }
}
