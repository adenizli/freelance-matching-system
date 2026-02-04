/**
 * Represents a freelancer in the GigMatch Pro platform. Tracks skills, ratings,
 * task history, burnout status, and employment state.
 */
public class Freelancer extends Indexable {
    final String id;
    private Config.Services currentService;
    private int price;
    private int[] skillProfile;
    private double rating;
    private int numberOfCompletedTasks;
    private int numberOfCanceledTasks;
    private boolean burnout;

    private int lastMonthIndex;
    private int numberOfCompletedTasksInMonth;
    private int numberOfCanceledTasksInMonth;
    private int burnoutStartMonth;

    private boolean isPermanentlyBanned;
    private boolean queuedForBurnoutCheckThisMonth;

    private Employment currentEmployment;

    /**
     * Creates a new freelancer with the specified attributes.
     * 
     * @param id the unique freelancer identifier
     * @param currentService the service type
     * @param price the hourly rate
     * @param skillProfile array of 5 skill values (0-100 each)
     */
    public Freelancer(String id, Config.Services currentService, int price, int[] skillProfile) {
        super(id);
        this.id = id;
        this.currentService = currentService;
        this.price = price;
        this.skillProfile = skillProfile;
        this.rating = 5.0; // Each newly registered freelancer has one rating of five stars
        this.numberOfCompletedTasks = 0;
        this.numberOfCanceledTasks = 0;
        this.burnout = false;
        this.numberOfCompletedTasksInMonth = 0;
        this.numberOfCanceledTasksInMonth = 0;
        this.burnoutStartMonth = -1; // -1 means not burned out
        this.isPermanentlyBanned = false;
        this.queuedForBurnoutCheckThisMonth = false;
        this.currentEmployment = null;
    }

    /**
     * Creates a new freelancer from a registration DTO.
     * 
     * @param dto the registration data transfer object
     */
    public Freelancer(FreelancerService.RegisterFreelancerDto dto) {
        this(dto.id, dto.currentService, dto.price, dto.skillProfile);
    }

    public int[] getSkillPoints() {
        return this.skillProfile;
    }

    public int getPrice() {
        return this.price;
    }

    public double getRating() {
        return this.rating;
    }

    public Config.Services getCurrentService() {
        return this.currentService;
    }

    public boolean isFreelancerAvailable() {
        return this.currentEmployment == null;
    }

    public boolean isBurnout() {
        return this.burnout;
    }

    public Employment getCurrentEmployment() {
        return this.currentEmployment;
    }

    public int getNumberOfCompletedTasks() {
        return this.numberOfCompletedTasks;
    }

    public int getNumberOfCanceledTasks() {
        return this.numberOfCanceledTasks;
    }

    public int getNumberOfCanceledTasksInMonth() {
        // Check if month has changed
        if (this.lastMonthIndex != Config.currentMonthIndex) {
            return 0;
        }
        return this.numberOfCanceledTasksInMonth;
    }

    public int getNumberOfCompletedTasksInMonth() {
        // Check if month has changed
        if (this.lastMonthIndex != Config.currentMonthIndex) {
            return 0;
        }
        return this.numberOfCompletedTasksInMonth;
    }

    public boolean shouldBePlatformBlacklisted() {
        return this.getNumberOfCanceledTasksInMonth() >= 5;
    }

    public boolean isPlatformBanned() {
        return this.isPermanentlyBanned;
    }

    public boolean isQueuedForBurnoutCheckThisMonth() {
        return this.queuedForBurnoutCheckThisMonth;
    }

    // ==================== SETTERS ====================

    public void setSkillProfile(int[] skillProfile) {
        this.skillProfile = skillProfile;
    }

    public void changeService(Config.Services newService) {
        Config.Services oldService = this.currentService;
        this.currentService = newService;
    }

