package utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.BorrowRecord;
import model.LibraryDatabase;
import model.LibraryItem;
import model.SortAlgorithm;
import model.SortField;
import model.UserAccount;

public class FileHandler {
    private final Path dataDirectory;

    public FileHandler(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public void ensureDataDirectory() throws IOException {
        Files.createDirectories(dataDirectory);
    }

    public void saveDatabase(LibraryDatabase database) throws IOException {
        ensureDataDirectory();
        saveItems(database.getItems());
        saveUsers(database.getUsers());
        saveTransactions(database.getTransactions());
        saveSettings(database);
    }

    public LoadedState loadDatabase() throws IOException {
        ensureDataDirectory();
        ArrayList<LibraryItem> items = loadItems();
        ArrayList<UserAccount> users = loadUsers();
        ArrayList<BorrowRecord> transactions = loadTransactions();
        LoadedState state = new LoadedState(items, users, transactions);
        loadSettings(state);
        return state;
    }

    public void writeTextFile(Path path, String contents) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, contents, StandardCharsets.UTF_8);
    }

    private void saveItems(List<LibraryItem> items) throws IOException {
        ArrayList<Object> serialized = new ArrayList<>();
        for (LibraryItem item : items) {
            serialized.add(item.toMap());
        }
        writeJson(dataDirectory.resolve("items.json"), serialized);
    }

    private void saveUsers(List<UserAccount> users) throws IOException {
        ArrayList<Object> serialized = new ArrayList<>();
        for (UserAccount user : users) {
            serialized.add(user.toMap());
        }
        writeJson(dataDirectory.resolve("users.json"), serialized);
    }

    private void saveTransactions(List<BorrowRecord> transactions) throws IOException {
        ArrayList<Object> serialized = new ArrayList<>();
        for (BorrowRecord record : transactions) {
            serialized.add(record.toMap());
        }
        writeJson(dataDirectory.resolve("transactions.json"), serialized);
    }

    private void saveSettings(LibraryDatabase database) throws IOException {
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("sorted", database.isSorted());
        settings.put("sortField", database.getCurrentSortField().name());
        settings.put("sortAlgorithm", database.getCurrentSortAlgorithm().name());
        writeJson(dataDirectory.resolve("settings.json"), settings);
    }

    private ArrayList<LibraryItem> loadItems() throws IOException {
        Path path = dataDirectory.resolve("items.json");
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        Object data = readJson(path);
        ArrayList<LibraryItem> items = new ArrayList<>();
        if (data instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    items.add(LibraryItem.fromMap(castMap(map)));
                }
            }
        }
        return items;
    }

    private ArrayList<UserAccount> loadUsers() throws IOException {
        Path path = dataDirectory.resolve("users.json");
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        Object data = readJson(path);
        ArrayList<UserAccount> users = new ArrayList<>();
        if (data instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    users.add(UserAccount.fromMap(castMap(map)));
                }
            }
        }
        return users;
    }

    private ArrayList<BorrowRecord> loadTransactions() throws IOException {
        Path path = dataDirectory.resolve("transactions.json");
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        Object data = readJson(path);
        ArrayList<BorrowRecord> transactions = new ArrayList<>();
        if (data instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> map) {
                    transactions.add(BorrowRecord.fromMap(castMap(map)));
                }
            }
        }
        return transactions;
    }

    private void loadSettings(LoadedState state) throws IOException {
        Path path = dataDirectory.resolve("settings.json");
        if (!Files.exists(path)) {
            return;
        }
        Object data = readJson(path);
        if (!(data instanceof Map<?, ?> map)) {
            return;
        }
        Map<String, Object> settings = castMap(map);
        Object sorted = settings.get("sorted");
        if (sorted instanceof Boolean value) {
            state.setSorted(value);
        }
        Object sortField = settings.get("sortField");
        if (sortField != null) {
            state.setCurrentSortField(SortField.valueOf(String.valueOf(sortField)));
        }
        Object sortAlgorithm = settings.get("sortAlgorithm");
        if (sortAlgorithm != null) {
            state.setCurrentSortAlgorithm(SortAlgorithm.valueOf(String.valueOf(sortAlgorithm)));
        }
    }

    private void writeJson(Path path, Object value) throws IOException {
        writeTextFile(path, JsonSupport.stringify(value));
    }

    private Object readJson(Path path) throws IOException {
        return JsonSupport.parse(Files.readString(path, StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Map<?, ?> rawMap) {
        return (Map<String, Object>) rawMap;
    }

    public static final class LoadedState {
        private final ArrayList<LibraryItem> items;
        private final ArrayList<UserAccount> users;
        private final ArrayList<BorrowRecord> transactions;
        private boolean sorted = true;
        private SortField currentSortField = SortField.TITLE;
        private SortAlgorithm currentSortAlgorithm = SortAlgorithm.MERGE_SORT;

        public LoadedState(ArrayList<LibraryItem> items, ArrayList<UserAccount> users,
                ArrayList<BorrowRecord> transactions) {
            this.items = items;
            this.users = users;
            this.transactions = transactions;
        }

        public ArrayList<LibraryItem> getItems() {
            return items;
        }

        public ArrayList<UserAccount> getUsers() {
            return users;
        }

        public ArrayList<BorrowRecord> getTransactions() {
            return transactions;
        }

        public boolean isSorted() {
            return sorted;
        }

        public void setSorted(boolean sorted) {
            this.sorted = sorted;
        }

        public SortField getCurrentSortField() {
            return currentSortField;
        }

        public void setCurrentSortField(SortField currentSortField) {
            this.currentSortField = currentSortField;
        }

        public SortAlgorithm getCurrentSortAlgorithm() {
            return currentSortAlgorithm;
        }

        public void setCurrentSortAlgorithm(SortAlgorithm currentSortAlgorithm) {
            this.currentSortAlgorithm = currentSortAlgorithm;
        }
    }

    private static final class JsonSupport {
        private JsonSupport() {
        }

        public static String stringify(Object value) {
            if (value == null) {
                return "null";
            }
            if (value instanceof String text) {
                return "\"" + escape(text) + "\"";
            }
            if (value instanceof Number || value instanceof Boolean) {
                return String.valueOf(value);
            }
            if (value instanceof Map<?, ?> map) {
                StringBuilder builder = new StringBuilder();
                builder.append("{");
                boolean first = true;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (!first) {
                        builder.append(",");
                    }
                    first = false;
                    builder.append(stringify(String.valueOf(entry.getKey())));
                    builder.append(":");
                    builder.append(stringify(entry.getValue()));
                }
                builder.append("}");
                return builder.toString();
            }
            if (value instanceof List<?> list) {
                StringBuilder builder = new StringBuilder();
                builder.append("[");
                for (int index = 0; index < list.size(); index++) {
                    if (index > 0) {
                        builder.append(",");
                    }
                    builder.append(stringify(list.get(index)));
                }
                builder.append("]");
                return builder.toString();
            }
            return stringify(String.valueOf(value));
        }

        public static Object parse(String json) {
            return new Parser(json).parseValue();
        }

        private static String escape(String value) {
            return value
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
        }

        private static final class Parser {
            private final String text;
            private int index;

            private Parser(String text) {
                this.text = text == null ? "" : text.trim();
            }

            private Object parseValue() {
                skipWhitespace();
                if (index >= text.length()) {
                    return null;
                }
                char current = text.charAt(index);
                return switch (current) {
                    case '{' -> parseObject();
                    case '[' -> parseArray();
                    case '"' -> parseString();
                    case 't', 'f' -> parseBoolean();
                    case 'n' -> parseNull();
                    default -> parseNumber();
                };
            }

            private Map<String, Object> parseObject() {
                Map<String, Object> map = new LinkedHashMap<>();
                index++;
                skipWhitespace();
                if (peek('}')) {
                    index++;
                    return map;
                }
                while (index < text.length()) {
                    String key = parseString();
                    skipWhitespace();
                    expect(':');
                    Object value = parseValue();
                    map.put(key, value);
                    skipWhitespace();
                    if (peek('}')) {
                        index++;
                        break;
                    }
                    expect(',');
                }
                return map;
            }

            private List<Object> parseArray() {
                ArrayList<Object> list = new ArrayList<>();
                index++;
                skipWhitespace();
                if (peek(']')) {
                    index++;
                    return list;
                }
                while (index < text.length()) {
                    list.add(parseValue());
                    skipWhitespace();
                    if (peek(']')) {
                        index++;
                        break;
                    }
                    expect(',');
                }
                return list;
            }

            private String parseString() {
                expect('"');
                StringBuilder builder = new StringBuilder();
                while (index < text.length()) {
                    char current = text.charAt(index++);
                    if (current == '"') {
                        break;
                    }
                    if (current == '\\' && index < text.length()) {
                        char escaped = text.charAt(index++);
                        switch (escaped) {
                            case '"', '\\', '/' -> builder.append(escaped);
                            case 'n' -> builder.append('\n');
                            case 'r' -> builder.append('\r');
                            case 't' -> builder.append('\t');
                            case 'b' -> builder.append('\b');
                            case 'f' -> builder.append('\f');
                            default -> builder.append(escaped);
                        }
                    } else {
                        builder.append(current);
                    }
                }
                return builder.toString();
            }

            private Boolean parseBoolean() {
                if (text.startsWith("true", index)) {
                    index += 4;
                    return Boolean.TRUE;
                }
                if (text.startsWith("false", index)) {
                    index += 5;
                    return Boolean.FALSE;
                }
                throw new IllegalArgumentException("Invalid boolean at index " + index);
            }

            private Object parseNull() {
                if (text.startsWith("null", index)) {
                    index += 4;
                    return null;
                }
                throw new IllegalArgumentException("Invalid null literal at index " + index);
            }

            private Number parseNumber() {
                int start = index;
                while (index < text.length()) {
                    char current = text.charAt(index);
                    if ((current >= '0' && current <= '9') || current == '-' || current == '+' || current == '.') {
                        index++;
                    } else {
                        break;
                    }
                }
                String number = text.substring(start, index);
                if (number.contains(".")) {
                    return Double.parseDouble(number);
                }
                return Long.parseLong(number);
            }

            private void expect(char expected) {
                skipWhitespace();
                if (index >= text.length() || text.charAt(index) != expected) {
                    throw new IllegalArgumentException("Expected '" + expected + "' at index " + index);
                }
                index++;
                skipWhitespace();
            }

            private boolean peek(char value) {
                skipWhitespace();
                return index < text.length() && text.charAt(index) == value;
            }

            private void skipWhitespace() {
                while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
                    index++;
                }
            }
        }
    }
}
