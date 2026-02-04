/**
 * Service layer for managing freelancer-related operations. Handles freelancer
 * registration, queries, skill updates, service changes, and task
 * cancellations.
 */
public class FreelancerService {
    final Database db;
    final EventBridge eventBridge;

    /**
     * Creates a new FreelancerService with the specified database and event bridge.
     * 
     * @param db the database instance for data persistence
     * @param eventBridge the event bridge for scheduling deferred operations
     */
    public FreelancerService(Database db, EventBridge eventBridge) {
        this.db = db;
        this.eventBridge = eventBridge;
    }

    /**
     * Data transfer object for freelancer registration requests.
     */
    public class RegisterFreelancerDto {
        final String id;
        final Config.Services currentService;
        final int price;
        final int[] skillProfile;

        /**
         * Constructs a RegisterFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         * @throws IllegalArgumentException if service type, price, or skills are
         * invalid
         */
        public RegisterFreelancerDto(String[] args) {
            this.id = args[1];
            this.currentService = Config.transformServiceToEnum(args[2]);
            if (this.currentService == null) throw new IllegalArgumentException("Unknown service type: " + args[2]);

            this.price = Integer.parseInt(args[3]);
            if (this.price <= 0) throw new IllegalArgumentException("Invalid price");

            this.skillProfile = new int[5];
            this.skillProfile[0] = Integer.parseInt(args[4]);
            this.skillProfile[1] = Integer.parseInt(args[5]);
            this.skillProfile[2] = Integer.parseInt(args[6]);
            this.skillProfile[3] = Integer.parseInt(args[7]);
            this.skillProfile[4] = Integer.parseInt(args[8]);

            for (int i = 0; i < 5; i++) {
                if (this.skillProfile[i] < 0 || this.skillProfile[i] > 100) {
                    throw new IllegalArgumentException("Invalid skill value");
                }
            }
        }
    }

    /**
     * Registers a new freelancer in the system.
     * 
     * @param dto the registration data transfer object
     * @return Response indicating success or failure
     */
    public Response registerFreelancer(RegisterFreelancerDto dto) {
        if (this.db.doesIdExist(dto.id)) return new Response("register_freelancer", true, "id already exists");

        Freelancer freelancerModel = new Freelancer(dto);
        this.db.insertFreelancer(freelancerModel);
        this.db.insertFreelancerToTaskQueue(freelancerModel);

        return new Response("register_freelancer", false, "registered freelancer " + dto.id);
    }

    /**
     * Data transfer object for freelancer query requests.
     */
    public class QueryFreelancerDto {
        final String freelancerId;

        /**
         * Constructs a QueryFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public QueryFreelancerDto(String[] args) {
            this.freelancerId = args[1];
        }
    }

    /**
     * Queries detailed information about a freelancer.
     * 
     * @param dto the query data transfer object
     * @return Response containing freelancer details or error message
     */
    public Response queryFreelancer(QueryFreelancerDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);
        if (freelancer == null) {
            return new Response("query_freelancer", true, "freelancer not found");
        }

        StringBuilder output = new StringBuilder();
        output.append(dto.freelancerId).append(": ").append(freelancer.getCurrentService().name().toLowerCase()).append(", price: ")
                .append(freelancer.getPrice()).append(", rating: ").append(freelancer.getRatingForDisplay()).append(", completed: ")
                .append(freelancer.getNumberOfCompletedTasks()).append(", cancelled: ").append(freelancer.getNumberOfCanceledTasks())
                .append(", skills: (");

        int[] skills = freelancer.getSkillPoints();
        for (int i = 0; i < skills.length; i++) {
            output.append(skills[i]);
            if (i < skills.length - 1) {
                output.append(",");
            }
        }

        output.append("), available: ").append(freelancer.isFreelancerAvailable() ? "yes" : "no").append(", burnout: ")
                .append(freelancer.isBurnout() ? "yes" : "no");

        return new Response("query_freelancer", false, output.toString());
    }

