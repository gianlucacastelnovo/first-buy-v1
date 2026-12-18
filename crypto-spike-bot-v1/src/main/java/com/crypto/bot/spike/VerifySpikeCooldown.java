package com.crypto.bot.spike;

import com.crypto.bot.model.SpikeEntry;

/**
 * Verifica il comportamento del cooldown sugli spike.
 *
 * Coordinate:
 *  - STRICT     → cooldown rigido, nessuna eccezione
 *  - MOMENTUM   → spike forti (delta * fattore) bypassano cooldown
 *  - PRESSURE   → molta pressione bypassa cooldown
 *  - HYBRID     → delta forte OR pressione forte bypassano cooldown
 *
 * Questa classe NON cambia cluster, detection o TP/SL.
 * Si occupa SOLO di dire se uno spike può passare con cooldown attivo.
 */
public class VerifySpikeCooldown {

    public enum Mode {
        STRICT,
        MOMENTUM,
        PRESSURE,//3
        HYBRID,
        HYBRID_AND,
        HYBRID_OR,
        HYBRID_DELTA_SPIKE,
        HYBRID_DELTA_SPIKE_AND,
        RESET
    }

    private final Mode mode;
    private final long cooldownMs;
    private final double spikeThreshold;
    

    // Parametri momentum/pressure → si possono spostare in YAML se vuoi
    private  double deltaFactor = 1.5;   // spike sopra 1.5x threshold = momentum
    private final double pressureThreshold = 70.0; // 70% = pressione forte

	public VerifySpikeCooldown(Mode mode, long cooldownMs, double spikeThreshold, double deltaFactor) {

		this.mode = mode;
		this.cooldownMs = cooldownMs;
		this.spikeThreshold = spikeThreshold;
		this.deltaFactor = deltaFactor;
	}

    /**
     * Ritorna true se lo spike DEVE passare oltre cooldown.
     * Ritorna false se lo spike DEVE essere bloccato dal cooldown.
     */
    public boolean allow(SpikeEntry se, long now, Long cdUntil) {

        // Se cooldown non attivo → passa sempre
     if (cdUntil == null || now >= cdUntil) {
            return true;
        }

        // Cooldown attivo → applica strategia
        switch (mode) {
            case STRICT,RESET:
                return allowStrict();

            case MOMENTUM:
                return allowMomentum(se);

            case PRESSURE:
                return allowPressure(se);
                
            case  HYBRID_AND:
                return  allowHybridAnd(se);
                
            case  HYBRID_OR:
            	
                return  allowHybridOr(se);
                
            case  HYBRID_DELTA_SPIKE:
                return  allowHybriDeltaSpike(se);
                
            case  HYBRID_DELTA_SPIKE_AND:
                return  allowHybriDeltaSpikeAnd(se);
            case HYBRID:  allowHybrid(se);
            default:
                return allowHybrid(se);
        }
    }

    // ---- STRATEGIE ---------------------------------------------------

    private boolean allowStrict() {
        // cooldown rigido → blocca sempre
        return false;
    }

    private boolean allowMomentum(SpikeEntry se) {
        // bypass se spike *forte*
        boolean strongDelta = se.deltaPct >= spikeThreshold * deltaFactor;
        return strongDelta;
    }

    private boolean allowPressure(SpikeEntry se) {
        // bypass se pressione alta
        return se.pressure >= pressureThreshold;
    }

    private boolean allowHybrid(SpikeEntry se) {
        boolean strongDelta = se.deltaPct >= spikeThreshold ;
        boolean strongPressure = se.pressure >= pressureThreshold;
        // bypass se almeno uno dei due è forte
        return strongDelta || strongPressure;
    }
    
    private boolean allowHybridAnd(SpikeEntry se) {
        boolean strongDelta = se.deltaPct >= spikeThreshold ;
        boolean strongPressure = se.pressure >= pressureThreshold;
        // bypass se almeno uno dei due è forte
        return strongDelta && strongPressure;
    }
    private boolean allowHybridOr(SpikeEntry se) {
        boolean strongDelta = se.deltaPct >= spikeThreshold ;
        boolean strongPressure = se.pressure >= pressureThreshold;
        // bypass se almeno uno dei due è forte
        return strongDelta || strongPressure;
    }
    //INCREMENTALE
    private boolean allowHybriDeltaSpike(SpikeEntry se) {
    	double sc=se.spikeCount==0?1:se.spikeCount+1;
        boolean strongDelta = se.deltaPct >= spikeThreshold * deltaFactor*sc;//ES 0,56 > 0.2 * 1.5 * 2 -->NO (considero prec spikecount)
        //boolean strongPressure = se.pressure >= pressureThreshold;
        // bypass se almeno uno dei due è forte
        return strongDelta;// && strongPressure;
    }
    
    private boolean allowHybriDeltaSpikeAnd(SpikeEntry se) {
    	double sc=se.spikeCount==0?1:se.spikeCount+1;
        boolean strongDelta = se.deltaPct >= spikeThreshold * deltaFactor*sc;//ES 0,56 > 0.2 * 1.5 * 2 -->NO (considero prec spikecount)
        boolean strongPressure = se.pressure >= pressureThreshold;
        // bypass se almeno uno dei due è forte
        return strongDelta&& strongPressure;
    }
}