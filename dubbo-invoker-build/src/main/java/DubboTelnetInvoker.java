import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DubboTelnetInvoker {
    private static final int DEFAULT_TIMEOUT = 10000;

    public static InvokeCommand parseInvokeCommand(String command) {
        Pattern pattern = Pattern.compile("invoke\\s+([\\w.]+)\\.([\\w]+)\\((.*)\\)");
        Matcher matcher = pattern.matcher(command);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid format. Expected: invoke Service.method(args)");
        }
        return new InvokeCommand(matcher.group(1), matcher.group(2), parseArguments(matcher.group(3)));
    }

    private static String[] parseArguments(String argsStr) {
        if (argsStr == null || argsStr.trim().isEmpty()) return new String[0];
        List<String> args = new ArrayList<>();
        boolean inQuotes = false, inSingleQuotes = false;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < argsStr.length(); i++) {
            char c = argsStr.charAt(i);
            if (c == '"' && !inSingleQuotes) {
                inQuotes = !inQuotes;
            } else if (c == '\'' && !inQuotes) {
                inSingleQuotes = !inSingleQuotes;
            } else if (c == ',' && !inQuotes && !inSingleQuotes) {
                args.add(current.toString().trim());
                current = new StringBuilder();
                continue;
            }
            current.append(c);
        }
        if (current.length() > 0) args.add(current.toString().trim());
        return args.toArray(new String[0]);
    }

    public static String invoke(String command, String host, int port) throws IOException {
        InvokeCommand cmd = parseInvokeCommand(command);
        String telnetCmd = "invoke " + cmd.getServiceName().substring(cmd.getServiceName().lastIndexOf('.') + 1) 
            + "." + cmd.getMethodName() + "(" + String.join(",", cmd.getArgs()) + ")\n";
        return sendTelnetCommand(host, port, telnetCmd);
    }

    private static String sendTelnetCommand(String host, int port, String command) throws IOException {
        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            socket.setSoTimeout(DEFAULT_TIMEOUT);
            out.write(command.getBytes());
            out.flush();
            StringBuilder response = new StringBuilder();
            byte[] buffer = new byte[1024];
            long startTime = System.currentTimeMillis();
            while (System.currentTimeMillis() - startTime < DEFAULT_TIMEOUT) {
                socket.setSoTimeout(1000);
                try {
                    int bytesRead = in.read(buffer);
                    if (bytesRead > 0) {
                        String chunk = new String(buffer, 0, bytesRead);
                        response.append(chunk);
                        if (chunk.contains("dubbo>")) break;
                    }
                } catch (SocketTimeoutException e) {
                    if (response.length() > 0) break;
                }
            }
            return response.length() > 0 ? response.toString() : "No response received";
        }
    }

    public static void main(String[] args) throws Exception {
        if ("ServiceDiscovery".equals(args[0])) {
            if (args.length < 2) {
                System.err.println("Usage: java DubboTelnetInvoker ServiceDiscovery <serviceName>");
                System.exit(1);
            }
            ServiceDiscovery.ProviderInfo provider = ServiceDiscovery.getFirstProvider(args[1]);
            System.out.println(provider.getHost() + ":" + provider.getPort());
            return;
        }
        if (args.length < 3) {
            System.err.println("Usage: java DubboTelnetInvoker <invoke_cmd> <host> <port>");
            System.exit(1);
        }
        System.out.println(invoke(args[0], args[1], Integer.parseInt(args[2])));
    }

    public static class InvokeCommand {
        private String serviceName, methodName;
        private String[] args;
        public InvokeCommand(String serviceName, String methodName, String[] args) {
            this.serviceName = serviceName;
            this.methodName = methodName;
            this.args = args;
        }
        public String getServiceName() { return serviceName; }
        public String getMethodName() { return methodName; }
        public String[] getArgs() { return args; }
    }
}
