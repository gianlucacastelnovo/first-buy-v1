package com.example.sshflussi;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class TxtWriter {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                    .withZone(ZoneId.systemDefault());

    public static void write(String path, List<FileInfo> list) throws Exception {

        String conn = FMT.format(java.time.Instant.now());

        try (BufferedWriter w = new BufferedWriter(new FileWriter(path))) {
            for (FileInfo f : list) {
                String m = (f.modify != null ? FMT.format(f.modify) : "");
                String c = (f.create != null ? FMT.format(f.create) : "");
                w.write(conn + "\t" + f.name + "\t" + f.size + "\t" + m + "\t" + c);
                w.newLine();
            }
        }
    }
}
