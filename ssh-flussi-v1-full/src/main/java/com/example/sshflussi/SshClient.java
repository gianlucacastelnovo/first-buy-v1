package com.example.sshflussi;

import net.schmizz.sshj.SSHClient;
import net.schmizz.sshj.connection.channel.direct.Session;
import net.schmizz.sshj.transport.verification.PromiscuousVerifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SshClient {

    private final String host;
    private final int port;
    private final String user;
    private final String password;
    private final String privateKey;
    private final String directory;

    public SshClient(String host, int port, String user, String password, String privateKey, String directory) {
        this.host = host;
        this.port = port;
        this.user = user;
        this.password = password;
        this.privateKey = privateKey;
        this.directory = directory;
    }

    public List<String> listRaw() throws Exception {

        List<String> result = new ArrayList<>();

        SSHClient ssh = new SSHClient();
        ssh.addHostKeyVerifier(new PromiscuousVerifier());
        ssh.connect(host, port);

        if (password != null && !password.isBlank()) {
            ssh.authPassword(user, password);
        } else if (privateKey != null && !privateKey.isBlank()) {
            ssh.authPublickey(user, privateKey);
        }

        try (Session session = ssh.startSession()) {
            // stat with creation + modify
            String cmd = "stat -c '%n|%s|%y|%w' " + directory + "/*";
            Session.Command sc = session.exec(cmd);
            String raw = new String(sc.getInputStream().readAllBytes());
            sc.join();

            if (raw != null && !raw.isBlank()) {
                result = Arrays.asList(raw.split("\n"));
            }
        }

        ssh.disconnect();
        return result;
    }
}
