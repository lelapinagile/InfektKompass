package com.salk.aris_backend.common;

/**
 * Event published by UserManagement when a user's session should be refreshed.
 * Authentication module listens and acts accordingly.
 */
public record RefreshUserSessionEvent(String email) {}


