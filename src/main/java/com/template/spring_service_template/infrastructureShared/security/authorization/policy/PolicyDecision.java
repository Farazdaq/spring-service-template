package com.template.spring_service_template.infrastructureShared.security.authorization.policy;

public record PolicyDecision(
        boolean allowed,
        String reasonCode
) {

    public static PolicyDecision allow() {
        return new PolicyDecision(true, "ACCESS_GRANTED");
    }

    public static PolicyDecision deny(String reasonCode) {
        return new PolicyDecision(false, reasonCode);
    }
}