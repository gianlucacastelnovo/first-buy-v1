package com.crypto.bot.report;

import java.util.List;

import com.crypto.bot.model.CryptoSignal;
import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.model.Position;
import com.crypto.bot.model.SpikeEntry;
import com.crypto.bot.model.TradeClosed;
import com.crypto.bot.telegram.TelegramClient;
import com.crypto.bot.util.GenericNumberUtil;
import com.crypto.bot.util.telegram.TelegramFormat;

public class TelegramReporter {

    private final TelegramClient telegram;

    private final String simulationId;
    public TelegramReporter(TelegramClient telegram,String simulationId) {

        this. telegram=telegram;
        this.  simulationId= simulationId;
    }
    public void sendBuy(Position p, SpikeEntry se) {
        String msg = String.format(simulationId+
            "🟢 *BUY* %s\n" +
            "Qty: `%.6f`" +
            "Price: `%.4f`" +
            "Spike: `%st`x\n" +
            "Δ: `%.2f%%`\n" +
            "Vol: `%.0f USDC`\n" +
            "Time: `%tT`",
            p.symbol, p.qty, p.entryPrice,
           (int) se.spikeCount, se.deltaPct, se.volUSD, p.entryTime
        );
        telegram.send(msg);
    }
    public void sendClose(TradeClosed c, double deltaPct) {
        String icon = c.reason.equals("TP") ? "🟣 TP" : c.reason.equals("SL")?"🔴 SL":"🔴🔴SC";

        String msg = String.format(simulationId+
            "%s %s\n" +
            "Δ: `%.2f%%`" +
            "PnL: `%.2f USDC`\n" +
            "Qty: `%.6f`" +
            "Entry: `%.4f`\n" +
            "Exit:  `%.4f`" +
            "Time: `%tT`",
            icon, c.symbol, deltaPct, c.pnl, c.qty, c.entryPrice, c.exitPrice, c.timestamp
        );
        telegram.send(msg);
    }
    
    
    public void sendSnapshot(PortfolioSnapshot snap, int snapshotMode) {
        // di default assumiamo che snap sia già stato calcolato
        // se vuoi possiamo fare snap.calc() qui
        // ma lo decidiamo dopo a seconda del flusso

        switch (snapshotMode) {
            case 1:
                sendSnapshotMode1(snap);
                break;
            case 2:
                sendSnapshotMode2(snap);
                break;
//            case 3:
//                sendSnapshotMode3(snap);
//                break;
//            case 4:
//                sendSnapshotMode4(snap);
//                break;
//            default:
//                sendSnapshotMode5(snap);
//                break;
        }
    }
    
    
    public void sendSnapshotMode1(PortfolioSnapshot snap) {
        if (telegram == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("📊 ").append(snap.simulationId).append("\n\n");

        sb.append("Equity: ").append(GenericNumberUtil.fmtUsd(snap.equity)).append("\n");
        sb.append("Cash: ").append(GenericNumberUtil.fmtUsd(snap.cash)).append("\n");
        sb.append("Unrealized: ").append(GenericNumberUtil.fmtDeltaUsd(snap.unrealized)).append("\n");
        sb.append("Exposure: ").append(GenericNumberUtil.fmtPct(snap.exposurePct)).append("\n");

        // timestamp
        sb.append("\n⏱ ").append(TelegramFormat.fmtTimestamp(snap.timestamp)).append("\n");

        // OPEN POSITIONS
        if (snap.open == null || snap.open.isEmpty()) {
            sb.append("\n_No open positions_");
            telegram.send(sb.toString());
            return;
        }

        sb.append("\nOpen Positions:\n");
        for (Position p : snap.open.values()) {
            double invested    = p.qty * p.entryPrice;
            double theoretical = p.qty * p.currentPrice;
            double pnlPct      = (theoretical / invested - 1.0) * 100.0;

            String line = TelegramFormat.fmtOpenPositionLine(
                    p.symbol,
                    p.qty,
                    p.entryPrice,
                    p.currentPrice
            );

            sb.append(line).append("\n");
        }

        telegram.send(sb.toString());
    }
    
    public void sendSnapshotMode2(PortfolioSnapshot snap) {
        if (telegram == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("📊 ").append(snap.simulationId).append("\n\n");

        sb.append("Initial: ").append(GenericNumberUtil.fmtUsd(snap.initialCapital)).append("\n");
        sb.append("Cash: ").append(GenericNumberUtil.fmtUsd(snap.cash)).append("\n");
        sb.append("Unrealized: ").append(GenericNumberUtil.fmtDeltaUsd(snap.unrealized)).append("\n");
        sb.append("Total: ").append(GenericNumberUtil.fmtUsd(snap.totalCapital)).append("\n");

        sb.append("PnL: ")
          .append(GenericNumberUtil.fmtDeltaUsd(snap.pnlAbsolute))
          .append("  (")
          .append(GenericNumberUtil.fmtDeltaPct(snap.pnlPercentage))
          .append(")\n");

        // === RISK ===
        sb.append("Risk: ")
          .append(TelegramFormat.fmtRiskHeat(snap.riskScore))
          .append(" ")
          .append(String.format("%+d", snap.riskScore))
          .append("\n");

        // === OPEN POSITIONS ===
        if (snap.open == null || snap.open.isEmpty()) {
            sb.append("\n_No open positions_\n");return;
        } else {
            sb.append("\nOpen:\n");
            for (Position p : snap.open.values()) {
                sb.append(TelegramFormat.fmtOpenPositionLine(
                        p.symbol,
                        p.qty,
                        p.entryPrice,
                        p.currentPrice
                )).append("\n");
            }
        }

        // timestamp
        sb.append("\n⏱ ")
          .append(TelegramFormat.fmtTimestamp(snap.timestamp))
          .append("\n");

        telegram.send(sb.toString());
    }
	public void sendCryptoSignals(List<CryptoSignal> signals) {
		// TODO Auto-generated method stub
		
	}



}