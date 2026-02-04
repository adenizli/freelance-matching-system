import java.util.ArrayList;

/**
 * Service layer for managing employment relationships between customers and
 * freelancers. Handles freelancer employment, job requests, task completion,
 * and cancellations.
 */
public class EmploymentService {
    final Database db;
    final EventBridge eventBridge;
    final FreelancerService freelancerService;
    final CustomerService customerService;

    /**
     * Creates a new EmploymentService with required dependencies.
     * 
     * @param db the database instance
     * @param eb the event bridge for month-end processing
     * @param freelancerService the freelancer service
     * @param customerService the customer service
     */
    public EmploymentService(Database db, EventBridge eb, FreelancerService freelancerService, CustomerService customerService) {
        this.db = db;
        this.eventBridge = eb;
        this.freelancerService = freelancerService;
        this.customerService = customerService;
    }

    /**
     * Data transfer object for direct employment requests.
     */
    public class EmployFreelancerDto {
        final String customerId;
        final String freelancerId;

        /**
         * Constructs an EmployFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public EmployFreelancerDto(String[] args) {
            this.customerId = args[1];
            this.freelancerId = args[2];
        }
    }

    /**
     * Directly employs a specific freelancer for a customer.
     * 
     * @param dto the employment data transfer object
     * @return Response indicating success or failure
     */
    public Response employFreelancer(EmployFreelancerDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);
        Customer customer = this.db.findCustomerById(dto.customerId);

        if (customer == null || freelancer == null) {
            return new Response("employ_freelancer", true, "customer or freelancer not found");
        }

        if (!freelancer.isFreelancerAvailable()) {
            return new Response("employ_freelancer", true, "freelancer not available");
        }

        if (customer.blacklistedFreelancers.find(freelancer.id) != null) {
            return new Response("employ_freelancer", true, "freelancer is blacklisted");
        }

        if (freelancer.isPlatformBanned()) {
            return new Response("employ_freelancer", true, "freelancer is platform banned");
        }

        this.createEmployment(customer, freelancer);

        String serviceString = Config.transformServiceTitleToText(freelancer.getCurrentService());
        StringBuilder message = new StringBuilder();
        message.append(dto.customerId).append(" employed ").append(dto.freelancerId).append(" for ").append(serviceString);
        return new Response("employ_freelancer", false, message.toString());
    }

    /**
     * Data transfer object for job request operations.
     */
    public class FindEligibleFreelancersDto {
        final String customerId;
        final Config.Services service;
        final int quantity;
        final String serviceText;

        /**
         * Constructs a FindEligibleFreelancersDto from command arguments.
         * 
         * @param args command arguments array
         * @throws IllegalArgumentException if service type or quantity is invalid
         */
        public FindEligibleFreelancersDto(String[] args) {
            this.customerId = args[1];
            this.serviceText = args[2];
            this.service = Config.transformServiceToEnum(this.serviceText);

            if (this.service == null) {
                throw new IllegalArgumentException("invalid service type");
            }

            if (args.length > 3) {
                try {
                    this.quantity = Integer.parseInt(args[3]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("invalid quantity");
                }
            } else {
                this.quantity = 1;
            }

            if (this.quantity <= 0) {
                throw new IllegalArgumentException("invalid quantity");
            }
        }
    }

    /**
     * Finds eligible freelancers for a service and auto-employs the best one.
     * 
     * @param dto the request data transfer object
     * @return Response listing eligible freelancers and confirming employment
     */
    public Response findEligibleFreelancers(FindEligibleFreelancersDto dto) {
        Customer customer = this.db.findCustomerById(dto.customerId);
        if (customer == null) {
            return new Response("request_job", true, "customer not found");
        }

        PriorityQueue<Freelancer> freelancerQueue = this.db.getFreelancerQueueByService(dto.service);
        ArrayList<Freelancer> eligibleFreelancers = new ArrayList<>();
        ArrayList<Freelancer> extractedFreelancers = new ArrayList<>();

        while (eligibleFreelancers.size() < dto.quantity) {
            Freelancer f = freelancerQueue.peekMax();
            if (f == null) break;

            extractedFreelancers.add(f);

            if (customer.blacklistedFreelancers.find(f.id) != null) continue;
            if (f.getCurrentService() != dto.service) continue;
            if (f.isPlatformBanned()) continue;
            if (!f.isFreelancerAvailable()) continue;

            eligibleFreelancers.add(f);
        }

        if (eligibleFreelancers.isEmpty()) {
            for (Freelancer f : extractedFreelancers) {
                this.db.insertFreelancerToTaskQueue(f, dto.service);
            }
            return new Response("request_job", false, "no freelancers available");
        }

        this.createEmployment(customer, eligibleFreelancers.get(0));

        for (Freelancer f : extractedFreelancers) {
            this.db.insertFreelancerToTaskQueue(f, dto.service);
        }

        String serviceString = Config.transformServiceTitleToText(dto.service);
        StringBuilder eligibleFreelancersString = new StringBuilder();
        eligibleFreelancersString.append("available freelancers for ").append(serviceString).append(" (top ").append(dto.quantity)
                .append("):").append(System.lineSeparator());

        for (int i = 0; i < eligibleFreelancers.size(); i++) {
            Freelancer f = eligibleFreelancers.get(i);
            eligibleFreelancersString.append(f.id).append(" - composite: ").append(f.calculateCompositeScore()).append(", price: ")
                    .append(f.getPrice()).append(", rating: ").append(f.getRatingForDisplay());
            if (i < eligibleFreelancers.size() - 1) {
                eligibleFreelancersString.append(System.lineSeparator());
            }
        }

        eligibleFreelancersString.append(System.lineSeparator()).append("auto-employed best freelancer: ")
                .append(eligibleFreelancers.get(0).id).append(" for customer ").append(dto.customerId);

        return new Response("request_job", false, eligibleFreelancersString.toString());
    }

