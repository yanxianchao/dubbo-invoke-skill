import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DubboTelnetInvoker {
    private static final int DEFAULT_TIMEOUT = 10000; // 10秒
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 解析invoke命令
     * 格式：invoke com.xxx.xxxService.xxxMethod(arg1, arg2, ...)
     */
    public static InvokeCommand parseInvokeCommand(String command) {
        // 改进的正则表达式，支持带引号的参数
        Pattern pattern = Pattern.compile("invoke\\s+([\\w.]+)\\.([\\w]+)\\((.*)\\)");
        Matcher matcher = pattern.matcher(command);

        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid invoke command format. Expected: invoke Service.method(args)");
        }

        String serviceName = matcher.group(1);
        String methodName = matcher.group(2);
        String argsStr = matcher.group(3);

        // 解析参数
        String[] args = parseArguments(argsStr);

        return new InvokeCommand(serviceName, methodName, args);
    }

    /**
     * 解析参数字符串
     */
    private static String[] parseArguments(String argsStr) {
        if (argsStr == null || argsStr.trim().isEmpty()) {
            return new String[0];
        }

        List<String> args = new ArrayList<>();
        boolean inQuotes = false;
        boolean inSingleQuotes = false;
        StringBuilder currentArg = new StringBuilder();

        for (int i = 0; i < argsStr.length(); i++) {
            char c = argsStr.charAt(i);

            if (c == '"' && !inSingleQuotes) {
                inQuotes = !inQuotes;
                // 保留引号
                currentArg.append(c);
            } else if (c == '\'' && !inQuotes) {
                inSingleQuotes = !inSingleQuotes;
                // 保留引号
                currentArg.append(c);
            } else if (c == ',' && !inQuotes && !inSingleQuotes) {
                args.add(currentArg.toString().trim());
                currentArg = new StringBuilder();
            } else {
                currentArg.append(c);
            }
        }

        if (currentArg.length() > 0) {
            args.add(currentArg.toString().trim());
        }

        return args.toArray(new String[0]);
    }

    /**
     * 通过Telnet调用Dubbo服务
     */
    public static String invoke(String providerHost, int providerPort, String serviceName,
                               String methodName, String[] args) throws IOException {
        String telnetCommand = buildTelnetCommand(serviceName, methodName, args);
        return sendTelnetCommand(providerHost, providerPort, telnetCommand);
    }
    
    /**
     * 通过Telnet调用Dubbo服务并返回原始结果
     */
    public static String invokeWithFormat(String command, String host, int port) throws IOException {
        InvokeCommand cmd = parseInvokeCommand(command);
        return invoke(host, port, cmd.getServiceName(), cmd.getMethodName(), cmd.getArgs());
    }
    
    /**
     * 格式化输出 - 专业全面版本
     */
    private static String formatOutput(String serviceName, String methodName, String[] args, 
                                     String result, String host, int port, long responseTime, boolean success) {
        StringBuilder sb = new StringBuilder();
        
        // 顶部边框
        sb.append("\n┌──────────────────────────────────────────────────────────────────────────────┐\n");
        sb.append("│                      🎯 DUBBO 接口调用报告                                    │\n");
        sb.append("├──────────────────────────────────────────────────────────────────────────────┤\n");
        
        // 接口信息
        sb.append("│ 📋 接口信息                                                                 │\n");
        sb.append(String.format("│   接口路径: %-65s │\n", serviceName + "." + methodName));
        sb.append(String.format("│   调用机器: %-65s │\n", host + ":" + port));
        sb.append(String.format("│   调用时间: %-65s │\n", LocalDateTime.now().format(TIME_FORMATTER)));
        sb.append(String.format("│   响应时间: %-63s ms │\n", responseTime));
        sb.append(String.format("│   调用状态: %-65s │\n", success ? "✅ 成功" : "❌ 失败"));
        
        // 分隔线
        sb.append("├──────────────────────────────────────────────────────────────────────────────┤\n");
        
        // 入参信息
        sb.append("│ 📥 请求参数                                                                 │\n");
        if (args.length == 0) {
            sb.append("│   []                                                                      │\n");
        } else {
            // 构建JSON格式的参数数组
            sb.append("│   [                                                                       │\n");
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                String jsonArg = tryFormatJsonArgument(arg);
                if (jsonArg != null) {
                    // JSON参数格式化
                    String[] lines = jsonArg.split("\n");
                    for (int j = 0; j < lines.length; j++) {
                        String prefix = (j == 0) ? "     " : "     ";
                        boolean isLastArg = (i == args.length - 1) && (j == lines.length - 1);
                        String suffix = isLastArg ? "   │\n" : "   │\n";
                        sb.append(String.format("│%s%s%s", prefix, lines[j], suffix));
                    }
                } else {
                    boolean isLastArg = (i == args.length - 1);
                    String suffix = isLastArg ? "   │\n" : "   │\n";
                    sb.append(String.format("│     \"%s\"%s", arg, suffix));
                }
                
                if (i < args.length - 1) {
                    sb.append("│     ,                                                                     │\n");
                }
            }
            sb.append("│   ]                                                                       │\n");
        }
        
        // 分隔线
        sb.append("├──────────────────────────────────────────────────────────────────────────────┤\n");
        
        // 出参信息
        sb.append("│ 📤 响应结果                                                                 │\n");
        
        // 解析并格式化响应结果
        String parsedResult = parseResponseResult(result);
        String formattedResult = tryFormatJson(parsedResult);
        
        if (formattedResult != null) {
            String[] lines = formattedResult.split("\n");
            for (int i = 0; i < lines.length; i++) {
                sb.append(String.format("│   %-73s │\n", lines[i]));
            }
        } else {
            // 非JSON结果，直接显示
            String[] lines = parsedResult.split("\n");
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    if (line.length() > 73) {
                        // 长行分割
                        String truncatedLine = line.substring(0, 70) + "...";
                        sb.append(String.format("│   %-73s │\n", truncatedLine));
                    } else {
                        sb.append(String.format("│   %-73s │\n", line));
                    }
                }
            }
        }
        
        // 底部边框
        sb.append("└──────────────────────────────────────────────────────────────────────────────┘\n");
        
        return sb.toString();
    }
    
    /**
     * 解析响应结果，提取有效信息并格式化为JSON
     */
    private static String parseResponseResult(String rawResult) {
        if (rawResult == null || rawResult.trim().isEmpty()) {
            return "{\"message\": \"无返回数据\"}";
        }
        
        // 清理响应结果，移除dubbo提示符和空行
        String[] lines = rawResult.split("\n");
        StringBuilder serviceInfo = new StringBuilder();
        StringBuilder resultData = new StringBuilder();
        String elapsedTime = "0";
        
        for (String line : lines) {
            line = line.trim();
            
            // 跳过dubbo提示符和空行
            if (line.isEmpty() || line.contains("dubbo>") || line.contains("OK")) {
                continue;
            }
            
            // 提取服务信息
            if (line.contains("Use default service")) {
                serviceInfo.append(line.replace("Use default service ", "").replace(".", ""));
            }
            
            // 提取result数据
            if (line.contains("result:")) {
                int resultIndex = line.indexOf("result:");
                if (resultIndex != -1) {
                    String resultValue = line.substring(resultIndex + 7).trim();
                    resultData.append(resultValue);
                }
            }
            
            // 提取elapsed时间
            if (line.contains("elapsed:")) {
                int elapsedStart = line.indexOf("elapsed:") + 9;
                int elapsedEnd = line.indexOf("ms.", elapsedStart);
                if (elapsedEnd == -1) {
                    elapsedEnd = line.indexOf("ms", elapsedStart);
                }
                if (elapsedEnd > elapsedStart) {
                    elapsedTime = line.substring(elapsedStart, elapsedEnd).trim();
                }
            }
        }
        
        // 构建JSON格式的响应
        StringBuilder jsonResult = new StringBuilder();
        jsonResult.append("{");
        
        // 添加服务信息
        if (serviceInfo.length() > 0) {
            jsonResult.append("\"service\": \"").append(serviceInfo.toString()).append("\", ");
        }
        
        // 添加结果数据
        if (resultData.length() > 0) {
            String data = resultData.toString().trim();
            // 如果数据已经是JSON格式，直接使用
            if (data.startsWith("{") || data.startsWith("[")) {
                jsonResult.append("\"data\": ").append(data).append(", ");
            } else {
                // 否则作为字符串处理
                jsonResult.append("\"data\": \"").append(data.replace("\"", "\\\"")).append("\", ");
            }
        } else {
            jsonResult.append("\"data\": null, ");
        }
        
        // 添加执行时间
        jsonResult.append("\"elapsed\": ").append(elapsedTime).append("}");
        
        return jsonResult.toString();
    }
    
    /**
     * 尝试格式化JSON字符串
     */
    private static String tryFormatJson(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        
        input = input.trim();
        
        // 简单判断是否可能是JSON
        if (!(input.startsWith("{") || input.startsWith("[") || input.startsWith("\""))) {
            return null;
        }
        
        try {
            // 简单的JSON格式化（处理基本格式）
            StringBuilder formatted = new StringBuilder();
            int indent = 0;
            boolean inString = false;
            boolean escape = false;
            
            for (char c : input.toCharArray()) {
                if (escape) {
                    formatted.append(c);
                    escape = false;
                    continue;
                }
                
                if (c == '\\' && inString) {
                    escape = true;
                    formatted.append(c);
                    continue;
                }
                
                if (c == '"') {
                    inString = !inString;
                    formatted.append(c);
                    continue;
                }
                
                if (inString) {
                    formatted.append(c);
                    continue;
                }
                
                switch (c) {
                    case '{':
                    case '[':
                        formatted.append(c);
                        indent++;
                        formatted.append('\n').append("   ".repeat(indent));
                        break;
                    case '}':
                    case ']':
                        indent--;
                        formatted.append('\n').append("   ".repeat(indent)).append(c);
                        break;
                    case ',':
                        formatted.append(c);
                        formatted.append('\n').append("   ".repeat(indent));
                        break;
                    case ':':
                        formatted.append(c).append(' ');
                        break;
                    default:
                        if (!Character.isWhitespace(c)) {
                            formatted.append(c);
                        }
                        break;
                }
            }
            
            return formatted.toString();
        } catch (Exception e) {
            return input;
        }
    }
    
    /**
     * 尝试格式化JSON参数
     */
    private static String tryFormatJsonArgument(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        
        input = input.trim();
        
        // 检查是否是JSON格式（带引号的字符串或对象）
        if (input.startsWith("\"") || input.startsWith("{") || input.startsWith("[")) {
            return tryFormatJson(input);
        }
        
        return null;
    }

    /**
     * 简化的invoke方法 - 从命令字符串解析
     */
    public static String invoke(String command, String host, int port) throws IOException {
        InvokeCommand cmd = parseInvokeCommand(command);
        return invoke(host, port, cmd.getServiceName(), cmd.getMethodName(), cmd.getArgs());
    }

    /**
     * 构建telnet命令
     */
    private static String buildTelnetCommand(String serviceName, String methodName, String[] args) {
        StringBuilder cmd = new StringBuilder();
        cmd.append("invoke").append(" ");
        
        // 对于Dubbo 2.x，只需要服务名而不是完整类名
        String simpleServiceName = serviceName.substring(serviceName.lastIndexOf('.') + 1);
        cmd.append(simpleServiceName).append(".").append(methodName).append("(");

        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                cmd.append(",");
            }
            // 直接使用参数，不添加引号（因为从命令解析时已经保留了原始格式）
            cmd.append(args[i] != null ? args[i] : "null");
        }

        cmd.append(")").append("\n");
        return cmd.toString();
    }

    /**
     * 发送telnet命令并获取响应
     */
    private static String sendTelnetCommand(String host, int port, String command) throws IOException {
        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {

            socket.setSoTimeout(DEFAULT_TIMEOUT);

            // 发送命令
            out.write(command.getBytes());
            out.flush();

            // 读取响应
            StringBuilder response = new StringBuilder();
            byte[] buffer = new byte[1024];
            int bytesRead;
            long startTime = System.currentTimeMillis();
            
            // 读取直到超时或遇到dubbo>提示符
            while (true) {
                // 检查总超时
                if (System.currentTimeMillis() - startTime > DEFAULT_TIMEOUT) {
                    break;
                }
                
                // 设置读取超时
                socket.setSoTimeout(1000);
                
                try {
                    bytesRead = in.read(buffer);
                    if (bytesRead > 0) {
                        String chunk = new String(buffer, 0, bytesRead);
                        response.append(chunk);
                        
                        // 检查是否包含dubbo>提示符
                        if (chunk.contains("dubbo>")) {
                            break;
                        }
                    }
                } catch (SocketTimeoutException e) {
                    // 继续尝试读取，直到达到总超时
                    continue;
                }
            }

            String result = response.toString();
            if (result.trim().isEmpty()) {
                return "No response received";
            }
            return result;
        }
    }

    /**
     * 读取直到出现指定字符串
     */
    private static void readUntil(BufferedReader in, String pattern) throws IOException {
        String line;
        while ((line = in.readLine()) != null) {
            if (line.contains(pattern)) {
                break;
            }
        }
    }

    /**
     * 测试连接
     */
    public static void testConnection(String host, int port) {
        try {
            System.out.println("Testing connection to " + host + ":" + port);
            try (Socket socket = new Socket(host, port);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                
                socket.setSoTimeout(5000);
                
                // 发送一个简单的命令
                out.print("ls\n");
                out.flush();
                
                // 读取响应
                String line;
                int count = 0;
                System.out.println("Response:");
                while ((line = in.readLine()) != null && count < 10) {
                    System.out.println("[" + count + "] " + line);
                    count++;
                    if (line.contains("dubbo>")) {
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Connection test failed: " + e.getMessage());
        }
    }

    /**

         * 主方法

         */

        public static void main(String[] args) throws Exception {

            // 如果第一个参数是ServiceDiscovery，则执行服务发现

            if (args.length > 0 && "ServiceDiscovery".equals(args[0])) {

                if (args.length < 2) {

                    System.err.println("Usage: java -jar dubbo-telnet-invoker.jar ServiceDiscovery <serviceName>");

                    System.exit(1);

                }

                String serviceName = args[1];

                ServiceDiscovery.ProviderInfo provider = ServiceDiscovery.getFirstProvider(serviceName);

                System.out.println(provider.getHost() + ":" + provider.getPort());

                return;

            }

    

            if (args.length < 3) {

                System.err.println("Usage: java -jar dubbo-telnet-invoker.jar <invoke_cmd> <host> <port>");

                System.exit(1);

            }

    

            String invokeCmd = args[0];

            String host = args[1];

            int port = Integer.parseInt(args[2]);

    

            try {

    

                            String result = invoke(invokeCmd, host, port);

    

                            System.out.println(result);

    

                        } catch (Exception e) {

    

                            System.err.println("Error: " + e.getMessage());

    

                            System.exit(1);

    

                        }

        }

    /**
     * 内部类，表示调用命令
     */
    public static class InvokeCommand {
        private String serviceName;
        private String methodName;
        private String[] args;

        public InvokeCommand(String serviceName, String methodName, String[] args) {
            this.serviceName = serviceName;
            this.methodName = methodName;
            this.args = args;
        }

        public String getServiceName() {
            return serviceName;
        }

        public String getMethodName() {
            return methodName;
        }

        public String[] getArgs() {
            return args;
        }
    }
}