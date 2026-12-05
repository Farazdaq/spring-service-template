package com.template.spring_service_template.infrastructureShared.session.context;

import java.util.Optional;

public final class PlatformSessionContextHolder {

    private static final ThreadLocal<SessionContext> CONTEXT =
            new ThreadLocal<>();

    private PlatformSessionContextHolder() {
    }

    /**
     * Returns the session context associated with the current thread.
     */
    public static Optional<SessionContext> getContext() {
        return Optional.ofNullable(CONTEXT.get());
    }

    /**
     * Returns the current session context or throws an exception.
     */
    public static SessionContext requireContext() {

        return getContext()
                .orElseThrow(() -> new IllegalStateException(
                        "No authenticated session context is available."
                ));
    }

    /**
     * Sets the current session context.
     */
    public static void setContext(SessionContext context) {

        if (context == null) {
            throw new IllegalArgumentException(
                    "Session context cannot be null."
            );
        }

        CONTEXT.set(context);
    }

    /**
     * Clears the current session context.
     */
    public static void clearContext() {
        CONTEXT.remove();
    }
}