    /**
     * Data transfer object for task completion requests.
     */
    public class CompleteAndRateDto {
        final String freelancerId;
        final int rating;

        /**
         * Constructs a CompleteAndRateDto from command arguments.
         * 
         * @param args command arguments array
         */
        public CompleteAndRateDto(String[] args) {
            this.freelancerId = args[1];
            this.rating = Integer.parseInt(args[2]);
        }
    }

    /**
     * Completes a task and rates the freelancer's performance. Triggers skill
     * upgrades for high ratings and burnout checks if applicable.
     * 
     * @param dto the completion data transfer object
     * @return Response indicating success or failure
     */
    public Response completeAndRate(CompleteAndRateDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);

        if (freelancer == null) {
            return new Response("complete_and_rate", true, "freelancer not found or not employed");
        }

        Employment employment = freelancer.getCurrentEmployment();
        if (employment == null) {
            return new Response("complete_and_rate", true, "freelancer not found or not employed");
        }

        if (dto.rating < 0 || dto.rating > 5) {
            return new Response("complete_and_rate", true, "invalid rating");
        }

        Customer customer = employment.customer;

        this.freelancerService.completeTask(freelancer, dto.rating);

        if (dto.rating >= 4) this.freelancerService.upgradeSkills(freelancer);

        customer.removeEmployment(employment);
        customer.increaseTotalSpending(freelancer.getPrice());
        this.eventBridge.notifyCustomerSpendingChange(customer);

        if (freelancer.getNumberOfCompletedTasksInMonth() >= 5 && !freelancer.isQueuedForBurnoutCheckThisMonth()) {
            this.eventBridge.queueFreelancerForBurnoutCheck(freelancer);
            freelancer.setQueuedForBurnoutCheckThisMonth(true);
        }

        this.db.requeueFreelancer(freelancer);

        StringBuilder message = new StringBuilder();
        message.append(freelancer.id).append(" completed job for ").append(customer.id).append(" with rating ").append(dto.rating);
        return new Response("complete_and_rate", false, message.toString());
    }

    /**
     * Data transfer object for cancellation requests.
     */
    public class CancelEmploymentDto {
        final String customerId;
        final String freelancerId;

        /**
         * Constructs a CancelEmploymentDto from command arguments.
         * 
         * @param args command arguments array
         */
        public CancelEmploymentDto(String[] args) {
            this.customerId = args[1];
            this.freelancerId = args[2];
        }
    }

    /**
     * Cancels an active employment by customer request.
     * 
     * @param dto the cancellation data transfer object
     * @param requester the user type initiating the cancellation
     * @return Response indicating success or failure
     */
    public Response cancelEmployment(CancelEmploymentDto dto, Config.UserTypes requester) {
        Freelancer f = this.db.findFreelancerById(dto.freelancerId);
        if (f == null) return new Response("cancel_by_customer", true, "freelancer not found");

        Employment e = f.getCurrentEmployment();
        if (e == null) return new Response("cancel_by_customer", true, "no active employment");

        Customer c = this.db.findCustomerById(dto.customerId);
        if (c == null || e.customer != c) {
            return new Response("cancel_by_customer", true, "customer not found");
        }

        this.customerService.cancelTask(c, e, requester);
        this.freelancerService.cancelTask(f, requester);

        StringBuilder message = new StringBuilder();
        message.append("cancelled by customer: ").append(dto.customerId).append(" cancelled ").append(dto.freelancerId);
        return new Response("cancel_by_customer", false, message.toString());
    }

    /**
     * Creates an employment relationship between customer and freelancer.
     * 
     * @param customer the customer hiring
     * @param freelancer the freelancer being hired
     */
    private void createEmployment(Customer customer, Freelancer freelancer) {
        Employment employment = new Employment(customer, freelancer);
        freelancer.setActiveEmployment(employment);
        customer.addEmployment(employment);
    }

    /**
     * Checks if a freelancer meets skill requirements for a service.
     * 
     * @param f the freelancer to check
     * @param service the service type
     * @return true if freelancer meets all skill requirements
     */
    private boolean isFreelancerEligible(Freelancer f, Config.Services service) {
        int[] skillPoints = f.getSkillPoints();
        int[] requiredSkillPoints = Config.getSkillRequirements(service);

        for (int i = 0; i < skillPoints.length; i++) {
            if (skillPoints[i] < requiredSkillPoints[i]) return false;
        }

        return true;
    }
}
