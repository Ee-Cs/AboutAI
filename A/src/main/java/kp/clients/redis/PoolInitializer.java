package kp.clients.redis;

import kp.utils.Tools;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.RedisClient;

import java.time.Duration;

/**
 * Redis pool initialization.
 */
public class PoolInitializer {
    /**
     * Creates and configures {@link RedisClient}.
     *
     * @return the Redis client
     */
    public static RedisClient createClient() {

        final String host = Tools.getEnvOrDefault("REDIS_HOST", "localhost");
        final int port = Integer.parseInt(Tools.getEnvOrDefault("REDIS_PORT", "6379"));
        final ConnectionPoolConfig poolConfig = new ConnectionPoolConfig();
        poolConfig.setMaxTotal(10);
        poolConfig.setMaxIdle(5);
        poolConfig.setMinIdle(2);
        poolConfig.setMaxWait(Duration.ofSeconds(30));
        return RedisClient.builder().hostAndPort(host, port).poolConfig(poolConfig).build();
    }
}
