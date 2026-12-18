package com.crypto.bot;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.yaml.snakeyaml.Yaml;

import com.crypto.bot.chart.Top10Application;
import com.crypto.bot.config.Config;
import com.crypto.bot.config.ConfigLoader;
import com.crypto.bot.engine.PortfolioEngine;
import com.crypto.bot.model.PortfolioSnapshot;
import com.crypto.bot.report.TelegramReporter;
import com.crypto.bot.telegram.TelegramClient;
import com.crypto.bot.ws.BinanceWsBook;
import com.crypto.bot.ws.BinanceWsV1;
import com.crypto.bot.ws.TradeEvent;

import javafx.application.Application;

public class BatchSimulationRunner {
	List<SimulationResult> results =
	        Collections.synchronizedList(new ArrayList<>());
	public static Map<String,Simulator01> simuls =new ConcurrentHashMap<>();//Configurazioni filediverse
	Map<String, Double> totalRealizedBySymbol = new HashMap<>();
	private static ExecutorService exec;
	private static ScheduledExecutorService sched; static ScheduledExecutorService restartScheduler ;
	public static void main(String[] args) throws Exception {

	    // Primo batch
	    runBatch();

	    // Scheduler dedicato ai riavvii
	     restartScheduler = Executors.newSingleThreadScheduledExecutor();

	    scheduleNextBatch();

	    // Mantiene vivo il programma
	    Thread.currentThread().join();
	}
	private static void scheduleNextBatch() {

	    restartScheduler.scheduleWithFixedDelay(
	        () -> {
	            try {
	            	stopBatch();
	            	Thread.sleep(2000);
	            	runBatch();
	            } catch (Exception e) {
	                e.printStackTrace();
	            }
	        },
	        30,
	        30,
	        TimeUnit.MINUTES
	    );
	}
	
	private static void stopBatch() throws InterruptedException {

	    System.out.println("Arresto del batch precedente...");

	    // Ferma lo scheduler degli snapshot
	    if (sched != null) {
	        sched.shutdownNow();
	        sched.awaitTermination(10, TimeUnit.SECONDS);
	        sched = null;
	    }

	    // Ferma le simulazioni in esecuzione
	    if (exec != null) {
	        exec.shutdownNow();
	        exec.awaitTermination(10, TimeUnit.SECONDS);
	        exec = null;
	    }

	    // Svuota i dati del batch precedente
	    simuls.clear();
	    snapH.clear();

	    // Rimuove i riferimenti Telegram
	    telegram = null;
	    tgr = null;

	    System.out.println("Batch precedente arrestato.");
	}
	
