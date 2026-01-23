package com.crypto.bot.telegram;

import com.crypto.bot.model.*;
import com.crypto.bot.engine.PnLEngine;
import com.crypto.bot.settings.SortSettings;

import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class TelegramReporter {

    private final Portfolio pf;
    private final Map<String, Double> lastPrices;
    private final ZoneId zone;

    public TelegramReporter(Portfolio pf,
                            Map<String, Double> lastPrices,
                            ZoneId zone) {

        this.pf = pf;
        this.lastPrices = lastPrices;
        this.zone = zone;
    }

    public String buildMsg() {

        var open = new ArrayList<>(pf.open.values());

        StringBuilder sb = new StringBuilder();

        String ts = LocalDateTime.now(zone)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        sb.append("[").append(ts).append("]\n\n");

        if (open.isEmpty()) {
            sb.append("Nessuna posizione aperta\n\n");
            appendPortfolio(sb);
            return sb.toString();
        }

        sortOpen(open);

        sb.append("Open:\n");

        for (var p : open) {
            Double lp = lastPrices.get(p.symbol);
            if (lp == null) continue;

            double invest = p.qty * p.entryPrice;
            double dUSD = PnLEngine.deltaUSD(p, lp);
            double dPct = PnLEngine.deltaPct(p, lp);

            sb.append(p.symbol).append(" | Inv ")
              .append(TelegramFormatter.fmtUSDi(invest))
              .append(" | ")
              .append(TelegramFormatter.fmtDeltaUSD(dUSD))
              .append(" | ")
              .append(TelegramFormatter.fmtDeltaPct(dPct))
              .append("\n");
        }

        sb.append("\n");
        appendPortfolio(sb);

        return sb.toString();
    }

    private void appendPortfolio(StringBuilder sb) {

        double unreal = pf.unrealizedUSD(lastPrices);
        double equity = pf.cashUSD + unreal + pf.realizedUSD;

        int closedCount = pf.closed.size();

        sb.append("Portfolio:\n");
        sb.append("Equity: ").append(TelegramFormatter.fmtUSD(equity)).append("\n");
        sb.append("Cash: ").append(TelegramFormatter.fmtUSD(pf.cashUSD)).append("\n");

        double pnlTodayPct = 0;
        if (pf.initialCash > 0) {
            pnlTodayPct = (equity - pf.initialCash) / pf.initialCash * 100.0;
        }
        sb.append("PnL Today: ").append(TelegramFormatter.fmtDeltaPct(pnlTodayPct)).append("\n");

        sb.append("Closed Today: ").append(closedCount).append(" trades");
    }

    private void sortOpen(List<Position> open) {

        switch (SortSettings.TELEGRAM_SORT) {

            case 1:
                open.sort(Comparator.comparing(p -> p.symbol));
                return;

            case 2:
                open.sort((a, b) -> Double.compare(
                        PnLEngine.deltaPct(b, lastPrices.get(b.symbol)),
                        PnLEngine.deltaPct(a, lastPrices.get(a.symbol))
                ));
                return;

            case 3:
                open.sort((a, b) -> Double.compare(
                        PnLEngine.deltaUSD(b, lastPrices.get(b.symbol)),
                        PnLEngine.deltaUSD(a, lastPrices.get(a.symbol))
                ));
                return;

            case 4:
                open.sort((a, b) -> Double.compare(
                        b.qty * b.entryPrice,
                        a.qty * a.entryPrice
                ));
                return;

            case 5:
            default:
                // no sort
                return;
        }
    }
}
