import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;

public class HabitManager {

    List<Habit> habits = new ArrayList<>();
    int totalXP = 0;
    int level = 1;
    List<String> badges = new ArrayList<>();
    String FILE = "data.json";

    public HabitManager() {
        loadFromFile();
    }

    // Add a new habit
    public String addHabit(String body) {
        String name = getValue(body, "name");
        if (name == null || name.isEmpty()) {
            return "{\"success\":false,\"message\":\"Enter a habit name!\"}";
        }
        habits.add(new Habit(String.valueOf(System.currentTimeMillis()), name));
        save();
        return "{\"success\":true,\"message\":\"Habit added!\"}";
    }

    // Mark habit as done for today
    public String completeHabit(String body) {
        String id = getValue(body, "id");
        Habit h = findById(id);
        if (h == null) return "{\"success\":false,\"message\":\"Not found!\"}";

        String today = LocalDate.now().toString();
        if (today.equals(h.lastCompleted)) {
            return "{\"success\":false,\"message\":\"Already done today! Come back tomorrow!\"}";
        }

        // Update streak
        if (h.lastCompleted.isEmpty()) {
            h.streak = 1;
        } else {
            long days = ChronoUnit.DAYS.between(LocalDate.parse(h.lastCompleted), LocalDate.now());
            h.streak = (days == 1) ? h.streak + 1 : 1;
        }

        h.lastCompleted = today;
        h.completedToday = true;
        h.totalCompletions++;

        // XP and level
        int xp = h.streak >= 7 ? 30 : h.streak >= 3 ? 20 : 10;
        totalXP += xp;
        boolean levelUp = (1 + totalXP / 100) > level;
        level = 1 + totalXP / 100;

        // Badge check
        String badge = checkBadge(h);
        save();

        String msg = "+" + xp + " XP! Streak: " + h.streak + " day(s)";
        if (levelUp) msg += " | LEVEL UP! Level " + level;
        if (badge != null) msg += " | Badge: " + badge;

        return "{\"success\":true,\"message\":\"" + msg + "\",\"xpGained\":" + xp + "}";
    }

    // Delete a habit
    public String deleteHabit(String body) {
        String id = getValue(body, "id");
        boolean removed = habits.removeIf(h -> h.id.equals(id));
        if (removed) { save(); return "{\"success\":true,\"message\":\"Deleted.\"}"; }
        return "{\"success\":false,\"message\":\"Not found.\"}";
    }

