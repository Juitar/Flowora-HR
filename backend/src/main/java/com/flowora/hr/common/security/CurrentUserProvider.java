package com.flowora.hr.common.security;

/** Contract implemented by the authentication module once it is available. */
public interface CurrentUserProvider {
    CurrentUser currentUser();
}
