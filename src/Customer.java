import java.util.ArrayList;

/**
 * Loyalty tier levels for customers based on effective spending.
 */
enum LOYALTY {
    BRONZE, SILVER, GOLD, PLATINUM
}

/**
 * Represents a customer in the GigMatch Pro platform. Tracks spending, loyalty
 * tier, blacklisted freelancers, and active employments.
 */
public class Customer extends Indexable {
    final String id;
    int totalSpending;
    int cancellationPenalty;
    LOYALTY loyaltyTier;
    HashTable<Freelancer> blacklistedFreelancers;
    ArrayList<Employment> activeEmployments;
    int totalEmploymentCount;

    /**
     * Creates a new customer with the specified ID. Initializes with bronze tier
     * and empty employment history.
     * 
     * @param id the unique customer identifier
     */
    public Customer(String id) {
        super(id);
        this.id = id;
        this.totalSpending = 0;
        this.cancellationPenalty = 0;
        this.loyaltyTier = LOYALTY.BRONZE;
        this.activeEmployments = new ArrayList<>();
        this.blacklistedFreelancers = new HashTable<>(HashTable.HashingMethods.OpenHashing);
        this.totalEmploymentCount = 0;
    }

    /**
     * Creates a new customer from a registration DTO.
     * 
     * @param dto the registration data transfer object
     */
    public Customer(CustomerService.RegisterCustomerDto dto) {
        this(dto.id);
    }

    /**
     * Adds an employment to the customer's active list.
     * 
     * @param employment the employment to add
     */
    public void addEmployment(Employment employment) {
        this.activeEmployments.add(employment);
        this.totalEmploymentCount++;
    }

    /**
     * Increases total spending with loyalty tier discount applied.
     * 
     * @param amount the base amount before discount
     */
    public void increaseTotalSpending(int amount) {
        int discountedAmount = this.calculateDiscountedSpending(amount);
        this.totalSpending += discountedAmount;
    }

    /**
     * Calculates the discounted spending amount based on loyalty tier.
     * 
     * @param amount the base amount
     * @return the amount after applying loyalty discount
     */
    public int calculateDiscountedSpending(int amount) {
        double discountRate = 0;
        switch (this.loyaltyTier) {
        case BRONZE -> discountRate = 0.0;
        case SILVER -> discountRate = 0.05;
        case GOLD -> discountRate = 0.1;
        case PLATINUM -> discountRate = 0.15;
        }
        return (int) (amount * (1 - discountRate));
    }

    /**
     * Removes an employment from the active list.
     * 
     * @param employment the employment to remove
     */
    public void removeEmployment(Employment employment) {
        this.activeEmployments.remove(employment);
    }

    /**
     * Adds a freelancer to the customer's blacklist.
     * 
     * @param freelancer the freelancer to blacklist
     */
    public void blacklistFreelancer(Freelancer freelancer) {
        this.blacklistedFreelancers.insert(freelancer.id, freelancer);
    }

    /**
     * Removes a freelancer from the customer's blacklist.
     * 
     * @param freelancer the freelancer to unblacklist
     */
    public void unblacklistFreelancer(Freelancer freelancer) {
        this.blacklistedFreelancers.remove(freelancer.id);
    }

    /**
     * Gets the customer's current loyalty tier.
     * 
     * @return the loyalty tier
     */
    public LOYALTY getLoyaltyTier() {
        return this.loyaltyTier;
    }

    /**
     * Applies a cancellation penalty to the customer.
     */
    public void applyCancellationPenalty() {
        this.cancellationPenalty += Config.getCustomerCancellationPenalty;
    }

    /**
     * Updates the customer's loyalty tier based on effective spending. Effective
     * spending = total spending - cancellation penalties.
     */
    public void updateLoyaltyTier() {
        int effectiveSpending = Math.max(0, this.totalSpending - this.cancellationPenalty);

        if (effectiveSpending < 500) {
            this.loyaltyTier = LOYALTY.BRONZE;
        } else if (effectiveSpending < 2000) {
            this.loyaltyTier = LOYALTY.SILVER;
        } else if (effectiveSpending < 5000) {
            this.loyaltyTier = LOYALTY.GOLD;
        } else {
            this.loyaltyTier = LOYALTY.PLATINUM;
        }
    }

    /**
     * Gets the number of freelancers blacklisted by this customer.
     * 
     * @return the count of blacklisted freelancers
     */
    public int getBlacklistedFreelancerCount() {
        return this.blacklistedFreelancers.size();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof Customer)) {
            return false;
        }
        if (this == obj) {
            return true;
        }
        Customer other = (Customer) obj;
        return this.id == other.id;
    }

    @Override
    public String key() {
        return this.id;
    }

}
