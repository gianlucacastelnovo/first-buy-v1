package com.crypto.bot;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

public class DailySummaryService {

    public enum Format { CSV, JSON }

    private final Format format;
    public final Map<String, Counter> counters = new HashMap<>();
    public Map<String, Counter> countersF = new HashMap<>();
    private LocalDate currentDay = LocalDate.now();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    // Usato per JSON opzionale
    private static ObjectMapper jackson;
    static {
        try {
            jackson = new ObjectMapper(); // solo se Jackson disponibile
        } catch (Throwable ignore) {}
    }



    public DailySummaryService(Format format) {
        this.format = format;

        // flush ogni 60 minuti (ora del bot)
        scheduler.scheduleAtFixedRate(this::periodicFlush,1, 1, TimeUnit.MINUTES);

        // flush on shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
    }

    // chiamato dal tuo bot sugli alert
    public synchronized void update(String crypto, boolean spike, boolean dump) {
        checkRollover();
        Counter c = counters.getOrDefault(crypto, new Counter());
        if (spike) c.spike++;
        if (dump)  c.dump++;

        counters.put(crypto, c);
    }

    private synchronized void periodicFlush() {
        flushToFile(currentDay);
    }

    private void checkRollover() {
        LocalDate now = LocalDate.now();
        if (!now.equals(currentDay)) {
            flushToFile(currentDay);
            counters.clear();
            currentDay = now;
        }
    }

    private synchronized void flushToFile(LocalDate day) {
        String filename = day.toString() + "-summary." + (format == Format.JSON ? "json" : "csv");

        switch (format) {
            case CSV  -> flushCsv(filename);
            case JSON -> flushJson(filename);
        }
    }

    // ---------- CSV ----------
    private synchronized void flushCsv(String filename) {
        Map<String, Counter> fileData = loadCsv(filename);

        counters.forEach((crypto, c) -> {
            Counter t = fileData.getOrDefault(crypto, new Counter());
       
            t.spike += c.spike;
            t.dump  += c.dump;            
            c.setDelta(t.spike-t.dump+c.spike-c.dump);
            t.setDelta(c.getDelta());
            setDelta(crypto,c.getDelta());
         
            if(t.getTimeReset()<=1000)         
            	 t.setTimeReset(System.currentTimeMillis());
            
            long printF = Math.round(  ( System.currentTimeMillis()-t.getTimeReset() ) / 1000  );
           // c.setLeft(printF);
           // t.setLeft(printF);
           // c.setTimeReset();//qunato manca al reset
            System.out.println(crypto+" [SPIKE] =" +t.spike + " [DUMP] ="+ t.dump);
            if(printF   > 1800 ) {
            	//c.setTimeReset(System.currentTimeMillis());
            	////t.setTimeReset(System.currentTimeMillis());
            	t.setDelta(0);
           	    t.setTimeReset(System.currentTimeMillis());
            	//t.setDump(0);
            	//t.setSpike(0);
           	 System.out.println("################àRESETTO DELTA#####################à"   );
            }
            System.out.println(crypto+" [SPIKE] =" +t.spike + " [DUMP] ="+  t.dump + " [DELTA] ="+ t.delta  );
            fileData.put(crypto, t);
        });

        writeCsv(filename, fileData);
        counters.clear();
    }

    private synchronized Map<String, Counter> loadCsv(String filename) {
        Map<String, Counter> map = new HashMap<>();
        File f = new File(filename);
        if (!f.exists()) return map;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(",");
                Counter c = new Counter();
                c.spike = Integer.parseInt(p[1]);
                c.dump  = Integer.parseInt(p[2]);
                c.timeReset = Integer.parseInt(p[3]);
                map.put(p[0], c);
            }
        } catch (Exception ignore) {ignore.printStackTrace();}
        return map;
    }

    private void writeCsv(String filename, Map<String, Counter> data) {
    	countersF=data;//serve a scriverlo su chat bot il delta
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            data.forEach((crypto, c) ->
            { long printF=Math.round(   (System.currentTimeMillis()-c.getTimeReset() )/1000  );
                pw.println(crypto + "," + c.spike + "," + c.dump +"," + c.delta +"," +c.timeReset+"," +c.getLeft());}
            );
        } catch (Exception ignore) {ignore.printStackTrace();}
    }

    // ---------- JSON ----------
    private void flushJson(String filename) {
        if (jackson == null) {
            System.err.println("JSON selected but Jackson not found. Using CSV fallback.");
            flushCsv(filename);
            return;
        }

        Map<String, Counter> fileData = loadJson(filename);

        counters.forEach((crypto, c) -> {
            Counter t = fileData.getOrDefault(crypto, new Counter());
            t.spike += c.spike;
            t.dump  += c.dump;
            fileData.put(crypto, t);
        });

        try {
            jackson.writerWithDefaultPrettyPrinter().writeValue(new File(filename), fileData);
        } catch (IOException ignore) {}

        counters.clear();
    }

    private Map<String, Counter> loadJson(String filename) {
        try {
            return jackson.readValue(new File(filename),
                    jackson.getTypeFactory().constructMapType(HashMap.class, String.class, Counter.class));
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    // ---------- shutdown ----------
    public synchronized void shutdown() {
        flushToFile(currentDay);
        scheduler.shutdownNow();
    }
    

    public synchronized String setDelta(String symbol,long delta){try {
        this.countersF.get(symbol).delta=delta;

    }
    catch(Exception e ) {
 	   
 	   
 	   
    }
    
     	
     	
     	return "";
     }
    
    
    public synchronized String getDelta(String symbol){try {
 	   
 	   return " Δ="+ this.countersF.get( symbol).delta+"";
    }
    catch(Exception e ) {
 	   
 	   
 	   
    }
    
     	
     	
     	return "";
     }
}
