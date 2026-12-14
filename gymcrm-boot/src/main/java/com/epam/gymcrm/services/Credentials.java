package com.epam.gymcrm.services;

public record Credentials(String userName, String password) {
    @Override
    public String toString() {
        return "Credentials[userName=" + userName + ", password=***]";
    }
}
