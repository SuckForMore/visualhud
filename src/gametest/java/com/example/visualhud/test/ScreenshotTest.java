package com.example.visualhud.test;

import com.example.visualhud.Config;
import com.example.visualhud.Fx;
import com.example.visualhud.MenuScreen;
import com.example.visualhud.VisualHud;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;

/** Запускает настоящую игру, включает функции и делает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class ScreenshotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext game = context.worldBuilder().create()) {
            game.getClientWorld().waitForChunksRender();
            for (String cmd : new String[]{"time set noon", "tp @p 0 -60 0 0 10",
                    "summon husk 0 -60 3.5 {NoAI:1b,PersistenceRequired:1b}",
                    "item replace entity @p armor.head with diamond_helmet",
                    "item replace entity @p armor.chest with iron_chestplate",
                    "item replace entity @p weapon.mainhand with diamond_sword",
                    "item replace entity @p hotbar.3 with ender_pearl 4",
                    "effect give @p speed 120 1 true", "effect give @p strength 90 0 true",
                    "scoreboard objectives add t dummy \"Server\"", "scoreboard objectives setdisplay sidebar t",
                    "scoreboard players set @p t 5"}) {
                game.getServer().runCommand(cmd);
            }
            context.waitTicks(30);

            for (int aura = 0; aura < 9; aura++) {
                int style = aura;
                context.runOnClient(client -> {
                    Config c = Config.INSTANCE;
                    c.affectMobs = true;
                    c.auraSeconds = 5f;
                    c.boxSeconds = 5f;
                    c.auraStyle = style;
                    c.boxStyle = style % 6;
                    c.watermarkFont = style % 5;
                    c.watermarkStyle = style % 5;
                    c.targetStyle = style % 3;
                    c.armorStyle = style % 3;
                    c.effectsStyle = style % 2;
                    Fx.HITS.clear();
                    for (var e : client.world.getEntities()) {
                        if (e instanceof ZombieEntity z) Fx.HITS.put((LivingEntity) z, 0);
                    }
                });
                context.waitTicks(12);
                context.takeScreenshot("effect-" + style);
            }

            context.runOnClient(client -> {
                Config c = Config.INSTANCE;
                c.hands = true;
                c.handSide = 0.2f;
                c.swingStyle = 2;
                c.customFov = true;
                c.stretch = true;
                c.streamer = true;
                client.inGameHud.getChatHud().reset();
                c.middlePearl = true;
                client.player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                VisualHud.throwPearl(client);
            });
            context.waitTicks(3);
            context.takeScreenshot("screen-options");
            context.runOnClient(client -> Config.INSTANCE.hideScoreboard = true);
            context.waitTicks(40);
            context.takeScreenshot("no-scoreboard");

            for (int tab = 0; tab < 6; tab++) {
                int t = tab;
                context.setScreen(() -> {
                    MenuScreen.tab = t;
                    Config.INSTANCE.menuStyle = t % 3;
                    return new MenuScreen();
                });
                context.waitTicks(5);
                context.takeScreenshot("menu-" + tab);
            }
        }
    }
}
