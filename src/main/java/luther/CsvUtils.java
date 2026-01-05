package luther;

import java.util.ArrayList;
import java.util.List;

public class CsvUtils {

    public static List<String> parseLine(String line) {
        List<String> result = new ArrayList<>();
        if (line == null) return result;
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        result.add(sb.toString().trim());
        return result;
    }

    public static String normalizeEmail(String raw) {
        if (raw == null || raw.isBlank()) return null;
        if (raw.contains("@")) return raw;
        return raw + "@luther.edu";
    }

    public static String[] splitBuildingRoom(String office) {
        if (office == null || office.isBlank()) return new String[]{null, null};
        String trimmed = office.trim();
        int lastSpace = trimmed.lastIndexOf(' ');
        if (lastSpace <= 0 || lastSpace == trimmed.length() - 1) {
            return new String[]{trimmed, ""};
        }
        String building = trimmed.substring(0, lastSpace).trim();
        String room = trimmed.substring(lastSpace + 1).trim();
        return new String[]{building, room};
    }
}
