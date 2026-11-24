
package com.template.spring_service_template.infrastructureShared.middleware.context;

public final class PlatformRequestContextHolder {

    private static final ThreadLocal<RequestContext> CONTEXT =
            new ThreadLocal<>();

    private PlatformRequestContextHolder() {
    }

    public static void set(RequestContext context) {
        CONTEXT.set(context);
    }

    public static RequestContext get() {
        return CONTEXT.get();
    }

    public static String getRequestId() {
        RequestContext context = CONTEXT.get();

        return context != null
                ? context.requestId()
                : null;
    }

    // Returns the correlation ID of the current request.
    public static String getCorrelationId() {
        RequestContext context = CONTEXT.get();

        return context != null
                ? context.correlationId()
                : null;
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
