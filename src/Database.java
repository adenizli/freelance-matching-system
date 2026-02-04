/**
 * Central database for managing customers, freelancers, and service-specific
 * task queues. Uses hash tables for O(1) lookups and priority queues for
 * efficient freelancer matching.
 */
public class Database {
    private final HashTable<Customer> customers;
    private final HashTable<Freelancer> freelancers;
    private final PriorityQueue<Freelancer>[] freelancerQueue;
    private final int serviceCount;

    /**
     * Initializes the database with empty hash tables and priority queues for each
     * service.
     */
    public Database() {
        this.serviceCount = Config.Services.values().length;
        this.freelancerQueue = new PriorityQueue[this.serviceCount];
        this.freelancers = new HashTable<>(HashTable.HashingMethods.OpenHashing);
        this.customers = new HashTable<>(HashTable.HashingMethods.OpenHashing);

        initFreelancerQueue();
    }

    /**
     * Initializes priority queues for each service type.
     */
    private void initFreelancerQueue() {
        for (int i = 0; i < serviceCount; i++) {
            if (freelancerQueue[i] == null) freelancerQueue[i] = new PriorityQueue<>(1);
        }
    }

    /**
     * Inserts a customer into the database.
     * 
     * @param c the customer to insert
     */
    public void insertCustomer(Customer c) {
        this.customers.insert(c.id, c);
    }

    /**
     * Finds a customer by ID.
     * 
     * @param id the customer ID
     * @return the customer, or null if not found
     */
    public Customer findCustomerById(String id) {
        return this.customers.find(id);
    }

    /**
     * Inserts a freelancer into the database.
     * 
     * @param f the freelancer to insert
     */
    public void insertFreelancer(Freelancer f) {
        this.freelancers.insert(f.id, f);
    }

    /**
     * Calculates priority score for queue insertion.
     * 
     * @param f the freelancer
     * @return array containing the composite score
     */
    public int[] calculateSkillPoints(Freelancer f) {
        int compositeScore = f.calculateCompositeScore();
        return new int[] { compositeScore };
    }

    /**
     * Inserts a freelancer into their current service's task queue.
     * 
     * @param f the freelancer to insert
     */
    public void insertFreelancerToTaskQueue(Freelancer f) {
        this.insertFreelancerToTaskQueue(f, f.getCurrentService());
    }

    /**
     * Inserts a freelancer into a specific service's task queue if eligible.
     * 
     * @param f the freelancer to insert
     * @param service the target service queue
     */
    public void insertFreelancerToTaskQueue(Freelancer f, Config.Services service) {
        if (f.getCurrentService() != service || f.isPlatformBanned() || !f.isFreelancerAvailable()) {
            return;
        }

        int[] scores = this.calculateSkillPoints(f);
        this.freelancerQueue[Config.transformServiceToIndex(service)].insert(scores, f);
    }

    /**
     * Updates a freelancer's position in the queue after score changes.
     * 
     * @param f the freelancer whose position should be updated
     */
    public void updateFreelancerOrder(Freelancer f) {
        int[] scores = this.calculateSkillPoints(f);
        PriorityQueue<Freelancer> queue = this.freelancerQueue[Config.transformServiceToIndex(f.getCurrentService())];
        queue.handleIndexUpdate(f.getCurrentIndex(), scores);
    }

    /**
     * Inserts a freelancer into the appropriate task queue or updates their
     * position if already present.
     * 
     * @param f the freelancer to requeue
     */
    public void requeueFreelancer(Freelancer f) {
        if (f.getCurrentIndex() == -1) {
            this.insertFreelancerToTaskQueue(f);
        } else {
            this.updateFreelancerOrder(f);
        }
    }

    /**
     * Removes a freelancer from their service's task queue.
     * 
     * @param f the freelancer to remove
     */
    public void removeFreelancerFromTaskQueue(Freelancer f) {
        PriorityQueue<Freelancer> queue = this.freelancerQueue[Config.transformServiceToIndex(f.getCurrentService())];
        queue.removeByIndex(f.getCurrentIndex());
    }

    /**
     * Finds a freelancer by ID.
     * 
     * @param id the freelancer ID
     * @return the freelancer, or null if not found
     */
    public Freelancer findFreelancerById(String id) {
        return this.freelancers.find(id);
    }

    /**
     * Checks if an ID is already in use by a customer or freelancer.
     * 
     * @param id the ID to check
     * @return true if the ID exists, false otherwise
     */
    public boolean doesIdExist(String id) {
        return this.customers.find(id) != null || this.freelancers.find(id) != null;
    }

    /**
     * Gets the priority queue for a specific service.
     * 
     * @param service the service type
     * @return the priority queue for that service
     */
    public PriorityQueue<Freelancer> getFreelancerQueueByService(Config.Services service) {
        return this.freelancerQueue[Config.transformServiceToIndex(service)];
    }
}