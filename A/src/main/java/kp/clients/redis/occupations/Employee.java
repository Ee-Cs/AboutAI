package kp.clients.redis.occupations;

/**
 * Employee
 *
 * @param firstName  the first name
 * @param lastName   the last name
 * @param occupation the occupation
 * @param country    the country
 * @param city       the city
 */
public record Employee(String firstName, String lastName, String occupation, String country, String city) {
}