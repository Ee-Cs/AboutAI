package kp;

import kp.clients.redis.RedisResearch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandles;

/**
 * Redis research application.
 */
public class Application {
    private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /**
     * The primary entry point for launching the application.
     *
     * @param args the arguments
     */
    public static void main(String[] args) {

        final String arg = args != null && args.length > 0 ? args[0] : "";
        final boolean selectionFlag = true;
        switch (arg) {
            case "RED_01":
                RedisResearch.indexAndQueryVectors(selectionFlag);
                break;
            case "RED_02":
                RedisResearch.indexAndQueryEmbeddings();
                break;
            default:
                logger.warn("main(): default case");
                break;
        }
    }
}
