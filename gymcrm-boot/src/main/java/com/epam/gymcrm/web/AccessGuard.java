package com.epam.gymcrm.web;

import com.epam.gymcrm.services.Credentials;

public final class AccessGuard {
    private AccessGuard() {
    }

    public static void requireSelf(Credentials credentials, String targetUsername) {
        if (credentials == null || credentials.userName() == null
                || !credentials.userName().equalsIgnoreCase(targetUsername)) {
            throw new ForbiddenException("Access denied for user " + targetUsername);
        }
    }
}
