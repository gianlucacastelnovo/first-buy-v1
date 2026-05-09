package com.crypto.bot;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.yaml.snakeyaml.Yaml;

import com.crypto.bot.config.Config;
import com.crypto.bot.config.ConfigLoader;

public class BatchSimulationRunner {

    public static void main(String[] args) throws Exception {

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
					    //cfg.simulationId = id;
	                      exec.submit(() -> {
							try {
								runSimulation(cfg);
							} catch (Exception e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}
						});
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
                 
                 });
        }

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
//        try (InputStream in = Files.newInputStream(path)) {
//            return yaml.load(in);
//        } catch (Exception e) {
//            throw new RuntimeException("Error loading YAML: " + path, e);
//        }
    }
    
    public static void runSimulation(Config cfg) {
    	try { 
    	Simulator01 sim=new Simulator01();
    
			sim.run(cfg);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }
}






