package com.example.sshflussi;

import org.yaml.snakeyaml.Yaml;
import java.io.InputStream;
import java.util.Map;

public class Config {

    public String sshHost;
    public int sshPort;
    public String sshUser;
    public String sshPassword;
    public String sshPrivateKey;
    public String sshDirectory;

    public int intervalMin;
    public int creationDays;

    public String outputBase;

    public boolean mailEnabled;
    public String mailSmtpHost;
    public int mailSmtpPort;
    public String mailUser;
    public String mailPassword;
    public String mailFrom;
    public String mailTo;
    public String mailSubjectPrefix;

    @SuppressWarnings("unchecked")
    public static Config load() throws Exception {
        Config c = new Config();
        Yaml yaml = new Yaml();
        InputStream in = Config.class.getClassLoader().getResourceAsStream("application.yaml");
        Map<String, Object> root = yaml.load(in);

        Map<String, Object> ssh = (Map<String, Object>) root.get("ssh");
        c.sshHost = (String) ssh.get("host");
        c.sshPort = ( Integer) ssh.get("port");
        c.sshUser = (String) ssh.get("user");
        c.sshPassword = (String) ssh.get("password");
        c.sshPrivateKey = (String) ssh.get("privateKey");
        c.sshDirectory = (String) ssh.get("directory");

        Map<String, Object> scheduler = (Map<String, Object>) root.get("scheduler");
        c.intervalMin = Integer.parseInt((String) scheduler.get("intervalMinutes"));

        Map<String, Object> filter = (Map<String, Object>) root.get("filter");
        c.creationDays = Integer.parseInt((String) (filter.get("creationDaysBack")+""));

        Map<String, Object> output = (Map<String, Object>) root.get("output");
        c.outputBase = (String) output.get("basePath");

        Map<String, Object> mail = (Map<String, Object>) root.get("mail");
        c.mailEnabled = Boolean.parseBoolean((String) mail.get("enabled"));
        c.mailSmtpHost = (String) mail.get("smtpHost");
        //c.mailSmtpPort = Integer.parseInt((String) mail.get("smtpPort"));
        c.mailUser = (String) mail.get("username");
        c.mailPassword = (String) mail.get("password");
        c.mailFrom = (String) mail.get("from");
        c.mailTo = (String) mail.get("to");
        c.mailSubjectPrefix = (String) mail.get("subjectPrefix");

        return c;
    }
}