	//public static void main(String[] args) throws Exception {
		private static void runBatch() throws Exception {
		salvaProfitti(1,null);
	    exec = Executors.newFixedThreadPool(50);

	    Path dir = Paths.get("src/main/resources/simulations");

	    List<SimulationResult> results =
	            Collections.synchronizedList(new ArrayList<>());
	    Config cfg1 = null;
	    try (Stream<Path> files = Files.list(dir)) {

	        AtomicInteger counter = new AtomicInteger();

	        List<Path> yamlFiles = files
	                .filter(p -> p.toString().endsWith(".yaml"))
	                .limit(10)
	                .toList();

	        for (int i = 0; i < yamlFiles.size(); i++) {

	            Path p = yamlFiles.get(i);

	            int c = counter.incrementAndGet();
	            String id = "SIM-" + c;

	            try {

	                Config cfg = loadYml(p);
	                cfg.simulationId = id;

	                boolean ultimo = (i == yamlFiles.size() - 1);

	                exec.submit(() -> {
	                    try {

	                        Simulator01 sim = new Simulator01();

	                        sim.initCC(cfg);

	                        if (ultimo) {
	                            initWS(cfg);
	                             tgr   = new TelegramClient(cfg.telegram.token,cfg.telegram.chat_id+"");
	                        	   telegram =  new TelegramReporter(tgr,"");
	                        }

	                        sim.run(cfg, sim.getCc());

	                        simuls.put(id, sim);

	                    } catch (Exception e) {
	                        e.printStackTrace();
	                    }
	                });

	            } catch (Exception e) {
	                e.printStackTrace();
	            }
	        }
	        
			

				
			
	    }
	    
	     // === scheduler ===
         sched = Executors.newScheduledThreadPool(10);
        long now1 = System.currentTimeMillis();
        long periodMs = 1 * 30 * 1000;

        long delay = periodMs - (now1 % periodMs);   

        
        sched.scheduleAtFixedRate(() -> {

            creatSnapShot();

        }, delay, periodMs, TimeUnit.MILLISECONDS);

	    exec.shutdown();

	    exec.awaitTermination(
	            Long.MAX_VALUE,
	            TimeUnit.NANOSECONDS
	    );

	    // ORDINAMENTO
	    results.sort(
	        Comparator.comparingDouble(
	            SimulationResult::getPnlPct
	        ).reversed()
	    );

	    // STAMPA RISULTATI
	    System.out.println("\n===== RANKING SIMULAZIONI =====");

	    int posizione = 1;

	
	    
	    //GRAFICO
	    if (javafxStarted.compareAndSet(false, true)) {
	        new Thread(() -> {
	            Application.launch(Top10Application.class);
	        }).start();
	    }
	}
	
