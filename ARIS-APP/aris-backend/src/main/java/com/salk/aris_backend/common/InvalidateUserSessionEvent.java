package com.salk.aris_backend.common;

/**
 * Event published by UserManagement when a user's session should be invalidated.
 * Authentication module listens and acts accordingly.
 */
public record InvalidateUserSessionEvent(String email) {}


