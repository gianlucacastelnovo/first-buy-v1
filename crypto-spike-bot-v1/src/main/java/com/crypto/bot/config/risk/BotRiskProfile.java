package com.crypto.bot.config.risk;

public enum BotRiskProfile {

    /*
     * BOT PRUDENTE
     *
     * Strategia orientata alla stabilità e al controllo del rischio.
     * La performance (W1) guida la valutazione, mentre exposure (W2) e cash (W3)
     * hanno un impatto secondario.
     *
     * Valori:
     *   W1 = 0.60   // performance guida
     *   W2 = 0.25   // exposure moderato
     *   W3 = 0.15   // cash poco rilevante
     *
     * Comportamento atteso:
     *   - evita sovra-esposizioni
     *   - drawdown contenuti
     *   - approccio più conservativo
     */
    PRUDENTE(0.60, 0.25, 0.15),

    /*
     * BOT AGGRESSIVO
     *
     * Strategia orientata a massimizzare l'uso del capitale.
     * L'exposure (W2) ha il peso principale, mentre performance (W1)
     * e cash (W3) hanno ruolo marginale.
     *
     * Valori:
     *   W1 = 0.25   // pnl meno importante
     *   W2 = 0.60   // exposure guida (massima allocazione)
     *   W3 = 0.15   // cash poco rilevante
     *
     * Comportamento atteso:
     *   - tende a rimanere full-invested
     *   - drawdown più profondi ma potenziale rendimento maggiore
     *   - adatto a trend forti o leve moderate
     */
    AGGRESSIVO(0.25, 0.60, 0.15),

    /*
     * BOT DIFENSIVO
     *
     * Strategia focalizzata sulla protezione del capitale e liquidità.
     * Il cash (W3) ha peso dominante, mentre performance (W1) ed exposure (W2)
     * hanno funzione secondaria.
     *
     * Valori:
     *   W1 = 0.15   // pnl poco rilevante
     *   W2 = 0.25   // exposure moderato
     *   W3 = 0.60   // cash guida (massima flessibilità)
     *
     * Comportamento atteso:
     *   - preferisce ridurre o evitare drawdown
     *   - mantiene optionalità per hedging e ribilanciamenti
     *   - rendimento più basso ma rischio operativo ridotto
     */
    DIFENSIVO(0.15, 0.25, 0.60),

    /*
     * BOT TREND
     *
     * Strategia orientata alla performance e al momentum.
     * La performance (W1) ha peso dominante, mentre exposure (W2)
     * e cash (W3) restano complementari.
     *
     * Valori:
     *   W1 = 0.70   // pnl guida (trend/momentum)
     *   W2 = 0.20   // exposure secondario
     *   W3 = 0.10   // cash poco rilevante
     *
     * Comportamento atteso:
     *   - cavalca trend e breakout
     *   - ignora drawdown temporanei
     *   - ottimizzato per mercati direzionali
     */
    TREND(0.70, 0.20, 0.10);

    public final double W1; // performance (pnl)
    public final double W2; // exposure (uso capitale)
    public final double W3; // cash (liquidità)

    BotRiskProfile(double W1, double W2, double W3) {
        this.W1 = W1;
        this.W2 = W2;
        this.W3 = W3;
    }
}