    /**
     * Data transfer object for service change requests.
     */
    public class ChangeServiceDto {
        final String freelancerId;
        final Config.Services newService;
        final int newPrice;

        /**
         * Constructs a ChangeServiceDto from command arguments.
         * 
         * @param args command arguments array
         */
        public ChangeServiceDto(String[] args) {
            this.freelancerId = args[1];
            this.newService = Config.transformServiceToEnum(args[2]);
            this.newPrice = Integer.parseInt(args[3]);
        }
    }

    /**
     * Schedules a service change for a freelancer to be applied at month end.
     * 
     * @param dto the service change data transfer object
     * @return Response indicating whether the change was queued successfully
     */
    public Response changeService(ChangeServiceDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);
        if (freelancer == null) {
            return new Response("change_service", true, "freelancer not found");
        }

        if (dto.newService == null) {
            return new Response("change_service", true, "invalid service type");
        }

        if (dto.newPrice <= 0) {
            return new Response("change_service", true, "invalid price");
        }

        this.eventBridge.scheduleChangeOfService(freelancer, dto.newService, dto.newPrice);

        String oldServiceStr = Config.transformServiceTitleToText(freelancer.getCurrentService());
        String newServiceStr = Config.transformServiceTitleToText(dto.newService);
        StringBuilder message = new StringBuilder();
        message.append("service change for ").append(dto.freelancerId).append(" queued from ").append(oldServiceStr).append(" to ")
                .append(newServiceStr);
        return new Response("change_service", false, message.toString());
    }

    /**
     * Data transfer object for skill update requests.
     */
    public class UpdateSkillDto {
        final String freelancerId;
        final int[] skills;

        /**
         * Constructs an UpdateSkillDto from command arguments.
         * 
         * @param args command arguments array containing freelancer ID and 5 skill
         * values
         */
        public UpdateSkillDto(String[] args) {
            this.freelancerId = args[1];
            this.skills = new int[5];
            this.skills[0] = Integer.parseInt(args[2]);
            this.skills[1] = Integer.parseInt(args[3]);
            this.skills[2] = Integer.parseInt(args[4]);
            this.skills[3] = Integer.parseInt(args[5]);
            this.skills[4] = Integer.parseInt(args[6]);
        }
    }

    /**
     * Updates a freelancer's skill profile and reorders them in the task queue.
     * 
     * @param dto the skill update data transfer object
     * @return Response indicating success or failure
     */
    public Response updateSkill(UpdateSkillDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);
        if (freelancer == null) {
            return new Response("update_skill", true, "freelancer not found");
        }

        for (int skill : dto.skills) {
            if (skill < 0 || skill > 100) {
                return new Response("update_skill", true, "invalid skill value");
            }
        }

        freelancer.setSkillProfile(dto.skills);

        this.db.requeueFreelancer(freelancer);

        String serviceStr = Config.transformServiceTitleToText(freelancer.getCurrentService());
        StringBuilder message = new StringBuilder();
        message.append("updated skills of ").append(dto.freelancerId).append(" for ").append(serviceStr);
        return new Response("update_skill", false, message.toString());
    }

    /**
     * Data transfer object for freelancer-initiated cancellation requests.
     */
    public class CancelByFreelancerDto {
        final String freelancerId;

        /**
         * Constructs a CancelByFreelancerDto from command arguments.
         * 
         * @param args command arguments array
         */
        public CancelByFreelancerDto(String[] args) {
            this.freelancerId = args[1];
        }
    }

    /**
     * Handles a freelancer-initiated task cancellation. Applies skill penalties and
     * checks for platform ban.
     * 
     * @param dto the cancellation data transfer object
     * @return Response indicating cancellation status and potential platform ban
     */
    public Response cancelByFreelancer(CancelByFreelancerDto dto) {
        Freelancer freelancer = this.db.findFreelancerById(dto.freelancerId);
        if (freelancer == null) {
            return new Response("cancel_by_freelancer", true, "freelancer not found");
        }

        Employment currentEmployment = freelancer.getCurrentEmployment();
        if (currentEmployment == null) {
            return new Response("cancel_by_freelancer", true, "no active employment");
        }

        Customer customer = currentEmployment.customer;
        String customerId = customer.id;

        customer.removeEmployment(currentEmployment);
        this.cancelTask(freelancer, Config.UserTypes.FREELANCER);

        if (freelancer.shouldBePlatformBlacklisted()) {
            freelancer.setPlatformBanned(true);
            if (freelancer.getCurrentIndex() != -1) {
                this.db.removeFreelancerFromTaskQueue(freelancer);
            }
            StringBuilder message = new StringBuilder();
            message.append("cancelled by freelancer: ").append(dto.freelancerId).append(" cancelled ").append(customerId)
                    .append(System.lineSeparator()).append("platform banned freelancer: ").append(dto.freelancerId);
            return new Response("cancel_by_freelancer", false, message.toString());
        }

        StringBuilder message = new StringBuilder();
        message.append("cancelled by freelancer: ").append(dto.freelancerId).append(" cancelled ").append(customerId);
        return new Response("cancel_by_freelancer", false, message.toString());
    }

    /**
     * Upgrades a freelancer's skills based on service requirements. Primary skill
     * increases by 2, two secondary skills increase by 1.
     * 
     * @param freelancer the freelancer whose skills should be upgraded
     */
    public void upgradeSkills(Freelancer freelancer) {
        int[] serviceRequirements = Config.getSkillRequirements(freelancer.getCurrentService());
        int[] currentSkills = freelancer.getSkillPoints();

        int[] sortedIndices = new int[5];
        for (int i = 0; i < 5; i++) {
            sortedIndices[i] = i;
        }

        for (int i = 0; i < 5; i++) {
            for (int j = i + 1; j < 5; j++) {
                if (serviceRequirements[sortedIndices[j]] > serviceRequirements[sortedIndices[i]]
                        || (serviceRequirements[sortedIndices[j]] == serviceRequirements[sortedIndices[i]]
                                && sortedIndices[j] < sortedIndices[i])) {
                    int temp = sortedIndices[i];
                    sortedIndices[i] = sortedIndices[j];
                    sortedIndices[j] = temp;
                }
            }
        }

        int primaryIndex = sortedIndices[0];
        currentSkills[primaryIndex] = Math.min(100, currentSkills[primaryIndex] + 2);

        int secondaryIndex1 = sortedIndices[1];
        int secondaryIndex2 = sortedIndices[2];
        currentSkills[secondaryIndex1] = Math.min(100, currentSkills[secondaryIndex1] + 1);
        currentSkills[secondaryIndex2] = Math.min(100, currentSkills[secondaryIndex2] + 1);

        freelancer.setSkillProfile(currentSkills);
    }

    /**
     * Completes a task for a freelancer, updating their stats and making them
     * available.
     * 
     * @param freelancer the freelancer completing the task
     * @param rating the customer's rating (0-5)
     */
    public void completeTask(Freelancer freelancer, int rating) {
        freelancer.incrementNumberOfCompletedTasks();
        freelancer.addRating(rating);
        freelancer.setActiveEmployment(null);
    }

    /**
     * Cancels a task, applying appropriate penalties and updating queue position.
     * 
     * @param freelancer the freelancer whose task is being cancelled
     * @param requester the user type initiating the cancellation
     */
    public void cancelTask(Freelancer freelancer, Config.UserTypes requester) {
        if (requester == Config.UserTypes.FREELANCER) {
            freelancer.incrementNumberOfCanceledTasks();
            freelancer.addRating(0);

            int[] skillProfile = freelancer.getSkillPoints();
            for (int i = 0; i < 5; i++) {
                skillProfile[i] = Math.max(0, skillProfile[i] - 3);
            }

            freelancer.setSkillProfile(skillProfile);
        }

        freelancer.setActiveEmployment(null);

        this.db.requeueFreelancer(freelancer);
    }
}