	static HashMap<String,PortfolioSnapshot> snapH=new  HashMap();
	static TelegramClient  tgr   ;
	static TelegramReporter   telegram ;
	private static final AtomicBoolean javafxStarted = new AtomicBoolean(false);
	private static void creatSnapShot() {

	    snapH = new HashMap<>();

	    // Profitto realizzato aggregato di TUTTE le simulazioni
	    Map<String, Double> totalRealizedBySymbol = new HashMap<>();

	    for (String key : simuls.keySet()) {

	        Simulator01 simul = simuls.get(key);

	        PortfolioEngine portfolio =
	                simul.getCc().getPortfolio();

	        // =========================
	        // SNAPSHOT
	        // =========================

	        PortfolioSnapshot snap =
	                simul.makeSnapshot(portfolio);

	        snapH.put(key, snap);


	        // =========================
	        // PROFITTO REALIZZATO SOLO SUI SELL
	        // =========================

	        for (Map.Entry<String, Double> entry :
	                portfolio.getRealizedProfitBySymbol().entrySet()) {

	            String symbol = entry.getKey();
	            Double profit = entry.getValue();

	            totalRealizedBySymbol.merge(
	                    symbol,
	                    profit,
	                    Double::sum
	            );
	        }
	    }


	    // =========================
	    // CLASSIFICA SIMULAZIONI
	    // =========================

	    List<PortfolioSnapshot> ordinati =
	            snapH.values()
	                    .stream()
	                    .sorted(
	                            Comparator.comparingDouble(
	                                    (PortfolioSnapshot s) ->
	                                            s.pnlAbsolute
	                            ).reversed()
	                    )
	                    .toList();


	    // =========================
	    // TELEGRAM
	    // =========================

	    ordinati.stream()
	            .limit(10)
	            .forEach(snapshot -> {

	                System.out.println(
	                        snapshot.simulationId +
	                        " PNL=" +
	                        snapshot.pnlAbsolute
	                );

	                telegram.sendSnapshot(
	                        snapshot,
	                        2
	                );
	            });

	    profittiOpen = new HashMap<>();
	    profittiClosed = new HashMap<>();

	    for (PortfolioSnapshot s : snapH.values()) {

	        // Profitti posizioni aperte
	        s.open.forEach((symbol, p) ->
	                profittiOpen.merge(
	                        symbol,
	                        p.unrealizedPnl(),
	                        Double::sum
	                )
	        );
	
	        // Profitti posizioni chiuse
	        s.closed.forEach((symbol, p) ->
	                profittiClosed.merge(
	                        symbol,
	                        p.realizedPnl,
	                        Double::sum
	                )
	        );
	        

	    }
	    
        System.out.println("\n--- PROFITTI OPEN ---");

        int posizione = 1;

        for (Map.Entry<String, Double> entry : profittiOpen.entrySet()) {

            System.out.printf(
                "%d) %s  PNL: %.2f%n",
                posizione++,
                entry.getKey(),
                entry.getValue()
            );
        }
        salvaProfitti(0,null);//stessariga
        System.out.println("\n--- PROFITTI CLOSED ---");

        
        
        posizione = 1;

        for (Map.Entry<String, Double> entry : profittiClosed.entrySet()) {

            System.out.printf(
                "%d) %s  PNL: %.2f%n",
                posizione++,
                entry.getKey(),
                entry.getValue()
            );
        }
	    // =========================
	    // JAVA FX
	    // =========================

	    if (Top10Application.chart != null) {

	        Top10Application.chart.update(ordinati);
	    }


	    // =========================
	    // DEBUG PROFITTO REALIZZATO
	    // =========================

	    System.out.println("=== PROFITTO REALIZZATO AGGREGATO SU ===");


totalRealizedBySymbol.entrySet()
        .stream()
        .sorted(
                Map.Entry.<String, Double>comparingByValue()
                      // .reversed()
        ) 
        .limit(10)
        .forEach(entry -> {

            System.out.println(
                    entry.getKey() +
                    " = " +
                    entry.getValue()
            );
        });
System.out.println("=== PROFITTO REALIZZATO AGGREGATO GIU ===");


totalRealizedBySymbol.entrySet()
.stream()
.sorted(
        Map.Entry.<String, Double>comparingByValue()
              .reversed()
) 
.limit(10)
.forEach(entry -> {

    System.out.println(
            entry.getKey() +
            " = " +
            entry.getValue()
    );
});
}
    static Map<String, Double> profittiOpen = new HashMap<>();
    static Map<String, Double> profittiClosed = new HashMap<>();
	  private static final String PERFORMANCE_FILE = "C:\\work\\test\\try2buy_v1\\performance\\open.txt";

 
  public static void salvaProfitti(
	        int modalitaScrittura,
	        String fileName) {
	  fileName=PERFORMANCE_FILE;
	    if (modalitaScrittura != 0 && modalitaScrittura != 1) {
	        throw new IllegalArgumentException(
	                "modalitaScrittura deve essere 0 oppure 1"
	        );
	    }

	    try {
	        Path path = Paths.get(fileName);

	        List<String> righe = Files.exists(path)
	                ? Files.readAllLines(path)
	                : new ArrayList<>();

	        StringBuilder nuovaRiga = new StringBuilder();

	        int posizione = 1;

	        for (Map.Entry<String, Double> entry : profittiOpen.entrySet()) {
	            if (posizione > 1) {
	                nuovaRiga.append(" ");
	            }

	            nuovaRiga.append(String.format(
	                    "%d) %s : %.2f",
	                    posizione++,
	                    entry.getKey(),
	                    entry.getValue()
	            ));
	        }

	        if (modalitaScrittura == 0 && !righe.isEmpty()) {
	            righe.set(righe.size() - 1, nuovaRiga.toString());
	        } else {
	            righe.add(nuovaRiga.toString());
	        }

	        Files.write(path, righe);

	    } catch (IOException e) {
	        e.printStackTrace();
	    }
	}
	
