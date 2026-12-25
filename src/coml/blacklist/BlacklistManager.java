package coml.blacklist;

import arc.Core;
import arc.struct.Seq;
import arc.util.serialization.JsonReader;
import arc.util.serialization.JsonValue;
import arc.util.serialization.JsonWriter;
import mindustry.Vars;
import mindustry.mod.Mods;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

public class BlacklistManager {
    private static final String SETTINGS_KEY = "modBlacklistEntries";

    private static final Seq<BlacklistEntry> entries = new Seq<>();

    @Contract(pure = true)
    public static Seq<BlacklistEntry> getEntries() { return entries; }

    public static void load() {
        entries.clear();
        String raw = Core.settings.getString(SETTINGS_KEY, "");

        if ((raw == null) || raw.trim().isEmpty()) return;

        JsonValue root = new JsonReader().parse(raw);

        if ((root == null) || !root.isArray()) return;

        for (JsonValue v = root.child; v != null; v = v.next) {
            String name = v.getString("name", "");
            String displayName = v.getString("displayName", name);

            if (!name.isEmpty()) entries.add(new BlacklistEntry(displayName, name));
        }
    }

    public static void save() {
        JsonValue root = new JsonValue(JsonValue.ValueType.array);

        for (BlacklistEntry entry : entries) {
            JsonValue obj = new JsonValue(JsonValue.ValueType.object);
            obj.addChild("name", new JsonValue(entry.name));
            obj.addChild("displayName", new JsonValue(entry.displayName));
            root.addChild(obj);
        }
        Core.settings.put(SETTINGS_KEY, root.toJson(JsonWriter.OutputType.json));
    }

    public static void add(BlacklistEntry entry) {
        for (BlacklistEntry e : entries) {
            if (e.name.equals(entry.name)) {
                e.displayName = entry.displayName;
                save();
                return;
            }
        }
        entries.add(entry);
        save();
    }

    public static void remove(BlacklistEntry entry) {
        entries.remove(entry);
        save();
    }

    /** 返回当前命中的已加载模组注册名列表，区分大小写 */
    public static @NotNull Seq<Mods.LoadedMod> getMatchedMods() {
        Seq<Mods.LoadedMod> matched = new Seq<>();

        if (entries.isEmpty()) return matched;

        for (Mods.LoadedMod mod : Vars.mods.list()) {
            for (BlacklistEntry entry : entries) {
                if (entry.name.equals(mod.name) || ((mod.meta != null) && entry.name.equals(mod.meta.name))) {
                    if (!matched.contains(mod, true)) matched.add(mod);
                    break;
                }
            }
        }
        return matched;
    }
}