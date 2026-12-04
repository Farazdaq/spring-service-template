package com.template.spring_service_template.infrastructureShared.security.authentication.jwt;

import com.template.spring_service_template.infrastructureShared.security.token.TokenClaims;
import com.template.spring_service_template.infrastructureShared.security.token.TokenType;
import com.template.spring_service_template.infrastructureShared.security.token.TokenValidationResult;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

import java.time.Duration;

public class JwtTokenValidator implements OAuth2TokenValidator<Jwt> {

    private final OAuth2TokenValidator<Jwt> standardValidator;

    private final String requiredAudience;

    public JwtTokenValidator(
            String issuerUri,
            String audience,
            long clockSkewSeconds
    ) {

        this.requiredAudience = audience;

        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(
                        Duration.ofSeconds(clockSkewSeconds)
                );

        JwtIssuerValidator issuerValidator =
                new JwtIssuerValidator(issuerUri);

        this.standardValidator =
                new DelegatingOAuth2TokenValidator<>(
                        timestampValidator,
                        issuerValidator
                );
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        // 1. Standard timestamp and issuer validation.
        OAuth2TokenValidatorResult standardResult =
                standardValidator.validate(jwt);

        if (standardResult.hasErrors()) {
            return standardResult;
        }

        // 2. Require the expiration claim.
        if (jwt.getExpiresAt() == null) {

            return failure(
                    "invalid_token",
                    "JWT expiration claim is required."
            );
        }

        // 3. Require the issued-at claim.
        if (jwt.getIssuedAt() == null) {

            return failure(
                    "invalid_token",
                    "JWT issued-at claim is required."
            );
        }

        // 4. Validate the intended API audience.
        if (jwt.getAudience() == null
                || !jwt.getAudience().contains(requiredAudience)) {

            return failure(
                    "invalid_token",
                    "The token audience is not accepted by this service."
            );
        }

        TokenClaims claims = TokenClaims.from(jwt);

        // 5. Validate the subject.
        if (claims.subject() == null || claims.subject().isBlank()) {

            return failure(
                    "invalid_token",
                    "JWT subject is required."
            );
        }

        // 6. Only access tokens can authenticate API requests.
        TokenValidationResult tokenTypeResult =
                validateTokenType(claims);

        if (!tokenTypeResult.valid()) {

            return failure(
                    tokenTypeResult.errorCode(),
                    tokenTypeResult.description()
            );
        }

        // 7. Validate the identity category.
        if (!"user".equalsIgnoreCase(claims.principalType())
                && !"client".equalsIgnoreCase(claims.principalType())) {

            return failure(
                    "invalid_token",
                    "JWT principal_type must be user or client."
            );
        }

        // 8. Client tokens must identify their registered client.
        if ("client".equalsIgnoreCase(claims.principalType())
                && (claims.clientId() == null
                || claims.clientId().isBlank())) {

            return failure(
                    "invalid_token",
                    "Client JWT must contain a client_id claim."
            );
        }

        return OAuth2TokenValidatorResult.success();
    }

    private TokenValidationResult validateTokenType(
            TokenClaims claims
    ) {

        if (claims.tokenType() != TokenType.ACCESS) {

            return TokenValidationResult.failure(
                    "invalid_token_type",
                    "Only access tokens are accepted by this API."
            );
        }

        return TokenValidationResult.success();
    }

    private OAuth2TokenValidatorResult failure(
            String errorCode,
            String description
    ) {

        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        errorCode,
                        description,
                        null
                )
        );
    }
}