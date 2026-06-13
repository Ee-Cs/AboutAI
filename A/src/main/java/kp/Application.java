package kp;

import kp.clients.redis.RedisResearch;

/**
 * AI research application.
 */
public class Application {
    /**
     * The primary entry point for launching the application.
     *
     * @param args the arguments
     */
    public static void main(String[] args) {

        final String arg = args != null && args.length > 0 ? args[0] : "";
        switch (arg) {
            case "RED_01":
                RedisResearch.indexAndQueryVectors();
                break;
            case "RED_02":
                RedisResearch.indexAndQueryEmbeddings();
                break;
            default:
                break;
        }
    }
}
