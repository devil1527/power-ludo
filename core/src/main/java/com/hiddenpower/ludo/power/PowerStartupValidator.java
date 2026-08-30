package com.hiddenpower.ludo.power;

/**
 * Validates that power startup conditions are met before a game session can begin.
 *
 * <p>Startup is blocked when:
 * <ul>
 *   <li>The power definition file is missing or unreadable</li>
 *   <li>No valid power definitions exist after loading and validation</li>
 * </ul>
 *
 * @see LoadResult
 * @see PowerLoader
 */
public class PowerStartupValidator {

    /**
     * Validates that the given LoadResult represents a viable state for game startup.
     *
     * @param result the result of loading power definitions
     * @throws PowerStartupException if startup conditions are not met
     */
    public void validate(LoadResult result) throws PowerStartupException {
        if (result == null) {
            throw new PowerStartupException("LoadResult is null — cannot validate startup conditions");
        }

        if (result.isFileError()) {
            throw new PowerStartupException(
                    "Cannot start game: " + result.getFileErrorMessage());
        }

        if (!result.hasValidDefinitions()) {
            throw new PowerStartupException(
                    "Cannot start game: no valid power definitions available");
        }
    }
}
