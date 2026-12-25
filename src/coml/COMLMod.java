package coml;

import arc.Core;
import arc.Events;
import arc.struct.Seq;
import arc.util.Log;
import arc.util.Strings;
import coml.blacklist.BlacklistManager;
import coml.blacklist.BlacklistUI;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.mod.Mod;
import mindustry.mod.Mods;

public class COMLMod extends Mod {

    @Override
    public void init() {
        Log.info("[COML] Crash-On-Mod-Load初始化完成");
        Events.on(ClientLoadEvent.class, e -> {
            BlacklistManager.load();
            BlacklistUI.registerSettings();

            Seq<Mods.LoadedMod> matched = BlacklistManager.getMatchedMods();

            if (matched.size > 0) {
                Seq<String> shown = matched.map(mod -> {
                    String dn = (mod.meta != null) ? mod.meta.displayName : null;

                    // displayName 可能为空或带颜色码，统一回退/去色
                    String plain = ((dn != null) && !dn.isEmpty()) ? Strings.stripColors(dn) : mod.name;
                    return mod.name + " (" + plain + ")";
                });

                Log.warn("[COML] 模组检查到你加载了被记入黑名单的模组,游戏将自动退出");
                Log.info("[COML] 命中模组: " + shown.toString(", "));
                Core.app.post(() -> {
                    Log.info("[COML] 正在执行安全退出...");
                    Core.app.exit();
                });
            }
        });
    }
}