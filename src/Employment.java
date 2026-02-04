/**
 * Represents an active employment relationship between a customer and a
 * freelancer. Immutable once created, capturing the service type at the time of
 * employment.
 */
public class Employment {
    final Customer customer;
    final Freelancer freelancer;
    final Config.Services service;

    /**
     * Creates a new employment relationship.
     * 
     * @param customer the customer hiring the freelancer
     * @param freelancer the freelancer being hired
     */
    public Employment(Customer customer, Freelancer freelancer) {
        this.customer = customer;
        this.freelancer = freelancer;
        this.service = freelancer.getCurrentService();
    }
}
