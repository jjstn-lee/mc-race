package name.race;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class RaceMessages {
    public static String register(String playerName) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "register");
        o.addProperty("playerName", playerName);
        return o.toString();
    }

    public static String createRoom() {
        JsonObject o = new JsonObject();
        o.addProperty("type", "create_room");
        return o.toString();
    }

    public static String joinRoom(String code) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "join_room");
        o.addProperty("roomCode", code);
        return o.toString();
    }

    public static String advancement(String playerName, String advancementId) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "advancement");
        o.addProperty("playerName", playerName);
        o.addProperty("advancementId", advancementId);
        return o.toString();
    }

    public static String startRace() {
        JsonObject o = new JsonObject();
        o.addProperty("type", "start_race");
        return o.toString();
    }

    public static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }
}
