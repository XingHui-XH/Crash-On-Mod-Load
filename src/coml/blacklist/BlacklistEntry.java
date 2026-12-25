package coml.blacklist;

import org.jetbrains.annotations.Contract;

public class BlacklistEntry {
    /** 模组注册名，用于严格匹配（区分大小写） */
    public String name;
    /** 模组显示名，仅用于 UI 展示 */
    public String displayName;

    @Contract(pure = true)
    public BlacklistEntry(String displayName, String name) {
        this.displayName = displayName;
        this.name = name;
    }
}