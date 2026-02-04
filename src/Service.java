/**
 * Main service orchestrator for the GigMatch Pro platform. Routes requests to
 * appropriate service modules and manages system lifecycle.
 */
public class Service {
    final EmploymentService employmentService;
    final CustomerService customerService;
    final FreelancerService freelancerService;
    final Database database;
    final EventBridge eventBridge;

    /**
     * Initializes all service modules and their dependencies.
     */
    public Service() {
        this.database = new Database();
        this.eventBridge = new EventBridge(this.database);
        this.freelancerService = new FreelancerService(this.database, this.eventBridge);
        this.customerService = new CustomerService(this.database, this.eventBridge);
        this.employmentService = new EmploymentService(this.database, this.eventBridge, this.freelancerService, this.customerService);
    }

    /**
     * Routes command requests to appropriate service handlers.
     * 
     * @param args command arguments with endpoint and parameters
     * @return formatted response string
     */
    public String requestHandler(String args[]) {
        String endpoint = args[0];

        switch (endpoint) {
        case "register_customer" -> {
            CustomerService.RegisterCustomerDto dto = this.customerService.new RegisterCustomerDto(args);
            Response sResponse = this.customerService.registerCustomer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "register_freelancer" -> {
            try {
                FreelancerService.RegisterFreelancerDto dto = this.freelancerService.new RegisterFreelancerDto(args);
                Response sResponse = this.freelancerService.registerFreelancer(dto);
                if (sResponse.isError()) return sResponse.generateErrorResponse();
                return sResponse.message();
            } catch (IllegalArgumentException e) {
                return "Some error occurred in register_freelancer.";
            }
        }

        case "employ_freelancer" -> {
            EmploymentService.EmployFreelancerDto dto = this.employmentService.new EmployFreelancerDto(args);
            Response sResponse = this.employmentService.employFreelancer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "request_job" -> {
            try {
                EmploymentService.FindEligibleFreelancersDto dto = this.employmentService.new FindEligibleFreelancersDto(args);
                Response sResponse = this.employmentService.findEligibleFreelancers(dto);
                if (sResponse.isError()) return sResponse.generateErrorResponse();
                return sResponse.message();
            } catch (IllegalArgumentException e) {
                return "Some error occurred in request_job.";
            }
        }

        case "complete_and_rate" -> {
            EmploymentService.CompleteAndRateDto dto = this.employmentService.new CompleteAndRateDto(args);
            Response sResponse = this.employmentService.completeAndRate(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "cancel_by_customer" -> {
            EmploymentService.CancelEmploymentDto dto = this.employmentService.new CancelEmploymentDto(args);
            Response sResponse = this.employmentService.cancelEmployment(dto, Config.UserTypes.CUSTOMER);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "query_freelancer" -> {
            FreelancerService.QueryFreelancerDto dto = this.freelancerService.new QueryFreelancerDto(args);
            Response sResponse = this.freelancerService.queryFreelancer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "query_customer" -> {
            CustomerService.QueryCustomerDto dto = this.customerService.new QueryCustomerDto(args);
            Response sResponse = this.customerService.queryCustomer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "blacklist" -> {
            CustomerService.BlacklistFreelancerDto dto = this.customerService.new BlacklistFreelancerDto(args);
            Response sResponse = this.customerService.blacklistFreelancer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "change_service" -> {
            FreelancerService.ChangeServiceDto dto = this.freelancerService.new ChangeServiceDto(args);
            Response sResponse = this.freelancerService.changeService(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "unblacklist" -> {
            CustomerService.UnblacklistFreelancerDto dto = this.customerService.new UnblacklistFreelancerDto(args);
            Response sResponse = this.customerService.unblacklistFreelancer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "update_skill" -> {
            FreelancerService.UpdateSkillDto dto = this.freelancerService.new UpdateSkillDto(args);
            Response sResponse = this.freelancerService.updateSkill(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }

        case "cancel_by_freelancer" -> {
            FreelancerService.CancelByFreelancerDto dto = this.freelancerService.new CancelByFreelancerDto(args);
            Response sResponse = this.freelancerService.cancelByFreelancer(dto);
            if (sResponse.isError()) return sResponse.generateErrorResponse();
            return sResponse.message();
        }
        case "simulate_month" -> {
            Config.currentMonthIndex++;
            String result = this.eventBridge.simulateMonth();
            return result;
        }
        default -> {
            return "default_response";
        }
        }
    }

}
