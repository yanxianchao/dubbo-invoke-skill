import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class ServiceDiscovery {
    private static String ZK_CONNECTION = System.getProperty("zookeeper.connection", "127.0.0.1:2181");
    private static int SESSION_TIMEOUT = 5000;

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

    public static ProviderInfo getFirstProvider(String serviceName) throws IOException, InterruptedException {
        ZooKeeper zk = null;
        try {
            zk = connectZooKeeper();
            String servicePath = "/dubbo/" + serviceName + "/providers";
            List<String> providerUrls = getChildren(zk, servicePath);
            if (providerUrls.isEmpty()) {
                throw new RuntimeException("No providers found for service: " + serviceName);
            }
            return parseProviderUrl(providerUrls.get(0));
        } finally {
            if (zk != null) {
                try { zk.close(); } catch (Exception e) {}
            }
        }
    }

    private static ZooKeeper connectZooKeeper() throws IOException, InterruptedException {
        final CountDownLatch latch = new CountDownLatch(1);
        ZooKeeper zk = new ZooKeeper(ZK_CONNECTION, SESSION_TIMEOUT, event -> {
            if (event.getState() == Watcher.Event.KeeperState.SyncConnected) {
                latch.countDown();
            }
        });
        if (!latch.await(SESSION_TIMEOUT, TimeUnit.MILLISECONDS)) {
            zk.close();
            throw new RuntimeException("Failed to connect to ZooKeeper at " + ZK_CONNECTION);
        }
        return zk;
    }

    private static List<String> getChildren(ZooKeeper zk, String path) throws IOException {
        try {
            return zk.getChildren(path, false);
        } catch (Exception e) {
            throw new IOException("Failed to get children for " + path + ": " + e.getMessage());
        }
    }

    private static ProviderInfo parseProviderUrl(String url) {
        try {
            String decoded = java.net.URLDecoder.decode(url, "UTF-8");
            if (!decoded.startsWith("dubbo://")) return null;
            String[] parts = decoded.substring(8).split("/");
            String[] hostPort = parts[0].split(":");
            if (hostPort.length != 2) return null;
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
        ProviderInfo provider = getFirstProvider(args[0]);
        System.out.println(provider.getHost() + ":" + provider.getPort());
    }
}
