
package com.template.spring_service_template.infrastructureShared.serviceCommunication.event;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of supported integration event types and schema versions.
 *
 * Maps a message type and schema version to an explicitly registered
 * Java event class.
 *
 * This registry does not deserialize messages. Transport adapters
 * and serializers will use it in later phases.
 */
public class EventRegistry {

    private final Map<EventKey, Class<? extends IntegrationEvent>> registrations =
            new ConcurrentHashMap<>();

    /**
     * Registers an integration event type and its schema version.
     *
     * Registering the same type, version, and class more than once
     * is harmless. Registering a different class for an existing
     * type and version is rejected.
     *
     * @param messageType event type identifier
     * @param schemaVersion event schema version
     * @param eventClass registered integration event class
     * @param <T> integration event type
     */
    public <T extends IntegrationEvent> void register(
            String messageType,
            int schemaVersion,
            Class<T> eventClass
    ) {
        validateMessageType(messageType);

        if (schemaVersion < 1) {
            throw new IllegalArgumentException(
                    "Schema version must be greater than or equal to 1."
            );
        }

        if (eventClass == null) {
            throw new IllegalArgumentException(
                    "Integration event class cannot be null."
            );
        }

        EventKey key = new EventKey(messageType, schemaVersion);

        Class<? extends IntegrationEvent> existing =
                registrations.putIfAbsent(key, eventClass);

        if (existing != null && !existing.equals(eventClass)) {
            throw new IllegalStateException(
                    "An integration event is already registered for type '"
                            + messageType
                            + "' and schema version "
                            + schemaVersion
                            + ". Registered class: "
                            + existing.getName()
            );
        }
    }

    /**
     * Resolves an integration event class by its type and schema version.
     *
     * @return the registered event class, or empty if not registered
     */
    public Optional<Class<? extends IntegrationEvent>> resolve(
            String messageType,
            int schemaVersion
    ) {
        validateMessageType(messageType);

        if (schemaVersion < 1) {
            throw new IllegalArgumentException(
                    "Schema version must be greater than or equal to 1."
            );
        }

        return Optional.ofNullable(
                registrations.get(new EventKey(messageType, schemaVersion))
        );
    }

    /**
     * Checks whether an event type and schema version are registered.
     */
    public boolean supports(String messageType, int schemaVersion) {
        return resolve(messageType, schemaVersion).isPresent();
    }

    /**
     * Returns the number of registered event type/version combinations.
     */
    public int size() {
        return registrations.size();
    }

    private void validateMessageType(String messageType) {
        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException(
                    "Message type cannot be null or blank."
            );
        }
    }

    private record EventKey(
            String messageType,
            int schemaVersion
    ) {
    }
}
