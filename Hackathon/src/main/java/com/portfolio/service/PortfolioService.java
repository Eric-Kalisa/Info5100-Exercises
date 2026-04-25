package com.portfolio.service;

import com.portfolio.model.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class PortfolioService {

    public static final String[] SECTORS = {
        "Technology", "Healthcare", "Financials", "Consumer Discretionary",
        "Consumer Staples", "Energy", "Utilities", "Materials",
        "Real Estate", "Communication Services", "Industrials", "Other"
    };

    private final StorageService storage;
    private final AlphaVantageService api;
    private final Map<String, Quote> liveQuotes = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> refreshTask;

    public PortfolioService(StorageService storage, AlphaVantageService api) {
        this.storage   = storage;
        this.api       = api;
        this.scheduler = Executors.newScheduledThreadPool(1, r -> {
            Thread t = new Thread(r, "refresh-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    // ─── Holdings CRUD ────────────────────────────────────────────────────────

    public List<Holding> getHoldings() {
        return storage.loadHoldings();
    }

    public Holding addHolding(Holding h) {
        h.setId(UUID.randomUUID().toString().substring(0, 8));
        h.setTicker(h.getTicker().toUpperCase());
        List<Holding> list = getHoldings();
        list.add(h);
        storage.saveHoldings(list);
        return h;
    }

    public void updateHolding(Holding updated) {
        List<Holding> list = getHoldings();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(updated.getId())) {
                list.set(i, updated);
                break;
            }
        }
        storage.saveHoldings(list);
    }

    public void deleteHolding(String id) {
        List<Holding> list = getHoldings().stream()
            .filter(h -> !h.getId().equals(id))
            .collect(Collectors.toList());
        storage.saveHoldings(list);
    }

    // ─── Watchlist CRUD ───────────────────────────────────────────────────────

    public List<WatchlistItem> getWatchlist() {
        return storage.loadWatchlist();
    }

    public WatchlistItem addWatchlistItem(WatchlistItem item) {
        item.setId(UUID.randomUUID().toString().substring(0, 8));
        item.setTicker(item.getTicker().toUpperCase());
        List<WatchlistItem> list = getWatchlist();
        list.add(item);
        storage.saveWatchlist(list);
        return item;
    }

    public void updateWatchlistItem(WatchlistItem updated) {
        List<WatchlistItem> list = getWatchlist();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(updated.getId())) { list.set(i, updated); break; }
        }
        storage.saveWatchlist(list);
    }

    public void deleteWatchlistItem(String id) {
        storage.saveWatchlist(getWatchlist().stream()
            .filter(w -> !w.getId().equals(id))
            .collect(Collectors.toList()));
    }

    // ─── Quote management ─────────────────────────────────────────────────────

    public void setQuote(String ticker, Quote q) {
        liveQuotes.put(ticker.toUpperCase(), q);
    }

    public Quote getQuote(String ticker) {
        return liveQuotes.get(ticker.toUpperCase());
    }

    public Map<String, Quote> getAllQuotes() {
        return Collections.unmodifiableMap(liveQuotes);
    }

    /**
     * Fetches quotes for all holdings + watchlist + SPY on a background thread.
     * Calls onDone on the calling thread when complete.
     */
    public void refreshAllQuotes(Runnable onDone, java.util.function.Consumer<String> onError) {
        CompletableFuture.runAsync(() -> {
            Set<String> tickers = new LinkedHashSet<>();
            getHoldings().forEach(h -> tickers.add(h.getTicker()));
            getWatchlist().forEach(w -> tickers.add(w.getTicker()));
            tickers.add("SPY");

            for (String ticker : tickers) {
                try {
                    Quote q = api.getQuote(ticker);
                    if (q != null) liveQuotes.put(ticker, q);
                } catch (AlphaVantageService.RateLimitException e) {
                    onError.accept("API rate limit reached — showing cached prices");
                    break;
                } catch (Exception e) {
                    System.err.println("Quote error for " + ticker + ": " + e.getMessage());
                }
            }
            onDone.run();
        });
    }

    // ─── Calculations ─────────────────────────────────────────────────────────

    public record HoldingRow(Holding holding, double currentPrice, double currentValue,
                             double costBasis, double gainLoss, double gainLossPct,
                             double dayChange, double dayChangePct, boolean priceAvail) {}

    public HoldingRow calcHolding(Holding h) {
        Quote q = liveQuotes.get(h.getTicker());
        boolean avail = q != null;
        double price   = avail ? q.getPrice()  : h.getPurchasePrice();
        double value   = h.getShares() * price;
        double cost    = h.getCostBasis();
        double gl      = value - cost;
        double glPct   = cost != 0 ? (gl / cost) * 100 : 0;
        double dayChg  = avail ? h.getShares() * q.getChange()    : 0;
        double dayPct  = avail ? q.getChangePct() : 0;
        return new HoldingRow(h, price, value, cost, gl, glPct, dayChg, dayPct, avail);
    }

    public List<HoldingRow> calcAll() {
        return getHoldings().stream().map(this::calcHolding).collect(Collectors.toList());
    }

    public record Summary(double totalValue, double totalCost, double gainLoss,
                          double gainLossPct, double dayChange, int count) {}

    public Summary summary() {
        List<HoldingRow> rows = calcAll();
        double val  = rows.stream().mapToDouble(r -> r.currentValue()).sum();
        double cost = rows.stream().mapToDouble(r -> r.costBasis()).sum();
        double gl   = val - cost;
        double glp  = cost != 0 ? (gl / cost) * 100 : 0;
        double day  = rows.stream().mapToDouble(r -> r.dayChange()).sum();
        return new Summary(val, cost, gl, glp, day, rows.size());
    }

    public record SectorSlice(String sector, double value, double pct) {}

    public List<SectorSlice> sectorAllocation() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (HoldingRow r : calcAll()) {
            map.merge(r.holding().getSector(), r.currentValue(), Double::sum);
        }
        double total = map.values().stream().mapToDouble(Double::doubleValue).sum();
        return map.entrySet().stream()
            .map(e -> new SectorSlice(e.getKey(), e.getValue(), total > 0 ? e.getValue() / total * 100 : 0))
            .sorted(Comparator.comparingDouble(SectorSlice::value).reversed())
            .collect(Collectors.toList());
    }

    // ─── Analytics ────────────────────────────────────────────────────────────

    public Double portfolioCAGR() {
        Summary s = summary();
        if (s.count() == 0 || s.totalCost() == 0) return null;
        List<Holding> holdings = getHoldings();
        LocalDate earliest = holdings.stream()
            .map(Holding::getPurchaseDate)
            .min(Comparator.naturalOrder()).orElse(null);
        if (earliest == null) return null;
        double years = ChronoUnit.DAYS.between(earliest, LocalDate.now()) / 365.25;
        if (years < 0.01) return null;
        return (Math.pow(s.totalValue() / s.totalCost(), 1.0 / years) - 1) * 100;
    }

    /** Annualized volatility (%) from a sorted list of close prices. */
    public Double annualizedVolatility(List<Double> closes) {
        if (closes == null || closes.size() < 2) return null;
        List<Double> logRet = new ArrayList<>();
        for (int i = 1; i < closes.size(); i++) {
            if (closes.get(i - 1) > 0) logRet.add(Math.log(closes.get(i) / closes.get(i - 1)));
        }
        if (logRet.isEmpty()) return null;
        double mean = logRet.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = logRet.stream().mapToDouble(r -> Math.pow(r - mean, 2)).average().orElse(0);
        return Math.sqrt(variance) * Math.sqrt(252) * 100;
    }

    /** Build portfolio index series (normalized to 100 at startDate). */
    public List<double[]> buildPortfolioHistory(List<Holding> holdings,
                                                Map<String, List<HistoricalDay>> histMap,
                                                String startDate) {
        // Collect all dates
        TreeSet<String> dates = new TreeSet<>();
        histMap.values().forEach(h -> { if (h != null) h.forEach(d -> dates.add(d.getDate())); });

        List<double[]> result = new ArrayList<>();
        double baseValue = -1;

        for (String date : dates) {
            if (date.compareTo(startDate) < 0) continue;
            double value = 0;
            boolean hasAny = false;
            for (Holding h : holdings) {
                if (h.getPurchaseDate().toString().compareTo(date) > 0) continue;
                List<HistoricalDay> hist = histMap.get(h.getTicker());
                if (hist == null) continue;
                // Find price on or before this date
                HistoricalDay day = null;
                for (int i = hist.size() - 1; i >= 0; i--) {
                    if (hist.get(i).getDate().compareTo(date) <= 0) { day = hist.get(i); break; }
                }
                if (day == null) continue;
                value += h.getShares() * day.getClose();
                hasAny = true;
            }
            if (!hasAny) continue;
            if (baseValue < 0) baseValue = value;
            result.add(new double[]{ 0, baseValue > 0 ? (value / baseValue) * 100 : 100, Double.parseDouble(date.replace("-", "")) });
            // Store date as a parallel list index; we'll pair it with dates list later
            result.get(result.size() - 1)[0] = result.size() - 1; // index placeholder
            // Replace [0] with a string date by using a different structure
        }
        return result;
    }

    // Simpler: return parallel lists of (date, indexedValue)
    public record HistorySeries(List<String> dates, List<Double> values) {}

    public HistorySeries buildPortfolioIndexSeries(List<Holding> holdings,
                                                   Map<String, List<HistoricalDay>> histMap) {
        TreeSet<String> allDates = new TreeSet<>();
        histMap.values().forEach(h -> { if (h != null) h.forEach(d -> allDates.add(d.getDate())); });

        List<String> dates  = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        double baseValue = -1;

        for (String date : allDates) {
            double value = 0;
            boolean hasAny = false;
            for (Holding h : holdings) {
                if (h.getPurchaseDate().toString().compareTo(date) > 0) continue;
                List<HistoricalDay> hist = histMap.get(h.getTicker());
                if (hist == null) continue;
                HistoricalDay day = null;
                for (int i = hist.size() - 1; i >= 0; i--) {
                    if (hist.get(i).getDate().compareTo(date) <= 0) { day = hist.get(i); break; }
                }
                if (day == null) continue;
                value += h.getShares() * day.getClose();
                hasAny = true;
            }
            if (!hasAny) continue;
            if (baseValue < 0) baseValue = value;
            dates.add(date);
            values.add(baseValue > 0 ? (value / baseValue) * 100 : 100);
        }
        return new HistorySeries(dates, values);
    }

    /** Normalize a price series to 100 at the first point. */
    public static HistorySeries normalize(List<HistoricalDay> history) {
        if (history == null || history.isEmpty()) return new HistorySeries(List.of(), List.of());
        double base = history.get(0).getClose();
        List<String> dates = new ArrayList<>();
        List<Double> vals  = new ArrayList<>();
        for (HistoricalDay d : history) {
            dates.add(d.getDate());
            vals.add(base > 0 ? (d.getClose() / base) * 100 : 100);
        }
        return new HistorySeries(dates, vals);
    }

    // ─── Auto-refresh ─────────────────────────────────────────────────────────

    public void scheduleAutoRefresh(int intervalSeconds, Runnable onTick) {
        if (refreshTask != null) { refreshTask.cancel(false); refreshTask = null; }
        if (intervalSeconds > 0) {
            refreshTask = scheduler.scheduleAtFixedRate(onTick,
                intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
        }
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    // ─── Watchlist alerts ─────────────────────────────────────────────────────

    public record Alert(String ticker, String type, double price, double threshold) {}

    public List<Alert> checkAlerts() {
        List<Alert> alerts = new ArrayList<>();
        for (WatchlistItem item : getWatchlist()) {
            Quote q = liveQuotes.get(item.getTicker());
            if (q == null) continue;
            if (item.getAlertLow()  != null && q.getPrice() <= item.getAlertLow())
                alerts.add(new Alert(item.getTicker(), "LOW",  q.getPrice(), item.getAlertLow()));
            if (item.getAlertHigh() != null && q.getPrice() >= item.getAlertHigh())
                alerts.add(new Alert(item.getTicker(), "HIGH", q.getPrice(), item.getAlertHigh()));
        }
        return alerts;
    }
}
