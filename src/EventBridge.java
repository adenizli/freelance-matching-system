/**
 * Event bridge for managing month-end deferred operations. Queues service
 * changes, loyalty updates, and burnout checks to be processed at month end.
 */
public class EventBridge {
    final Queue<ChangeOfServiceEvent> changeOfServiceQueue;
    final Queue<Customer> customersToUpdateLoyaltyQueue;
    final Queue<Freelancer> freelancersBurnedOutThisMonth;
    final Database db;

    /**
     * Creates a new EventBridge with the specified database.
     * 
     * @param db the database instance
     */
    public EventBridge(Database db) {
        this.changeOfServiceQueue = new Queue<>();
        this.customersToUpdateLoyaltyQueue = new Queue<>();
        this.freelancersBurnedOutThisMonth = new Queue<>();
        this.db = db;
    }

    /**
     * Internal event object for scheduled service changes.
     */
    private class ChangeOfServiceEvent {
        final Freelancer freelancer;
        final Config.Services newService;
        final int newPrice;

        /**
         * Creates a new service change event.
         * 
         * @param freelancer the freelancer changing services
         * @param newService the new service type
         * @param newPrice the new price
         */
        public ChangeOfServiceEvent(Freelancer freelancer, Config.Services newService, int newPrice) {
            this.freelancer = freelancer;
            this.newService = newService;
            this.newPrice = newPrice;
        }
    }

    /**
     * Schedules a service change to be applied at month end.
     * 
     * @param freelancer the freelancer changing services
     * @param newService the new service type
     * @param newPrice the new price
     */
    public void scheduleChangeOfService(Freelancer freelancer, Config.Services newService, int newPrice) {
        this.changeOfServiceQueue.enqueue(new ChangeOfServiceEvent(freelancer, newService, newPrice));
    }

    /**
     * Queues a customer for loyalty tier update at month end.
     * 
     * @param customer the customer whose loyalty should be recalculated
     */
    public void notifyCustomerSpendingChange(Customer customer) {
        this.customersToUpdateLoyaltyQueue.enqueue(customer);
    }

    /**
     * Queues a freelancer for burnout check at month end.
     * 
     * @param freelancer the freelancer to check for burnout
     */
    public void queueFreelancerForBurnoutCheck(Freelancer freelancer) {
        this.freelancersBurnedOutThisMonth.enqueue(freelancer);
    }

    /**
     * Processes all queued month-end events including service changes, burnout
     * checks, and loyalty tier updates.
     * 
     * @return success message
     */
    public String simulateMonth() {
        // Process all queued service changes
        while (!this.changeOfServiceQueue.isEmpty()) {
            ChangeOfServiceEvent event = this.changeOfServiceQueue.dequeue();

            if (event.freelancer.getCurrentIndex() != -1) {
                this.db.removeFreelancerFromTaskQueue(event.freelancer);
            }

            event.freelancer.changeService(event.newService);
            event.freelancer.setPrice(event.newPrice);

            if (event.freelancer.isFreelancerAvailable()) {
                this.db.insertFreelancerToTaskQueue(event.freelancer);
            }
        }

        Queue<Freelancer> stillBurnedOut = new Queue<>();

        while (!this.freelancersBurnedOutThisMonth.isEmpty()) {
            Freelancer freelancer = this.freelancersBurnedOutThisMonth.dequeue();

            freelancer.updateBurnoutStatusAtMonthEnd();

            if (freelancer.isBurnout()) {
                stillBurnedOut.enqueue(freelancer);
            }

            this.db.requeueFreelancer(freelancer);
        }

        while (!stillBurnedOut.isEmpty()) {
            this.freelancersBurnedOutThisMonth.enqueue(stillBurnedOut.dequeue());
        }

        while (!this.customersToUpdateLoyaltyQueue.isEmpty()) {
            Customer customer = this.customersToUpdateLoyaltyQueue.dequeue();
            customer.updateLoyaltyTier();
        }

        return "month complete";
    }
}