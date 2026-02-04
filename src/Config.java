/**
 * Configuration class containing constants, enums, and utility methods for the
 * GigMatch Pro platform. Centralizes all system-wide configuration including
 * service requirements, scoring weights, and penalties.
 */
public class Config {
    /**
     * Available service types on the platform.
     */
    static enum Services {
        PAINT, WEB_DEV, GRAPHIC_DESIGN, DATA_ENTRY, TUTORING, CLEANING, WRITING, PHOTOGRAPHY, PLUMBING, ELECTRICAL
    }

    /**
     * User types in the system.
     */
    static enum UserTypes {
        FREELANCER, CUSTOMER
    }

    /**
     * Skill requirements matrix for each service type. Each row represents
     * [Technical, Communication, Reliability, Efficiency, Adaptability].
     */
    private static final int[][] SKILL_REQUIREMENTS = { { 70, 60, 50, 85, 90 }, { 95, 75, 85, 80, 90 }, { 75, 85, 95, 70, 85 },
            { 50, 50, 30, 95, 95 }, { 80, 95, 70, 90, 75 }, { 40, 60, 40, 90, 85 }, { 70, 85, 90, 80, 95 }, { 85, 80, 90, 75, 90 },
            { 85, 65, 60, 90, 85 }, { 90, 65, 70, 95, 95 } };

    /**
     * Gets the skill requirements for a specific service.
     * 
     * @param service the service type
     * @return array of 5 skill requirements
     */
    static final int[] getSkillRequirements(Services service) {
        return SKILL_REQUIREMENTS[transformServiceToIndex(service)];
    }

    static int currentMonthIndex = 0;

    static final double skillCompositeWeight = 0.55;
    static final double reliabilityCompositeWeight = 0.20;
    static final double ratingCompositeWeight = 0.25;
    static final double burnoutPenalty = 0.45;

    /**
     * Converts a service enum to its string representation.
     * 
     * @param service the service enum
     * @return the lowercase string representation
     */
    static final String transformServiceTitleToText(Services service) {
        switch (service) {
        case PAINT -> {
            return "paint";
        }
        case WEB_DEV -> {
            return "web_dev";
        }
        case GRAPHIC_DESIGN -> {
            return "graphic_design";
        }
        case DATA_ENTRY -> {
            return "data_entry";
        }
        case TUTORING -> {
            return "tutoring";
        }
        case CLEANING -> {
            return "cleaning";
        }
        case WRITING -> {
            return "writing";
        }
        case PHOTOGRAPHY -> {
            return "photography";
        }
        case PLUMBING -> {
            return "plumbing";
        }
        case ELECTRICAL -> {
            return "electrical";
        }
        default -> {
            return "";
        }
        }
    }

    /**
     * Converts a service enum to its array index.
     * 
     * @param service the service enum
     * @return the index (0-9), or -1 if invalid
     */
    static final int transformServiceToIndex(Services service) {
        switch (service) {
        case PAINT -> {
            return 0;
        }
        case WEB_DEV -> {
            return 1;
        }
        case GRAPHIC_DESIGN -> {
            return 2;
        }
        case DATA_ENTRY -> {
            return 3;
        }
        case TUTORING -> {
            return 4;
        }
        case CLEANING -> {
            return 5;
        }
        case WRITING -> {
            return 6;
        }
        case PHOTOGRAPHY -> {
            return 7;
        }
        case PLUMBING -> {
            return 8;
        }
        case ELECTRICAL -> {
            return 9;
        }
        default -> {
            return -1;
        }
        }
    }

    /**
     * Converts a string to its corresponding service enum.
     * 
     * @param serviceString the service name string
     * @return the service enum, or null if not found
     */
    static final Services transformServiceToEnum(String serviceString) {
        switch (serviceString) {
        case "paint" -> {
            return Config.Services.PAINT;
        }
        case "web_dev" -> {
            return Config.Services.WEB_DEV;
        }
        case "graphic_design" -> {
            return Config.Services.GRAPHIC_DESIGN;
        }
        case "data_entry" -> {
            return Config.Services.DATA_ENTRY;
        }
        case "tutoring" -> {
            return Config.Services.TUTORING;
        }
        case "cleaning" -> {
            return Config.Services.CLEANING;
        }
        case "writing" -> {
            return Config.Services.WRITING;
        }
        case "photography" -> {
            return Config.Services.PHOTOGRAPHY;
        }
        case "plumbing" -> {
            return Config.Services.PLUMBING;
        }
        case "electrical" -> {
            return Config.Services.ELECTRICAL;
        }
        default -> {
            return null;
        }
        }
    }

    /**
     * Penalty applied to customer's effective spending when they cancel a task.
     */
    static final int getCustomerCancellationPenalty = 250;

    /**
     * Status indicators for availability.
     */
    static enum STATUS {
        AVAILABLE, OCCUPIED
    }
}
