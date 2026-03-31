package model;

import java.util.LinkedHashMap;
import java.util.Map;

public class AdminAction {
    private final AdminActionType type;
    private final String targetId;
    private final int targetIndex;
    private final Map<String, Object> beforeState;
    private final Map<String, Object> afterState;

    public AdminAction(AdminActionType type, String targetId, int targetIndex,
            Map<String, Object> beforeState, Map<String, Object> afterState) {
        this.type = type;
        this.targetId = targetId;
        this.targetIndex = targetIndex;
        this.beforeState = beforeState == null ? null : new LinkedHashMap<>(beforeState);
        this.afterState = afterState == null ? null : new LinkedHashMap<>(afterState);
    }

    public AdminActionType getType() {
        return type;
    }

    public String getTargetId() {
        return targetId;
    }

    public int getTargetIndex() {
        return targetIndex;
    }

    public Map<String, Object> getBeforeState() {
        return beforeState == null ? null : new LinkedHashMap<>(beforeState);
    }

    public Map<String, Object> getAfterState() {
        return afterState == null ? null : new LinkedHashMap<>(afterState);
    }
}
