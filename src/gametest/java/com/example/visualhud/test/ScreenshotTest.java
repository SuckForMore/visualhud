package com.example.visualhud.test;

import com.example.visualhud.Config;
import com.example.visualhud.Fx;
import com.example.visualhud.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;

/** Запускает настоящую игру, кликает по меню мышкой и делает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class ScreenshotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext game = context.worldBuilder().create()) {
            game.getClientWorld().waitForChunksRender();
            for (String cmd : new String[]{"time set noon", "tp @p 0 -60 0 0 10",
                    "summon husk 0 -60 3.5 {NoAI:1b,PersistenceRequired:1b}",
                    "item replace entity @p armor.head with diamond_helmet[damage=350]",
                    "item replace entity @p weapon.mainhand with diamond_sword",
                    "item replace entity @p hotbar.3 with ender_pearl 4",
                    "item replace entity @p weapon.offhand with totem_of_undying",
                    "gamerule show_advancement_messages false"}) {
                game.getServer().runCommand(cmd);
            }
            context.waitTicks(30);

            // метки на враге
            for (int box : new int[]{6, 7}) {
                context.runOnClient(client -> {
                    Config c = Config.INSTANCE;
                    c.affectMobs = true;
                    c.aura = false;
                    c.boxStyle = box;
                    c.boxColor = box == 6 ? 0xFFFFFF : 0xFF3040;
                    c.boxSeconds = 5f;
                    Fx.HITS.clear();
                    for (var e : client.world.getEntities()) {
                        if (e instanceof ZombieEntity z) Fx.HITS.put((LivingEntity) z, 0);
                    }
                });
                context.waitTicks(10);
                context.takeScreenshot("marker-" + box);
            }

            // pvp-функции
            context.runOnClient(client -> {
                Config c = Config.INSTANCE;
                c.keystrokes = c.infoHud = c.counters = c.combo = c.warnings = true;
                c.crosshair = 3;
                Fx.HITS.clear();
            });
            context.waitTicks(10);
            context.takeScreenshot("pvp");

            // стили меню
            for (int theme = 0; theme < 6; theme++) {
                int t = theme;
                context.setScreen(() -> {
                    Config.INSTANCE.menuTheme = t;
                    Config.INSTANCE.menuStyle = t == 3 ? 1 : t == 2 ? 2 : 0;
                    MenuScreen.tab = t == 5 ? 5 : 0;
                    return new MenuScreen();
                });
                context.waitTicks(5);
                context.takeScreenshot("theme-" + theme);
            }

            // выпадающий список: открыть мышкой и выбрать второй пункт
            context.setScreen(() -> {
                Config.INSTANCE.menuTheme = 1;
                Config.INSTANCE.menuStyle = 0;
                Config.INSTANCE.targetStyle = 0;
                MenuScreen.tab = 0;
                return new MenuScreen();
            });
            context.waitTicks(3);
            int[] row = context.computeOnClient(client -> ((MenuScreen) client.currentScreen).centerOf("Вид"));
            click(context, row[0], row[1]);
            context.waitTicks(3);
            context.takeScreenshot("dropdown");
            // первый пункт начинается сразу под строкой
            click(context, row[0], row[1] + 9 + 2 + 14 + 7);
            context.waitTicks(3);
            int chosen = context.computeOnClient(client -> Config.INSTANCE.targetStyle);
            if (chosen != 1) throw new AssertionError("dropdown: выбрано " + chosen);

            // круг цветов
            context.setScreen(() -> {
                MenuScreen.tab = 1;
                return new MenuScreen();
            });
            context.waitTicks(3);
            int[] color = context.computeOnClient(client -> ((MenuScreen) client.currentScreen).centerOf("Цвет 1"));
            int before = context.computeOnClient(client -> Config.INSTANCE.auraColor1);
            click(context, color[0], color[1]);
            context.waitTicks(3);
            context.takeScreenshot("picker");
            int[] wheel = context.computeOnClient(client -> {
                MenuScreen screen = (MenuScreen) client.currentScreen;
                return screen.pickerCenter();
            });
            click(context, wheel[0] + 30, wheel[1]);
            context.waitTicks(3);
            int after = context.computeOnClient(client -> Config.INSTANCE.auraColor1);
            if (after == before) throw new AssertionError("color wheel не изменил цвет");
        }
    }

    /** Клик по координатам интерфейса. */
    private static void click(ClientGameTestContext context, int x, int y) {
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        context.getInput().setCursorPos(x * scale, y * scale);
        context.waitTicks(1);
        context.getInput().pressMouse(0);
    }
}
