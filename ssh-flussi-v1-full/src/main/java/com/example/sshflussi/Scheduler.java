package com.example.sshflussi;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

public class Scheduler {

    public static void start(Config cfg) {

        ScheduledExecutorService s = Executors.newSingleThreadScheduledExecutor();

        Runnable task = () -> {
            try {
                System.out.println("RUN...");

                SshClient ssh = new SshClient(
                        cfg.sshHost,
                        cfg.sshPort,
                        cfg.sshUser,
                        cfg.sshPassword,
                        cfg.sshPrivateKey,
                        cfg.sshDirectory
                );

                List<String> raw = ssh.listRaw();
                if (raw == null || raw.isEmpty()) {
                    System.out.println("No files found.");
                    return;
                }

                List<FileInfo> files = new ArrayList<>();
                for (String line : raw) {
                    FileInfo f = FileParser.parse(line);
                    if (f != null) files.add(f);
                }

                files = FileFilter.filterLastDays(files, cfg.creationDays);
                List<FileInfo> filesAll = FileFilter.filterAll(files, cfg.creationDays);

                if (files.isEmpty()) {
                    System.out.println("No recent files (last " + cfg.creationDays + " days).");
                    return;
                }

                files.sort((a, b) -> b.modify.compareTo(a.modify));

                String ts = Utils.timestamp();
                
                

                String day = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
                String excelPath = cfg.outputBase  + "/flussi_" + day + ".xlsx";
                String txtPath   = cfg.outputBase  + "/flussi_" + day + ".txt";
                
                ExcelWriter.write(excelPath, files,cfg.sshDirectory);
                TxtWriter.write(txtPath, files);

                boolean nuovi =files!=null && files.size()>0;
                
                
                if (cfg.mailEnabled && nuovi) {
                	System.out.println("ARRIVATI NUOVI FILE INVIO ALERT numero:"+files.size());
                    String subject = cfg.mailSubjectPrefix + " | " + Utils.subjectTimestamp();
                    MailSender.send(
                            cfg.mailSmtpHost,
                            cfg.mailSmtpPort,
                            cfg.mailUser,
                            cfg.mailPassword,
                            cfg.mailFrom,
                            cfg.mailTo,
                            subject,
                            new File(excelPath)
                    );
                }

                System.out.println("DONE (" + files.size() + " files)");

            } catch (Exception e) {
                e.printStackTrace();
            }
        };

        s.scheduleAtFixedRate(task, 0, cfg.intervalMin, TimeUnit.MINUTES);
    }
}