	private static  BinanceWsV1 initWS(Config cfg) throws InterruptedException{
		
		
		 BinanceWsBook bookWs = new BinanceWsBook(
	        		cfg.symbols.list,
	                new BinanceWsBook.Listener() {

	                    @Override
	                    public void onBook(String symbol, double bid, double ask) {
//	                        System.out.println(
//	                                "BOOK " + symbol +
//	                                " BID=" + bid +
//	                                " ASK=" + ask
//	                        );
	                    }

	                    @Override
	                    public void onError(Throwable t) {
	                        System.err.println("ERROR:");
	                        t.printStackTrace();
	                    }

	                    @Override
	                    public void onInfo(String msg) {
	                        System.out.println("INFO: " + msg);
	                    }
	                }
	        );

	        bookWs.connect();    
	        Thread.sleep(500);
	      BinanceWsV1 ws = new BinanceWsV1(cfg.symbols.list, new BinanceWsV1.Listener() {
	            @Override
	            public void onTrade(TradeEvent te) {
	            
	            
	            for (String key : simuls.keySet()) {
	                Simulator01 simul = simuls.get(key);
	            
	       
	            		 try {
							simul.  handleTrade(te,cfg,null,null,null,null,null,bookWs,simul.getCc());
						} catch (Exception e) {
					e.printStackTrace();
						}
//	            		 simul.  handleTrade(te,cff,spikeEngine, spikeCounter, buy, sell, portfolio,bookWs,simuls);
	            }
	             
	            }

	            @Override
	            public void onSymbolsFiltered(List<String> symbols) {
	              //  System.out.println("Final symbols: " + symbols);
	            }

	            @Override
	            public void onError(Throwable t) {
	                System.err.println("WS error: " + t.getMessage());
	            }

	            @Override
	            public void onReconnect(int n) {
	                System.out.println("Reconnect attempt: " + n);
	            }
	        });


	  

	        ws.start();
	        return ws;
	}
    public static void main1(String[] args) throws Exception {

        ExecutorService exec = Executors.newFixedThreadPool(4);

        Path dir = Paths.get("src/main/resources/simulations");

        try (Stream<Path> files = Files.list(dir)) {
            AtomicInteger counter = new AtomicInteger();

            files.filter(p -> p.toString().endsWith(".yaml"))
                 .forEach(p -> {
                      String id = "SIM-" + counter.incrementAndGet();
                      Config cfg;
					try {
						cfg = loadYml(p);
	                      exec.submit(() -> {
							try {
								runSimulation(cfg);
							} catch (Exception e) {
								e.printStackTrace();
							}
						});
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
                 
                 });
        }
    /*    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutdown...");
            try {
                ws.stop();
            } catch (Exception ignore) {}

            try {
                XlsxWriter x = xlsxRef.get();
                if (x != null) x.close();
            } catch (Exception ignore) {}

            sched.shutdown();
            try {
                sched.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException ignore) {}
        }));*/
        exec.shutdown();
        exec.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
    }
    
    public static  Config loadYml(Path path) throws Exception  {
    	   // --- 1. Load config.yaml ---
    	Yaml yaml = new Yaml();

     
    	String argPath = System.getProperty("config", path.toString());

    	File f = new File(argPath);
    	if (!f.exists()) {
    	  //  throw new RuntimeException("Non trovo config: " + f.getAbsolutePath());
    	}
    	   Config cfg =null;
    	try (InputStream in = new FileInputStream(f)) {
    		 cfg = ConfigLoader.load( argPath );
    	}

    	// fallback per Eclipse/dev
    	if (cfg == null) {
    	    InputStream in = Simulator01.class.getClassLoader().getResourceAsStream(path.toString());//se non è eclipse cerca a livello di jar
    	    if (in != null) {
    			 cfg = ConfigLoader.load( in);
    	    }
    	}
return cfg;

    }
    
    
    static Config cfgFirst = null; 
    
    public static SimulationResult runSimulation(Config cfg) {
    	try { 
    		if(cfgFirst==null) {
    			cfgFirst=cfg;
    			initWS( cfg);//qui tutte hanno stesso simbolo
    		}
    
    
			//return sim.run(cfg);
		} catch (Exception e) {

			e.printStackTrace();
		}
		return null;
    }
}






