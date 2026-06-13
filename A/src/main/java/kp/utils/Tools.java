package kp.utils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * The tools.
 */
public class Tools {
    /**
     * Helper method to fetch environment variables or return a default value.
     */
    public static String getEnvOrDefault(String key, String defaultValue) {
        return Optional.ofNullable(key).map(System::getenv)
                .filter(Predicate.not(String::isBlank)).orElse(defaultValue);
    }

    /**
     * Performs a sleep using this timeout value.
     *
     * @param timeout the timeout
     */
    public static void sleep(int timeout) {
        try {
            TimeUnit.SECONDS.sleep(timeout);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Takes the float array that the embedding model returns and encodes it as a byte string.
     *
     * @param floatArray the float array
     * @return the byte string
     */
    public static byte[] floatsToByteString(float[] floatArray) {

        final byte[] bytes = new byte[Float.BYTES * floatArray.length];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().put(floatArray);
        return bytes;
    }
}
