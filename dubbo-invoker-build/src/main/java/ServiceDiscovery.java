import java.io.IOException;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.apache.zookeeper.WatchedEvent;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.data.Stat;

/**
 * Dubbo服务发现工具
 * 从ZooKeeper获取服务提供者信息
 */
public class ServiceDiscovery {
    private static final String DUBBO_REGISTRY_PATH = "/dubbo";
    private static Properties config = new Properties();
    
    static {
        loadConfig();
    }
    
    /**
     * 加载配置文件
     */
    private static void loadConfig() {
        // 尝试从多个位置加载配置文件
        String[] configPaths = {
            System.getProperty("user.dir") + "/dubbo-invoker/config.properties",
            System.getProperty("user.dir") + "/config.properties",
            "config.properties"
        };
        
        for (String configPath : configPaths) {
            try (InputStream input = new FileInputStream(configPath)) {
                config.load(input);
                break; // 成功加载后退出循环
            } catch (IOException e) {
                // 继续尝试下一个路径
            }
        }
        
        // 如果配置文件不存在，使用默认值
        if (!config.containsKey("zookeeper.connection.string")) {
            config.setProperty("zookeeper.connection.string", "127.0.0.1:2181");
        }
        if (!config.containsKey("zookeeper.session.timeout")) {
            config.setProperty("zookeeper.session.timeout", "5000");
        }
    }
    
    /**
     * 获取配置值
     */
    private static String getConfig(String key, String defaultValue) {
        return config.getProperty(key, defaultValue);
    }
    
    /**
     * 获取整型配置值
     */
    private static int getIntConfig(String key, String defaultValue) {
        return Integer.parseInt(getConfig(key, defaultValue));
    }
    
    public static class ProviderInfo {
        private String host;
        private int port;
        
        public ProviderInfo(String host, int port) {
            this.host = host;
            this.port = port;
        }
        
        public String getHost() {
            return host;
        }
        
        public int getPort() {
            return port;
        }
        
        @Override
        public String toString() {
            return host + ":" + port;
        }
    }
    
    /**
     * 获取服务的第一个提供者
     */
    public static ProviderInfo getFirstProvider(String serviceName) throws IOException, InterruptedException {
        return getFirstProvider(serviceName, 3); // 默认重试3次
    }
    
    /**
     * 获取服务的第一个提供者（带重试）
     */
    public static ProviderInfo getFirstProvider(String serviceName, int maxRetries) throws IOException, InterruptedException {
        Exception lastException = null;
        
        for (int i = 0; i < maxRetries; i++) {
            try {
                List<ProviderInfo> providers = getProviders(serviceName);
                if (providers.isEmpty()) {
                    throw new RuntimeException("No providers found for service: " + serviceName);
                }
                return providers.get(0);
            } catch (Exception e) {
                lastException = e;
                if (i < maxRetries - 1) {
                    System.err.println("Attempt " + (i + 1) + " failed: " + e.getMessage());
                    Thread.sleep(1000); // 等待1秒后重试
                }
            }
        }
        
        throw new RuntimeException("Failed to discover service after " + maxRetries + " attempts: " + 
                                 lastException.getMessage(), lastException);
    }
    
    /**
     * 获取服务的所有提供者
     */
    public static List<ProviderInfo> getProviders(String serviceName) throws IOException, InterruptedException {
        ZooKeeper zk = null;
        try {
            zk = connectZooKeeper();
            String servicePath = DUBBO_REGISTRY_PATH + "/" + serviceName + "/providers";
            
            List<String> providerUrls = getChildren(zk, servicePath);
            List<ProviderInfo> providers = new ArrayList<>();
            List<String> invalidUrls = new ArrayList<>();
            
            for (String url : providerUrls) {
                ProviderInfo provider = parseProviderUrl(url);
                if (provider != null) {
                    providers.add(provider);
                } else {
                    invalidUrls.add(url);
                }
            }
            
            if (!invalidUrls.isEmpty()) {
                System.err.println("Warning: Found " + invalidUrls.size() + " invalid provider URLs");
            }
            
            return providers;
        } catch (Exception e) {
            throw new IOException("Failed to get providers for service " + serviceName + ": " + 
                                e.getMessage(), e);
        } finally {
            if (zk != null) {
                try {
                    zk.close();
                } catch (Exception e) {
                    // 忽略关闭错误
                }
            }
        }
    }
    
    /**
     * 连接ZooKeeper
     */
    private static ZooKeeper connectZooKeeper() throws IOException, InterruptedException {
        final CountDownLatch connectedLatch = new CountDownLatch(1);
        String zkConnectionString = getConfig("zookeeper.connection.string", "127.0.0.1:2181");
        int sessionTimeout = getIntConfig("zookeeper.session.timeout", "5000");
        
        try {
            ZooKeeper zk = new ZooKeeper(zkConnectionString, sessionTimeout, new Watcher() {
                @Override
                public void process(WatchedEvent event) {
                    if (event.getState() == Event.KeeperState.SyncConnected) {
                        connectedLatch.countDown();
                    } else if (event.getState() == Event.KeeperState.Expired) {
                        System.err.println("ZooKeeper session expired");
                    } else if (event.getState() == Event.KeeperState.Disconnected) {
                        System.err.println("Disconnected from ZooKeeper");
                    }
                }
            });
            
            if (!connectedLatch.await(sessionTimeout, TimeUnit.MILLISECONDS)) {
                zk.close();
                throw new RuntimeException("Failed to connect to ZooKeeper at " + zkConnectionString + 
                                         " within " + sessionTimeout + "ms. Please check:");
            }
            
            return zk;
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to ZooKeeper at " + zkConnectionString + 
                                     ": " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取子节点
     */
    private static List<String> getChildren(ZooKeeper zk, String path) throws InterruptedException, IOException {
        try {
            Stat stat = zk.exists(path, false);
            if (stat == null) {
                throw new RuntimeException("Service path not found: " + path);
            }
            
            return zk.getChildren(path, false);
        } catch (Exception e) {
            throw new IOException("Failed to get children for path " + path + ": " + e.getMessage(), e);
        }
    }
    
    /**
     * 解析提供者URL
     * URL格式: dubbo://host:port/service?...
     */
    private static ProviderInfo parseProviderUrl(String url) {
        try {
            // URL解码
            String decodedUrl = java.net.URLDecoder.decode(url, "UTF-8");
            
            if (!decodedUrl.startsWith("dubbo://")) {
                return null;
            }
            
            String[] parts = decodedUrl.substring(8).split("/");
            if (parts.length == 0) {
                return null;
            }
            
            String[] hostPort = parts[0].split(":");
            if (hostPort.length != 2) {
                return null;
            }
            
            return new ProviderInfo(hostPort[0], Integer.parseInt(hostPort[1]));
        } catch (Exception e) {
            return null;
        }
    }
    
    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java ServiceDiscovery <serviceName>");
            System.exit(1);
        }
        
        String serviceName = args[1];
        ProviderInfo provider = getFirstProvider(serviceName);
        System.out.println(provider.getHost() + ":" + provider.getPort());
    }
}