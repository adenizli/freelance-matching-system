/**
 * Immutable response object for service operations. Encapsulates operation
 * result including success/error status and message.
 * 
 * @param functionTitle the name of the function that generated this response
 * @param isError true if the operation encountered an error
 * @param message the response message or error details
 */
public record Response(String functionTitle, boolean isError, String message) {
    /**
     * Generates a standardized error message.
     * 
     * @return formatted error message string
     */
    public String generateErrorResponse() {
        return "Some error occurred in " + functionTitle + ".";
    }
}
