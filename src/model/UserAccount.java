package model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UserAccount {
    private final String id;
    private String name;
    private String email;
    private UserRole role;
    private final ArrayList<String> activeLoanRecordIds;
    private final ArrayList<String> borrowingHistoryIds;

    public UserAccount(String id, String name, String email, UserRole role,
            List<String> activeLoanRecordIds, List<String> borrowingHistoryIds) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.activeLoanRecordIds = new ArrayList<>();
        this.borrowingHistoryIds = new ArrayList<>();
        if (activeLoanRecordIds != null) {
            this.activeLoanRecordIds.addAll(activeLoanRecordIds);
        }
        if (borrowingHistoryIds != null) {
            this.borrowingHistoryIds.addAll(borrowingHistoryIds);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public List<String> getActiveLoanRecordIds() {
        return new ArrayList<>(activeLoanRecordIds);
    }

    public List<String> getBorrowingHistoryIds() {
        return new ArrayList<>(borrowingHistoryIds);
    }

    public void setDetails(String name, String email, UserRole role) {
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public void registerBorrowRecord(String recordId) {
        if (!borrowingHistoryIds.contains(recordId)) {
            borrowingHistoryIds.add(recordId);
        }
        if (!activeLoanRecordIds.contains(recordId)) {
            activeLoanRecordIds.add(recordId);
        }
    }

    public void completeBorrowRecord(String recordId) {
        activeLoanRecordIds.remove(recordId);
        if (!borrowingHistoryIds.contains(recordId)) {
            borrowingHistoryIds.add(recordId);
        }
    }

    public UserAccount copy() {
        return new UserAccount(id, name, email, role, activeLoanRecordIds, borrowingHistoryIds);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("name", name);
        data.put("email", email);
        data.put("role", role.name());
        data.put("activeLoanRecordIds", new ArrayList<>(activeLoanRecordIds));
        data.put("borrowingHistoryIds", new ArrayList<>(borrowingHistoryIds));
        return data;
    }

    public static UserAccount fromMap(Map<String, Object> data) {
        List<String> active = new ArrayList<>();
        List<String> history = new ArrayList<>();
        Object activeObject = data.get("activeLoanRecordIds");
        if (activeObject instanceof List<?> list) {
            for (Object entry : list) {
                active.add(String.valueOf(entry));
            }
        }
        Object historyObject = data.get("borrowingHistoryIds");
        if (historyObject instanceof List<?> list) {
            for (Object entry : list) {
                history.add(String.valueOf(entry));
            }
        }
        return new UserAccount(
                String.valueOf(data.get("id")),
                String.valueOf(data.get("name")),
                String.valueOf(data.get("email")),
                UserRole.fromValue(String.valueOf(data.get("role"))),
                active,
                history
        );
    }

    @Override
    public String toString() {
        return name + " (" + role.name() + ")";
    }
}
