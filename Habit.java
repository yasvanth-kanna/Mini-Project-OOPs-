public class Habit {


    public String id;               // Unique ID so we can find this habit (e.g. "1711234567890")
    public String name;             // Name the user typed (e.g. "Morning Run")
    public int    streak;           // How many days in a row this was completed
    public String lastCompleted;    // Date it was last completed (e.g. "2026-03-20")
    public boolean completedToday;  // Was it completed today? true or false
    public int    totalCompletions; // Grand total of all completions ever

    public Habit(String id, String name) {
        this.id               = id;
        this.name             = name;
        this.streak           = 0;       // starts at 0
        this.lastCompleted    = "";      // empty = never completed
        this.completedToday   = false;
        this.totalCompletions = 0;
    }
}
