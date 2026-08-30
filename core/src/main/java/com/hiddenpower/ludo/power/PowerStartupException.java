package com.hiddenpower.ludo.power;

/**
 * Thrown when power startup validation fails, preventing the game session from starting.
 *
 * <p>Common causes:
 * <ul>
 *   <li>Power definition file is missing or unreadable</li>
 *   <li>No valid power definitions exist in the file</li>
 * </ul>
 */
public class PowerStartupException extends Exception {

    public PowerStartupException(String message) {
        super(message);
    }

    public PowerStartupException(String message, Throwable cause) {
        super(message, cause);
    }
}