    public void setQueuedForBurnoutCheckThisMonth(boolean queued) {
        this.queuedForBurnoutCheckThisMonth = queued;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public void setActiveEmployment(Employment employment) {
        this.currentEmployment = employment;
    }

    public void setBurnout(boolean burnout) {
        this.burnout = burnout;
    }

    public void setPlatformBanned(boolean banned) {
        this.isPermanentlyBanned = banned;
    }

    // Force month change - resets monthly counters if needed
    public void handleMonthChange() {
        if (this.lastMonthIndex != Config.currentMonthIndex) {
            this.numberOfCompletedTasksInMonth = 0;
            this.numberOfCanceledTasksInMonth = 0;
            this.queuedForBurnoutCheckThisMonth = false;
            this.lastMonthIndex = Config.currentMonthIndex;
        }
    }

    /**
     * Updates burnout status at month end based on task completion count. Triggers
     * burnout if 5+ tasks completed, recovers if 2 or fewer tasks and enough time
     * passed.
     */
    public void updateBurnoutStatusAtMonthEnd() {
        int completedInMonth = this.numberOfCompletedTasksInMonth;

        if (this.burnout) {
            if (completedInMonth <= 2 && Config.currentMonthIndex >= this.burnoutStartMonth + 2) {
                this.burnout = false;
                this.burnoutStartMonth = -1;
            }
        } else {
            if (completedInMonth >= 5) {
                this.burnout = true;
                this.burnoutStartMonth = Config.currentMonthIndex - 1;
            }
        }

        handleMonthChange();
    }

    // ==================== SCORE CALCULATIONS ====================

    /**
     * Calculates the skill alignment score based on service requirements.
     * 
     * @return skill score in range [0, 1]
     */
    public double calculateSkillScore() {
        int[] serviceRequirements = Config.getSkillRequirements(this.currentService);

        int dotProduct = 0;
        for (int i = 0; i < 5; i++) {
            dotProduct += this.skillProfile[i] * serviceRequirements[i];
        }

        int sumOfServiceRequirements = 0;
        for (int i = 0; i < 5; i++) {
            sumOfServiceRequirements += serviceRequirements[i];
        }

        return (double) dotProduct / (100.0 * sumOfServiceRequirements);
    }

    /**
     * Normalizes rating to range [0, 1].
     * 
     * @return rating score
     */
    public double calculateRatingScore() {
        return this.rating / 5.0;
    }

    /**
     * Calculates reliability based on completion vs cancellation ratio.
     * 
     * @return reliability score in range [0, 1]
     */
    public double calculateReliabilityScore() {
        if (this.numberOfCompletedTasks + this.numberOfCanceledTasks == 0) return 1.0;
        return (double) this.numberOfCompletedTasks / (this.numberOfCompletedTasks + this.numberOfCanceledTasks);
    }

    /**
     * Calculates the composite score used for priority queue ordering.
     * 
     * @return integer composite score (scaled by 10000)
     */
    public int calculateCompositeScore() {
        double skillScore = this.calculateSkillScore();
        double ratingScore = this.calculateRatingScore();
        double reliabilityScore = this.calculateReliabilityScore();

        double weightedSkillScore = Config.skillCompositeWeight * skillScore;
        double weightedRatingScore = Config.ratingCompositeWeight * ratingScore;
        double weightedReliabilityScore = Config.reliabilityCompositeWeight * reliabilityScore;

        double burnoutPenalty = this.isBurnout() ? Config.burnoutPenalty : 0;

        int composite = (int) Math.floor(10000 * (weightedSkillScore + weightedRatingScore + weightedReliabilityScore - burnoutPenalty));

        return composite;
    }

    /**
     * Placeholder for lexicographic comparison (handled by Indexable).
     * 
     * @return always 0
     */
    public double calculateLexicographicallyScore() {
        return 0;
    }

    /**
     * Adds a new rating to the running average.
     * 
     * @param rating the new rating (0-5)
     */
    public void addRating(int rating) {
        int n = this.numberOfCompletedTasks + this.numberOfCanceledTasks;
        this.rating = (this.rating * n + rating) / (n + 1);
    }

    /**
     * Gets the rating formatted for display (1 decimal place).
     * 
     * @return formatted rating string
     */
    public String getRatingForDisplay() {
        return String.format("%.1f", this.rating);
    }

    /**
     * Increments completed task counters with month boundary handling.
     */
    public void incrementNumberOfCompletedTasks() {
        if (this.lastMonthIndex != Config.currentMonthIndex) {
            this.numberOfCompletedTasksInMonth = 0;
            this.numberOfCanceledTasksInMonth = 0;
            this.queuedForBurnoutCheckThisMonth = false;
            this.lastMonthIndex = Config.currentMonthIndex;
        }

        this.numberOfCompletedTasks++;
        this.numberOfCompletedTasksInMonth++;
    }

    /**
     * Increments canceled task counters with month boundary handling.
     */
    public void incrementNumberOfCanceledTasks() {
        this.numberOfCanceledTasks++;
        if (this.lastMonthIndex != Config.currentMonthIndex) {
            this.numberOfCanceledTasksInMonth = 0;
            this.queuedForBurnoutCheckThisMonth = false;
            this.lastMonthIndex = Config.currentMonthIndex;
        }
        this.numberOfCanceledTasksInMonth++;
    }

    @Override
    public String key() {
        return this.id;
    }

}
