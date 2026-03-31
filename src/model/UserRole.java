package model;

public enum UserRole {
    STUDENT,
    STAFF,
    ADMIN;

    public static UserRole fromValue(String value) {
        return UserRole.valueOf(value.toUpperCase());
    }
}
