package com.hiddenpower.ludo.power;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of loading power definitions from a JSON file.
 *
 * <p>Contains:
 * <ul>
 *   <li>Valid definitions that passed validation</li>
 *   <li>Error messages for definitions that failed validation (with field name and reason)</li>
 *   <li>A file-level error flag and message if the file could not be read/parsed at all</li>
 * </ul>
 */
public class LoadResult {

    private final List<PowerDefinition> validDefinitions;
    private final List<String> errors;
    private final boolean fileError;
    private final String fileErrorMessage;

    private LoadResult(List<PowerDefinition> validDefinitions, List<String> errors,
                       boolean fileError, String fileErrorMessage) {
        this.validDefinitions = validDefinitions != null
                ? Collections.unmodifiableList(new ArrayList<>(validDefinitions))
                : Collections.emptyList();
        this.errors = errors != null
                ? Collections.unmodifiableList(new ArrayList<>(errors))
                : Collections.emptyList();
        this.fileError = fileError;
        this.fileErrorMessage = fileErrorMessage;
    }

    /**
     * Creates a LoadResult representing a file-level error (file missing, unreadable, or malformed JSON).
     */
    public static LoadResult fileError(String message) {
        return new LoadResult(Collections.emptyList(), Collections.emptyList(), true, message);
    }

    /**
     * Creates a LoadResult with valid definitions and per-definition errors.
     */
    public static LoadResult success(List<PowerDefinition> validDefinitions, List<String> errors) {
        return new LoadResult(validDefinitions, errors, false, null);
    }

    /**
     * Returns the list of valid PowerDefinitions that passed validation.
     */
    public List<PowerDefinition> getValidDefinitions() {
        return validDefinitions;
    }

    /**
     * Returns error messages for definitions that failed validation.
     * Each message identifies the field name and the reason for rejection.
     */
    public List<String> getErrors() {
        return errors;
    }

    /**
     * Returns true if the file could not be read at all (missing, unreadable, or malformed JSON).
     */
    public boolean isFileError() {
        return fileError;
    }

    /**
     * Returns the file-level error message, or null if there is no file error.
     */
    public String getFileErrorMessage() {
        return fileErrorMessage;
    }

    /**
     * Returns true if at least one valid definition was loaded.
     */
    public boolean hasValidDefinitions() {
        return !validDefinitions.isEmpty();
    }

    @Override
    public String toString() {
        return "LoadResult{" +
                "validDefinitions=" + validDefinitions.size() +
                ", errors=" + errors.size() +
                ", fileError=" + fileError +
                ", fileErrorMessage='" + fileErrorMessage + '\'' +
                '}';
    }
}
