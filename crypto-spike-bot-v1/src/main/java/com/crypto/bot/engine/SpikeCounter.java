package com.crypto.bot.engine;

import com.crypto.bot.config.SpikeFilterConfig;
import com.crypto.bot.config.SpikeFilterEntry;
import com.crypto.bot.model.SpikeEntry;

import java.time.Instant;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public class SpikeCounter {

    public final Map<String, CounterState> states = new HashMap<>();
    private final SpikeFilterConfig cfg;

    public SpikeCounter(SpikeFilterConfig cfg) {
        this.cfg = cfg;
    }

    public synchronized double onSpike(SpikeEntry se) {

        SpikeFilterEntry rule = resolveRule(se.symbol);

        long now = Instant.now().toEpochMilli();
        long cooldownMs = parseDurationMs(rule.cooldown);

        CounterState st = states.computeIfAbsent(se.symbol, k -> new CounterState());

        
        //Intercetto DOWN
        if (se.deltaPct < 0 && se.pressure < rule.minPressure && se.volUSD > rule.minVolUsd) {//decremento solo sotto la sogli di pressione e con alti volumi e delta negativo
        	  // st.count = 0;
        	  st.count -= rule.increment;
        	  if(st.count<0) st.count=0;
        	  st.lastTs = now;
        	  return st.count;
        }
         // filtro: pressione
        if (rule.minPressure != null && se.pressure < rule.minPressure) {
            return st.count;
        }

        // filtro: volume USD
        if (rule.minVolUsd != null && se.volUSD < rule.minVolUsd) {
            return st.count;
        }
        
//        double retracePct = ((se.price - st.lastPrice) / st.lastPrice) * 100;
//        if (retracePct < (spikeThreshold / 2)) {
//            return st.count; // fake continuation
//        }


        if(st.lastTs<10000)st.lastTs=now ;
        long dt = now - st.lastTs;

        // sepassa colldown resetto gli psike
        if (dt > cooldownMs) {
            st.count = 0;
        }

        // spike valida → increment
        //if(se.dir.equals(Direction.BUY))
        	if(se.deltaPct > 0)
                 st.count += rule.increment;
        st.lastTs = now;

        return st.count;
    }
    
    public CounterState  getCounter(String symbol ){    	
    	return states.computeIfAbsent(symbol, k -> new CounterState());
    }
    
    public void   resetCounter(String symbol ){    	
    	 states.computeIfAbsent(symbol, k -> new CounterState()).count=0;
    }

    private SpikeFilterEntry resolveRule(String symbol) {
        if (cfg == null) return defaultEntry();

        if (cfg.symbolOverrides != null) {
            SpikeFilterEntry se = cfg.symbolOverrides.get(symbol);
            if (se != null) return se;
        }

        if (cfg.defaultRules != null)
            return cfg.defaultRules;

        return defaultEntry();
    }

    private SpikeFilterEntry defaultEntry() {
        SpikeFilterEntry e = new SpikeFilterEntry();
        e.cooldown = "10s";
        e.increment =1;
        return e;
    }

    private long parseDurationMs(String s) {
        if (s == null) return 0;
        if (s.endsWith("ms")) return Long.parseLong(s.replace("ms",""));
        if (s.endsWith("s")) return Long.parseLong(s.replace("s","")) * 1000;
        if (s.endsWith("m")) return Long.parseLong(s.replace("m","")) * 60000;
        return Long.parseLong(s); // fallback ms
    }


}