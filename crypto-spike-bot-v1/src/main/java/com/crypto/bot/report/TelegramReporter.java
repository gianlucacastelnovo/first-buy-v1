package com.crypto.bot.report;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;

import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.telegram.TelegramClient;

public class TelegramReporter {

    private final TelegramClient telegram;

    public TelegramReporter(TelegramClient telegram) {
        this.telegram = telegram;
    }
    public void sendBuy(Position p, SpikeEntry se) {
        String msg = String.format(
            "🟢 *BUY* %s\n" +
            "Qty: `%.6f`\n" +
            "Price: `%.4f`\n" +
            "Spike: `%.2f`x\n" +
            "Δ: `%.2f%%`\n" +
            "Vol: `%.0f USDC`\n" +
            "Time: `%tT`",
            p.symbol, p.qty, p.entryPrice,
            se.spikeCount, se.deltaPct, se.volUSD, p.entryTime
        );
        telegram.sendMarkdown(msg);
    }
    public void sendClose(TradeClosed c, double deltaPct) {
        String icon = c.reason.equals("TP") ? "🟣 TP" : "🔴 SL";
        String msg = String.format(
            "%s %s\n" +
            "Δ: `%.2f%%`\n" +
            "PnL: `%.2f USDC`\n" +
            "Qty: `%.6f`\n" +
            "Entry: `%.4f`\n" +
            "Exit:  `%.4f`\n" +
            "Time: `%tT`",
            icon, c.symbol, deltaPct, c.pnl, c.qty, c.entryPrice, c.exitPrice, c.timestamp
        );
        telegram.sendMarkdown(msg);
    }
    public void sendSnapshot(PortfolioSnapshot snap) {
        if (telegram == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("📊 *Portfolio Snapshot*\n\n");

        sb.append("Equity: ").append(fmtUsd(snap.equity)).append("\n");
        sb.append("Cash: ").append(fmtUsd(snap.cash)).append("\n");
        sb.append("Unrealized: ").append(fmtDeltaUsd(snap.unrealized)).append("\n");
        sb.append("Exposure: ").append(fmtPct(snap.exposurePct)).append("\n");

        sb.append("\n⏱ ").append(fmtTs(snap.timestamp)).append("\n");

        if (!snap.hasOpen()) {
            sb.append("\n_No open positions_");
               //telegram.sendMarkdown(sb.toString());
            return;
        }

        sb.append("\n*Open Positions:*\n");
        for (Position p : snap.open.values()) {
            double pnl = p.unrealizedPnl();
            double pnlPct = p.unrealizedPnlPct();

            sb.append("• ").append(p.symbol.toUpperCase())
              .append("  ").append(fmtQty(p.qty))
              .append(" @ ").append(fmt(p.entryPrice))
              .append("  Δ ").append(fmtPct(pnlPct))
              .append(" (").append(fmtDeltaUsd(pnl)).append(")\n");
        }

        telegram.sendMarkdown(sb.toString());
    }

    public void sendDailyRecap(PortfolioSnapshot snap) {
        if (telegram == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("📆 *Daily Recap*\n\n");

        sb.append("Equity: ").append(fmtUsd(snap.equity)).append("\n");
        sb.append("Cash: ").append(fmtUsd(snap.cash)).append("\n");
        sb.append("Unrealized: ").append(fmtDeltaUsd(snap.unrealized)).append("\n");
        sb.append("Exposure: ").append(fmtPct(snap.exposurePct)).append("\n");

        sb.append("\n⏱ ").append(fmtTs(snap.timestamp)).append("\n");

        if (!snap.hasOpen()) {
            sb.append("\n_No open positions_");
        } else {
            sb.append("\n*Open Positions End of Day:*\n");
            for (Position p : snap.open.values()) {
                double pnl = p.unrealizedPnl();
                double pnlPct = p.unrealizedPnlPct();

                sb.append("• ").append(p.symbol.toUpperCase())
                  .append("  ").append(fmtQty(p.qty))
                  .append(" @ ").append(fmt(p.entryPrice))
                  .append("  Δ ").append(fmtPct(pnlPct))
                  .append(" (").append(fmtDeltaUsd(pnl)).append(")\n");
            }
        }

        telegram.sendMarkdown(sb.toString());
    }

    // ========= formatting ========

    private String fmt(double v) {
        return String.format(Locale.US, "%.4f", v);
    }

    private String fmtUsd(double v) {
        return "$" + String.format(Locale.US, "%.2f", v);
    }

    private String fmtDeltaUsd(double v) {
        return (v >= 0 ? "🟢 +" : "🔴 ") + fmtUsd(Math.abs(v));
    }

    private String fmtPct(double v) {
        return String.format(Locale.US, "%.2f%%", v);
    }

    private String fmtQty(double q) {
        if (q >= 100) return String.format(Locale.US, "%.0f", q);
        if (q >= 1)   return String.format(Locale.US, "%.3f", q);
        return String.format(Locale.US, "%.6f", q);
    }

    private String fmtTs(long ts) {
        return Instant.ofEpochMilli(ts)
                .atZone(ZoneOffset.UTC)
                .toString();
    }
}