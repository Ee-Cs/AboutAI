package kp.clients.redis.models;

/**
 * The capsule with an employee and its score.
 * <p>
 * The score flag values:
 *     <ul>
 *         <li>true - score is the vector distance score</li>
 *         <li>false - score is the similarity score</li>
 *     </ul>
 * </p>
 *
 * @param employee the employee
 * @param score    the score
 * @param flag     the score flag
 */
public record Capsule(Employee employee, Double score, boolean flag) {
}
