package kp.clients.redis.models;

/**
 * Capsule
 *
 * @param employee the employee
 * @param vectorDistance the vector distance score
 */
public record Capsule(Employee employee, Double vectorDistance) {
}
