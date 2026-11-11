package com.fonseca.algashop.product.catalog.application.security;

import java.util.UUID;

public interface SecurityChecks {

    UUID getAuthenticatedUserId();

    boolean isAuthenticated();

    boolean isMachineAuthenticated();

}