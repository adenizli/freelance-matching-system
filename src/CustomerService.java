/**
 * Service layer for managing customer-related operations. Handles customer
 * registration, queries, blacklisting, and task cancellations.
 */
public class CustomerService {
    final Database db;
    final EventBridge eventBridge;

    /**
     * Creates a new CustomerService with the specified database and event bridge.
     * 
     * @param db the database instance for data persistence
     * @param eventBridge the event bridge for scheduling deferred operations
     */
    public CustomerService(Database db, EventBridge eventBridge) {
        this.db = db;
        this.eventBridge = eventBridge;
    }

    /**
     * Data transfer object for customer registration requests.
     */
    public class RegisterCustomerDto {
        final String id;

        /**
         * Constructs a RegisterCustomerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public RegisterCustomerDto(String[] args) {
            this.id = args[1];
        }
    }

    /**
     * Registers a new customer in the system.
     * 
     * @param dto the registration data transfer object
     * @return Response indicating success or failure
     */
    public Response registerCustomer(RegisterCustomerDto dto) {
        if (this.db.doesIdExist(dto.id)) return new Response("register_customer", true, "id already exists");

        Customer customerModel = new Customer(dto);
        this.db.insertCustomer(customerModel);

        return new Response("register_customer", false, "registered customer " + dto.id);
    }

    /**
     * Data transfer object for blacklist requests.
     */
    public class BlacklistFreelancerDto {
        final String customerId;
        final String freelancerId;

        /**
         * Constructs a BlacklistFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public BlacklistFreelancerDto(String[] args) {
            this.customerId = args[1];
            this.freelancerId = args[2];
        }
    }

    /**
     * Blacklists a freelancer for a customer.
     * 
     * @param dto the blacklist data transfer object
     * @return Response indicating success or failure
     */
    public Response blacklistFreelancer(BlacklistFreelancerDto dto) {
        Customer c = this.db.findCustomerById(dto.customerId);
        Freelancer f = this.db.findFreelancerById(dto.freelancerId);

        if (c == null || f == null) {
            return new Response("blacklist", true, "customer or freelancer not found");
        }

        if (c.blacklistedFreelancers.find(f.id) != null) {
            return new Response("blacklist", true, "freelancer already blacklisted");
        }

        c.blacklistFreelancer(f);

        StringBuilder message = new StringBuilder();
        message.append(c.id).append(" blacklisted ").append(f.id);
        return new Response("blacklist", false, message.toString());
    }

    /**
     * Data transfer object for unblacklist requests.
     */
    public class UnblacklistFreelancerDto {
        final String customerId;
        final String freelancerId;

        /**
         * Constructs an UnblacklistFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public UnblacklistFreelancerDto(String[] args) {
            this.customerId = args[1];
            this.freelancerId = args[2];
        }
    }

    /**
     * Removes a freelancer from a customer's blacklist.
     * 
     * @param dto the unblacklist data transfer object
     * @return Response indicating success or failure
     */
    public Response unblacklistFreelancer(UnblacklistFreelancerDto dto) {
        Customer c = this.db.findCustomerById(dto.customerId);
        Freelancer f = this.db.findFreelancerById(dto.freelancerId);

        if (c == null || f == null) {
            return new Response("unblacklist", true, "customer or freelancer not found");
        }

        if (c.blacklistedFreelancers.find(f.id) == null) {
            return new Response("unblacklist", true, "freelancer not blacklisted");
        }

        c.unblacklistFreelancer(f);

        StringBuilder message = new StringBuilder();
        message.append(c.id).append(" unblacklisted ").append(f.id);
        return new Response("unblacklist", false, message.toString());
    }

    /**
     * Data transfer object for customer query requests.
     */
    public class QueryCustomerDto {
        final String customerId;

        /**
         * Constructs a QueryCustomerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public QueryCustomerDto(String[] args) {
            this.customerId = args[1];
        }
    }

    /**
     * Queries detailed information about a customer.
     * 
     * @param dto the query data transfer object
     * @return Response containing customer details or error message
     */
    public Response queryCustomer(QueryCustomerDto dto) {
        Customer c = this.db.findCustomerById(dto.customerId);

        if (c == null) {
            return new Response("query_customer", true, "customer not found");
        }

        StringBuilder message = new StringBuilder();
        message.append(c.id).append(": total spent: $").append(c.totalSpending).append(", loyalty tier: ").append(c.getLoyaltyTier())
                .append(", blacklisted freelancer count: ").append(c.getBlacklistedFreelancerCount()).append(", total employment count: ")
                .append(c.totalEmploymentCount);

        return new Response("query_customer", false, message.toString());
    }

    /**
     * Handles customer-side task cancellation logic.
     * 
     * @param c the customer cancelling the task
     * @param e the employment being cancelled
     * @param requester the user type initiating the cancellation
     */
    public void cancelTask(Customer c, Employment e, Config.UserTypes requester) {
        if (requester == Config.UserTypes.CUSTOMER) {
            c.applyCancellationPenalty();
            this.eventBridge.notifyCustomerSpendingChange(c);
        }

        c.removeEmployment(e);
    }
}
