package coml.blacklist;

import arc.graphics.Color;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import org.jetbrains.annotations.NotNull;

public class BlacklistUI {

    /** 注册到设置菜单:点进"设置黑名单"分类就是列表页 */
    public static void registerSettings() {
        Vars.ui.settings.addCategory("设置黑名单", "COML-Crash-Icon", table -> {
            Table listTable = new Table();

            listTable.top().left();
            table.add(listTable).growX().top().pad(8.0F).row();
            table.button("添加黑名单模组", Icon.add, () -> showAddDialog(listTable)).width(280.0F).height(56.0F).pad(8.0F).row();
            rebuildList(listTable);
        });
    }

    private static void rebuildList(@NotNull Table t) {
        t.clear();

        if (BlacklistManager.getEntries().isEmpty()) {
            t.add("暂未添加任何黑名单模组").color(Color.gray).pad(16.0F).row();
            return;
        }

        for (BlacklistEntry entry : BlacklistManager.getEntries()) {
            t.table(Styles.black6, row -> {
                String shown = ((entry.displayName == null) || entry.displayName.isEmpty()) ? entry.name : entry.displayName;

                row.add(shown).left().growX().padLeft(8.0F);
                row.add(" [" + entry.name + "]").color(Color.gray).padRight(8.0F);
                row.button(Icon.trash, Styles.clearNonei, () -> {
                    BlacklistManager.remove(entry);
                    rebuildList(t);
                }).size(40.0F);
            }).growX().pad(4.0F).row();
        }
    }

    /** 只保留"添加黑名单模组"这一层弹窗 */
    private static void showAddDialog(Table listTable) {
        BaseDialog dialog = new BaseDialog("添加黑名单模组");

        TextField displayField = new TextField("");
        displayField.setMessageText("模组名字（displayName）");

        TextField nameField = new TextField("");
        nameField.setMessageText("模组注册名（name，区分大小写）");

        dialog.cont.table(fields -> {
            fields.add("模组名字").left().padRight(12.0F);
            fields.add(displayField).width(320.0F).pad(6.0F).row();

            fields.add("模组注册名").left().padRight(12.0F);
            fields.add(nameField).width(320.0F).pad(6.0F).row();
        }).pad(20.0F).row();

        dialog.buttons.button("取消", Icon.cancel, dialog::hide).size(160.0F, 56.0F);
        dialog.buttons.button("添加", Icon.ok, () -> {
            String name = nameField.getText().trim();
            String displayName = displayField.getText().trim();

            if (name.isEmpty()) return;

            if (displayName.isEmpty()) displayName = name;

            BlacklistManager.add(new BlacklistEntry(displayName, name));
            dialog.hide();
            rebuildList(listTable);
        }).size(160.0F, 56.0F);

        dialog.show();
    }
}