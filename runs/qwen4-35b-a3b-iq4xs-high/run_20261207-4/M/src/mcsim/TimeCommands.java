package mcsim;

/** The /time command family. */
public final class TimeCommands {
    private TimeCommands() {
    }

    /** Handles "set day|noon|night|midnight|N" and "add N". Returns the new time of day, or -1 for bad input. */
    public static int run(World world, String command) {
        String[] parts = command.trim().split("\\s+");
        if (parts.length != 2 && parts.length != 3 || !parts[0].equals("time")) {
            return -1;
        }
        DayNightCycle d = world.getDayNight();
        try {
            if (parts[1].equals("set") && parts.length == 3) {
                d.setTime(parse(parts[2]));
            } else if (parts[1].equals("add") && parts.length == 3) {
                d.setTime(d.getTime() + Long.parseLong(parts[2]));
            } else if (parts[1].equals("query")) {
                return d.getTimeOfDay();
            } else {
                return -1;
            }
        } catch (NumberFormatException e) {
            return -1;
        }
        return d.getTimeOfDay();
    }

    private static long parse(String s) {
        switch (s) {
            case "day": return 1000;
            case "noon": return 6000;
            case "night": return 13000;
            case "midnight": return 18000;
            default: return Long.parseLong(s);
        }
    }
}