    // Send all data to frontend
    public String getAllHabitsJson() {
        String today = LocalDate.now().toString();
        int doneCount = 0;

        for (Habit h : habits) {
            if (!today.equals(h.lastCompleted)) h.completedToday = false;
            if (h.completedToday) doneCount++;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"totalXP\":").append(totalXP)
          .append(",\"level\":").append(level)
          .append(",\"xpProgress\":").append(totalXP % 100)
          .append(",\"xpForNextLevel\":").append(100 - totalXP % 100)
          .append(",\"completedToday\":").append(doneCount)
          .append(",\"badges\":[");

        for (int i = 0; i < badges.size(); i++) {
            sb.append("\"").append(badges.get(i)).append("\"");
            if (i < badges.size() - 1) sb.append(",");
        }
        sb.append("],\"habits\":[");

        for (int i = 0; i < habits.size(); i++) {
            Habit h = habits.get(i);
            int xp = h.streak >= 7 ? 30 : h.streak >= 3 ? 20 : 10;
            sb.append("{\"id\":\"").append(h.id).append("\"")
              .append(",\"name\":\"").append(h.name).append("\"")
              .append(",\"streak\":").append(h.streak)
              .append(",\"completedToday\":").append(h.completedToday)
              .append(",\"totalCompletions\":").append(h.totalCompletions)
              .append(",\"xpReward\":").append(xp).append("}");
            if (i < habits.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    // Check and give badge
    private String checkBadge(Habit h) {
        int total = 0;
        for (Habit x : habits) total += x.totalCompletions;

        if (total >= 1  && !badges.contains("First Step"))     { badges.add("First Step");     return "First Step"; }
        if (h.streak>=3 && !badges.contains("On a Roll"))      { badges.add("On a Roll");       return "On a Roll"; }
        if (h.streak>=7 && !badges.contains("Week Warrior"))   { badges.add("Week Warrior");    return "Week Warrior"; }
        if (total >= 10 && !badges.contains("Habit Hero"))     { badges.add("Habit Hero");      return "Habit Hero"; }
        if (level  >= 5 && !badges.contains("Level 5 Legend")) { badges.add("Level 5 Legend"); return "Level 5 Legend"; }
        return null;
    }

    private Habit findById(String id) {
        for (Habit h : habits) if (h.id.equals(id)) return h;
        return null;
    }

    // Save data to data.json
    private void save() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"totalXP\":").append(totalXP)
          .append(",\"level\":").append(level).append(",\"badges\":[");

        for (int i = 0; i < badges.size(); i++) {
            sb.append("\"").append(badges.get(i)).append("\"");
            if (i < badges.size() - 1) sb.append(",");
        }
        sb.append("],\"habits\":[");

        for (int i = 0; i < habits.size(); i++) {
            Habit h = habits.get(i);
            sb.append("{\"id\":\"").append(h.id).append("\"")
              .append(",\"name\":\"").append(h.name).append("\"")
              .append(",\"streak\":").append(h.streak)
              .append(",\"lastCompleted\":\"").append(h.lastCompleted).append("\"")
              .append(",\"completedToday\":").append(h.completedToday)
              .append(",\"totalCompletions\":").append(h.totalCompletions).append("}");
            if (i < habits.size() - 1) sb.append(",");
        }
        sb.append("]}");

        try { Files.writeString(Paths.get(FILE), sb.toString()); }
        catch (IOException e) { System.out.println("Save error: " + e.getMessage()); }
    }

    // Load data from data.json
    private void loadFromFile() {
        if (!Files.exists(Paths.get(FILE))) { save(); return; }

        try {
            String data = Files.readString(Paths.get(FILE));
            String today = LocalDate.now().toString();

            String xp = getValue(data, "totalXP");
            if (xp != null) totalXP = Integer.parseInt(xp.trim());

            String lv = getValue(data, "level");
            if (lv != null) level = Integer.parseInt(lv.trim());

            // Load badges
            int bi = data.indexOf("\"badges\"");
            if (bi != -1) {
                int open = data.indexOf("[", bi), close = data.indexOf("]", open);
                String section = data.substring(open + 1, close);
                int pos = 0;
                while (pos < section.length()) {
                    if (section.charAt(pos) == '"') {
                        int end = section.indexOf('"', pos + 1);
                        if (end == -1) break;
                        badges.add(section.substring(pos + 1, end));
                        pos = end + 1;
                    } else pos++;
                }
            }

            // Load habits
            int hi = data.indexOf("\"habits\"");
            if (hi != -1) {
                int open = data.indexOf("[", hi);
                int depth = 0, close = open;
                for (int i = open; i < data.length(); i++) {
                    if (data.charAt(i) == '[') depth++;
                    if (data.charAt(i) == ']') { depth--; if (depth == 0) { close = i; break; } }
                }
                String section = data.substring(open + 1, close);
                int depth2 = 0, start = -1;
                for (int i = 0; i < section.length(); i++) {
                    if (section.charAt(i) == '{') { if (depth2 == 0) start = i; depth2++; }
                    if (section.charAt(i) == '}') {
                        depth2--;
                        if (depth2 == 0 && start != -1) {
                            loadHabit(section.substring(start, i + 1), today);
                            start = -1;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Load error: " + e.getMessage());
        }
    }

    private void loadHabit(String obj, String today) {
        String id = getValue(obj, "id"), name = getValue(obj, "name");
        if (id == null || name == null) return;
        Habit h = new Habit(id, name);
        String s = getValue(obj, "streak");           if (s != null) h.streak = Integer.parseInt(s.trim());
        String l = getValue(obj, "lastCompleted");    if (l != null) h.lastCompleted = l;
        String c = getValue(obj, "completedToday");   if (c != null) h.completedToday = Boolean.parseBoolean(c.trim());
        String t = getValue(obj, "totalCompletions"); if (t != null) h.totalCompletions = Integer.parseInt(t.trim());
        if (!today.equals(h.lastCompleted)) h.completedToday = false;
        habits.add(h);
    }

    // Simple JSON value reader
    private String getValue(String json, String key) {
        int k = json.indexOf("\"" + key + "\"");
        if (k == -1) return null;
        int col = json.indexOf(":", k);
        if (col == -1) return null;
        int s = col + 1;
        while (s < json.length() && (json.charAt(s) == ' ' || json.charAt(s) == '\n')) s++;
        if (s >= json.length()) return null;
        if (json.charAt(s) == '"') {
            int end = json.indexOf('"', s + 1);
            return json.substring(s + 1, end);
        }
        int end = s;
        while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}' && json.charAt(end) != '\n') end++;
        return json.substring(s, end).trim();
    }
}
