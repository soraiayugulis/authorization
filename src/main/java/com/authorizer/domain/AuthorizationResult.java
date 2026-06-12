package com.authorizer.domain;

public final class AuthorizationResult {

    private final boolean approved;
    private final String authorizationCode;
    private final String rejectionReason;
    private final Category sourceCategory;

    private AuthorizationResult(boolean approved, String authorizationCode, String rejectionReason, Category sourceCategory) {
        this.approved = approved;
        this.authorizationCode = authorizationCode;
        this.rejectionReason = rejectionReason;
        this.sourceCategory = sourceCategory;
    }

    public static AuthorizationResult approved(String authorizationCode, Category sourceCategory) {
        return new AuthorizationResult(true, authorizationCode, null, sourceCategory);
    }

    public static AuthorizationResult denied(String rejectionReason) {
        return new AuthorizationResult(false, null, rejectionReason, null);
    }

    public boolean isApproved() {
        return approved;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Category getSourceCategory() {
        return sourceCategory;
    }
}
