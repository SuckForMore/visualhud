package com.example.visualhud.test;

import com.example.visualhud.BindsScreen;
import com.example.visualhud.Binds;
import com.example.visualhud.Config;
import com.example.visualhud.Hats;
import com.example.visualhud.Hud;
import com.example.visualhud.Knife;
import com.example.visualhud.KillMessage;
import com.example.visualhud.Mesh;
import com.example.visualhud.Models;
import com.example.visualhud.NowPlaying;
import com.example.visualhud.PlayerWidget;
import com.example.visualhud.Social;
import com.example.visualhud.Scenery;
import com.example.visualhud.Zoom;
import com.example.visualhud.Fx;
import com.example.visualhud.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Запускает настоящую игру, кликает по меню мышкой и делает скриншоты. */
@SuppressWarnings("UnstableApiUsage")
public class ScreenshotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext game = context.worldBuilder()
                .adjustSettings(creator -> creator.setCheatsEnabled(true)).create()) {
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
                    MenuScreen.tab = t == 5 ? 5 : t;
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
                MenuScreen.tab = 0;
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

            extras(context, game);
            version4(context, game);
        }
    }

    /** Новые функции версии 3.0. */
    private static void extras(ClientGameTestContext context, TestSingleplayerContext game) {
        // бинды: окно и настоящее нажатие клавиши
        context.setScreen(() -> {
            Config c = Config.INSTANCE;
            Binds.Bind bind = new Binds.Bind();
            bind.key = GLFW.GLFW_KEY_H;
            bind.command = "/tp @s 8 -60 0";
            c.binds.clear();
            c.binds.add(bind);
            return new BindsScreen(null);
        });
        context.waitTicks(5);
        context.takeScreenshot("binds");
        context.setScreen(() -> null);
        context.waitTicks(5);
        context.getInput().holdKey(GLFW.GLFW_KEY_H);
        context.waitTicks(3);
        context.getInput().releaseKey(GLFW.GLFW_KEY_H);
        context.waitTicks(20);
        double x = context.computeOnClient(client -> client.player.getX());
        if (x < 6) throw new AssertionError("бинд не отправил команду, x = " + x);

        // кратный зум: два нажатия
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.zoom = true;
            c.zoomMode = 1;
        });
        context.getInput().pressKey(GLFW.GLFW_KEY_C);
        context.waitTicks(2);
        context.getInput().pressKey(GLFW.GLFW_KEY_C);
        context.waitTicks(20);
        if (Zoom.level != 2) throw new AssertionError("зум: ступень " + Zoom.level);
        context.takeScreenshot("zoom-2");

        // магнит: тащим броню почти в центр по высоте
        context.runOnClient(client -> {
            Zoom.level = 0;
            Config.INSTANCE.menuStyle = 0;
            Config.INSTANCE.zoom = false;
            // подальше от окна меню, чтобы клик попал в худ, а не в меню
            Config.INSTANCE.armorX = 370;
            Config.INSTANCE.armorY = 12;
            Config o = Config.INSTANCE;
            o.watermark = o.effectsHud = o.targetHud = o.keystrokes = o.infoHud = o.counters = false;
        });
        context.setScreen(() -> {
            MenuScreen.tab = 2;
            return new MenuScreen();
        });
        context.waitTicks(5);
        int[] armor = context.computeOnClient(client -> Hud.BOUNDS[Hud.ARMOR].clone());
        int height = context.computeOnClient(client -> client.getWindow().getScaledHeight());
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        int center = (height - armor[3]) / 2;
        context.getInput().setCursorPos((armor[0] + 2) * scale, (armor[1] + 2) * scale);
        context.waitTicks(1);
        context.getInput().holdMouse(0);
        context.waitTicks(1);
        context.getInput().setCursorPos((armor[0] + 2) * scale, (center + 2 + 3) * scale);
        context.waitTicks(3);
        context.takeScreenshot("snap");
        context.getInput().releaseMouse(0);
        int armorY = context.computeOnClient(client -> Config.INSTANCE.armorY);
        if (armorY != center) throw new AssertionError("магнит: " + armorY + " вместо " + center);
        for (int tab : new int[]{3, 4}) {
            context.setScreen(() -> {
                MenuScreen.tab = tab;
                return new MenuScreen();
            });
            context.waitTicks(3);
            context.takeScreenshot("tab-" + tab);
        }
        context.setScreen(() -> null);

        // нож в руке
        game.getServer().runCommand("tp @p 0 -60 0 0 10");
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.resetPositions();
            c.keystrokes = c.infoHud = c.counters = c.warnings = c.targetHud = false;
            c.watermark = c.effectsHud = true;
            c.hitBox = false;
            c.knife = true;
            client.inGameHud.getChatHud().clear(false);
        });
        for (int knife = 0; knife < Knife.NAMES.length; knife++) {
            int k = knife;
            context.runOnClient(client -> Config.INSTANCE.knifeType = k);
            context.waitTicks(40); // прокрут при доставании длится 1,3 с
            context.takeScreenshot("knife-" + knife);
        }

        // модельки и шляпы
        game.getServer().runCommand("kill @e[type=husk]");
        context.runOnClient(client -> {
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            Config.INSTANCE.knife = false;
        });
        context.waitTicks(60); // пока рассеется дым от моба
        for (int model = 0; model < Models.NAMES.length; model++) {
            int m = model;
            context.runOnClient(client -> {
                Config.INSTANCE.myModel = m;
                Config.INSTANCE.hat = 0;
            });
            context.waitTicks(10);
            context.takeScreenshot("model-" + model);
        }
        for (int hat = 1; hat < Hats.NAMES.length; hat++) {
            int h = hat;
            context.runOnClient(client -> {
                Config.INSTANCE.myModel = 0;
                Config.INSTANCE.hat = h;
            });
            context.waitTicks(5);
            context.takeScreenshot("hat-" + hat);
        }

        // следы и круг от прыжка
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            c.hat = 0;
            c.jumpCircle = c.trail = true;
            c.trailSeconds = 5f;
            client.player.setPitch(35);
        });
        for (int style = 0; style < Scenery.TRAILS.length; style++) {
            int t = style;
            context.runOnClient(client -> {
                Config.INSTANCE.trailStyle = t;
                Config.INSTANCE.jumpStyle = t;
                Scenery.clear();
            });
            context.getInput().holdKey(options -> options.rightKey);
            context.waitTicks(16);
            context.getInput().releaseKey(options -> options.rightKey);
            context.waitTicks(8);
            context.getInput().holdKey(options -> options.jumpKey);
            context.waitTicks(3);
            context.getInput().releaseKey(options -> options.jumpKey);
            context.waitTicks(7);
            context.takeScreenshot("trail-" + style);
        }

        // трейсеры
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            client.options.setPerspective(Perspective.FIRST_PERSON);
            c.jumpCircle = c.trail = false;
            c.tracers = true;
            client.player.setPitch(-10);
        });
        game.getServer().runCommand("execute at @p run summon arrow ~-6 ~4 ~8 {Motion:[1.0,0.3,0.0]}");
        context.waitTicks(8);
        context.takeScreenshot("tracer");

        // частицы с неба
        for (int shape = 0; shape < Scenery.SKY.length; shape++) {
            int s = shape;
            context.runOnClient(client -> {
                Config c = Config.INSTANCE;
                c.tracers = false;
                c.skyParticles = true;
                c.skyShape = s;
                c.skyColor = 0xFF4080;
                c.skyRate = 100f;
                c.skySize = 1.5f;
                Scenery.clear();
            });
            context.waitTicks(30);
            context.takeScreenshot("sky-" + shape);
        }

        // время, туман, погода
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.skyParticles = false;
            c.customTime = true;
            c.timeHours = 0f;
        });
        context.waitTicks(40);
        context.takeScreenshot("time-night");
        context.runOnClient(client -> {
            Config.INSTANCE.timeHours = 12f;
            Config.INSTANCE.fog = true;
            Config.INSTANCE.fogDistance = 32f;
        });
        context.waitTicks(20);
        context.takeScreenshot("fog");
        for (int weather = 2; weather <= 3; weather++) {
            int w = weather;
            context.runOnClient(client -> {
                Config.INSTANCE.fog = false;
                Config.INSTANCE.weather = w;
            });
            context.waitTicks(40);
            context.takeScreenshot("weather-" + weather);
        }
    }

    /** Новое в версии 4.0. */
    private static void version4(ClientGameTestContext context, TestSingleplayerContext game) {
        // туман вместе со своим дождём: раньше весь экран был одного цвета
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            client.options.setPerspective(Perspective.FIRST_PERSON);
            client.player.setPitch(15);
            c.customTime = true;
            c.timeHours = 12f;
            c.weather = 2;
            c.fog = true;
            c.fogDistance = 48f;
            c.fogDensity = 0.85f;
            c.hat = 0;
            c.trail = c.jumpCircle = c.skyParticles = false;
            client.inGameHud.getChatHud().clear(false);
        });
        game.getServer().runCommand("summon husk ~ ~ ~4 {NoAI:1b}");
        context.waitTicks(60);
        context.takeScreenshot("v4-fograin");
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.weather = 1;
            c.fogDensity = 0.4f;
            c.fogColorMode = 2;
        });
        context.waitTicks(10);
        context.takeScreenshot("v4-fogthin");
        context.runOnClient(client -> Config.INSTANCE.fog = false);
        game.getServer().runCommand("kill @e[type=husk]");

        // прокрут бабочки и окраски
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.knife = true;
            c.knifeType = 2;
            c.knifeFinish = 1;
        });
        context.waitTicks(40);
        context.takeScreenshot("v4-butterfly");
        context.runOnClient(client -> Knife.inspect());
        context.waitTicks(6);
        context.takeScreenshot("v4-flip");
        context.runOnClient(client -> {
            Config.INSTANCE.knifeType = 1;
            Config.INSTANCE.knifeFinish = 2;
        });
        context.waitTicks(40);
        context.takeScreenshot("v4-karambit");

        // шляпы на моделях и вид сбоку
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.knife = false;
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            client.player.setPitch(0);
            client.options.getFov().setValue(35);
        });
        for (int hat = 1; hat < Hats.NAMES.length; hat++) {
            int h = hat;
            context.runOnClient(client -> {
                Config.INSTANCE.hat = h;
                Config.INSTANCE.myModel = h % Models.NAMES.length;
            });
            context.waitTicks(8);
            context.takeScreenshot("v4-hat-" + hat);
        }

        // круги прыжка: три движения
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            client.options.getFov().setValue(70);
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            client.player.setPitch(45);
            c.hat = 0;
            c.myModel = 0;
            c.jumpCircle = true;
            c.jumpStyle = 0;
            c.jumpSeconds = 2f;
        });
        for (int mode = 0; mode < Scenery.JUMP_MODES.length; mode++) {
            int m = mode;
            context.runOnClient(client -> {
                Config.INSTANCE.jumpMode = m;
                Scenery.clear();
            });
            context.getInput().holdKey(options -> options.jumpKey);
            context.waitTicks(3);
            context.getInput().releaseKey(options -> options.jumpKey);
            context.waitTicks(14);
            context.takeScreenshot("v4-jump-" + mode);
            context.waitTicks(30);
        }

        // меню можно утащить в сторону
        context.setScreen(() -> {
            Config c = Config.INSTANCE;
            client().options.setPerspective(Perspective.FIRST_PERSON);
            c.jumpCircle = false;
            c.musicHud = true;
            c.menuStyle = 0;
            c.menuDX = c.menuDY = 0;
            MenuScreen.tab = 5;
            return new MenuScreen();
        });
        context.waitTicks(5);
        context.takeScreenshot("v4-misc");
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        int[] title = context.computeOnClient(client -> ((MenuScreen) client.currentScreen).titlePoint());
        context.getInput().setCursorPos(title[0] * scale, title[1] * scale);
        context.waitTicks(1);
        context.getInput().holdMouse(0);
        context.waitTicks(1);
        context.getInput().setCursorPos((title[0] + 90) * scale, (title[1] + 30) * scale);
        context.waitTicks(3);
        context.getInput().releaseMouse(0);
        context.waitTicks(3);
        context.takeScreenshot("v4-moved");
        int moved = context.computeOnClient(client -> Config.INSTANCE.menuDX);
        if (moved < 60) throw new AssertionError("меню не сдвинулось: " + moved);
        context.setScreen(() -> {
            Config.INSTANCE.menuDX = Config.INSTANCE.menuDY = 0;
            return null;
        });

        discord(context);
        music(context);
        version42(context, game);

        // ChunkAnimator: прыжок в новое место
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.chunkAnim = true;
            c.chunkSeconds = 3f;
            c.chunkDepth = 32f;
            client.player.setPitch(20);
        });
        game.getServer().runCommand("tp @p 4000 -60 4000 0 20");
        context.waitTicks(15);
        context.takeScreenshot("v4-chunks-rising");
        game.getClientWorld().waitForChunksRender();
        context.waitTicks(100);
        context.takeScreenshot("v4-chunks-done");
    }

    private static net.minecraft.client.MinecraftClient client() {
        return net.minecraft.client.MinecraftClient.getInstance();
    }

    /** Автоспринт, Fullbright и фраза после убийства. */
    private static void version42(ClientGameTestContext context, TestSingleplayerContext game) {
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.myModel = c.hat = 0;
            c.musicHud = false;
            c.autoSprint = true;
            client.player.setPitch(10);
        });
        context.getInput().holdKey(options -> options.forwardKey);
        context.waitTicks(10);
        boolean sprinting = context.computeOnClient(client -> client.player.isSprinting());
        context.getInput().releaseKey(options -> options.forwardKey);
        if (!sprinting) throw new AssertionError("автоспринт не включил бег");

        // ночь без Fullbright и с ним
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.customTime = true;
            c.timeHours = 0f;
            c.weather = 1;
            c.fog = false;
        });
        context.waitTicks(40);
        context.takeScreenshot("v42-night");
        context.runOnClient(client -> Config.INSTANCE.fullbright = true);
        context.waitTicks(10);
        context.takeScreenshot("v42-fullbright");

        // фраза после смерти цели (вместо игрока проверяем на мобе)
        context.runOnClient(client -> {
            Config c = Config.INSTANCE;
            c.fullbright = false;
            c.timeHours = 12f;
            c.killMessage = true;
        });
        game.getServer().runCommand("execute at @p run summon husk ~ ~ ~3 {NoAI:1b}");
        context.waitTicks(20);
        context.runOnClient(client -> {
            for (var entity : client.world.getEntities()) {
                if (entity instanceof ZombieEntity husk) KillMessage.hit(husk);
            }
        });
        game.getServer().runCommand("kill @e[type=husk]");
        context.waitTicks(30);
        context.takeScreenshot("v42-killtext");
        String sent = context.computeOnClient(client -> KillMessage.last);
        if (!sent.startsWith("GG, ")) throw new AssertionError("фраза не отправлена: " + sent);
    }

    /** Карточка трека, плеер по Escape и окно меню минимальной высоты. */
    private static void music(ClientGameTestContext context) {
        context.runOnClient(client -> {
            try {
                java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(96, 96,
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                for (int x = 0; x < 96; x++) {
                    for (int y = 0; y < 96; y++) image.setRGB(x, y, (x * 2 << 16) | (y * 2 << 8) | 200);
                }
                Path cover = Files.createTempFile("cover", ".png");
                javax.imageio.ImageIO.write(image, "png", cover.toFile());
                NowPlaying.set(new NowPlaying.Track("Очень хорошая песня", "Тестовый артист", true, 61, 200,
                        cover.toString(), System.currentTimeMillis()));
            } catch (IOException e) {
                throw new AssertionError(e);
            }
            Config c = Config.INSTANCE;
            c.musicHud = c.musicPause = true;
            c.musicX = c.musicY = -1;
            c.watermark = false;
        });
        context.waitTicks(10);
        context.takeScreenshot("v41-card");

        context.setScreen(() -> new GameMenuScreen(true));
        context.waitTicks(5);
        PlayerWidget[] widget = new PlayerWidget[1];
        context.runOnClient(client -> widget[0] = Screens.getButtons(client.currentScreen).stream()
                .filter(w -> w instanceof PlayerWidget).map(w -> (PlayerWidget) w).findFirst()
                .orElseThrow(() -> new AssertionError("нет плеера в меню паузы")));
        int[] quiet = widget[0].sliderPoint(0.3f), next = widget[0].button(2);
        click(context, quiet[0], quiet[1]);
        context.waitTicks(3);
        int volume = context.computeOnClient(client -> Social.volumeLevel);
        if (Math.abs(volume - 30) > 3) throw new AssertionError("ползунок громкости: " + volume);
        click(context, next[0], next[1]);
        context.waitTicks(3);
        context.takeScreenshot("v41-pause");

        context.setScreen(() -> {
            Config c = Config.INSTANCE;
            c.menuHeight = 140;
            c.menuStyle = 0;
            c.menuDX = c.menuDY = 0;
            MenuScreen.tab = 6;
            return new MenuScreen();
        });
        context.waitTicks(5);
        context.takeScreenshot("v41-small-menu");

        // сколько граней рисует каждая моделька за кадр
        context.setScreen(() -> null);
        NowPlaying.set(null);
        context.runOnClient(client -> client.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
        for (int model = 1; model < Models.NAMES.length; model++) {
            int m = model;
            context.runOnClient(client -> {
                Config.INSTANCE.myModel = m;
                Config.INSTANCE.hat = 0;
            });
            context.waitTicks(10);
            context.takeScreenshot("v41-model-" + model);
            Mesh.quads = 0;
            context.waitTick();
            System.out.println("MODEL " + m + " quads " + context.computeOnClient(client -> Mesh.quads));
        }
        context.runOnClient(client -> client.options.setPerspective(Perspective.FIRST_PERSON));
    }

    /** Поддельный Discord на локальном сокете: проверяем, что мод шлёт статус. */
    private static void discord(ClientGameTestContext context) {
        Path path = Path.of("/tmp/discord-ipc-0");
        StringBuffer received = new StringBuffer();
        try {
            Files.deleteIfExists(path);
            ServerSocketChannel server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
            server.bind(UnixDomainSocketAddress.of(path));
            Thread thread = new Thread(() -> {
                try (SocketChannel channel = server.accept()) {
                    for (int frame = 0; frame < 2; frame++) {
                        ByteBuffer header = readFully(channel, 8);
                        header.getInt();
                        received.append(new String(readFully(channel, header.getInt()).array(), StandardCharsets.UTF_8));
                        byte[] body = "{\"evt\":\"READY\"}".getBytes(StandardCharsets.UTF_8);
                        ByteBuffer out = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
                        out.putInt(1).putInt(body.length).put(body).flip();
                        while (out.hasRemaining()) channel.write(out);
                    }
                } catch (IOException e) {
                    received.append(e);
                }
            });
            thread.setDaemon(true);
            thread.start();
            context.runOnClient(client -> {
                Config.INSTANCE.discordAppId = "123456789012345678";
                Config.INSTANCE.discord = true;
            });
            for (int i = 0; i < 40 && thread.isAlive(); i++) {
                context.waitTicks(10);
                Thread.sleep(500);
            }
            context.runOnClient(client -> Config.INSTANCE.discord = false);
            server.close();
            Files.deleteIfExists(path);
        } catch (IOException | InterruptedException e) {
            throw new AssertionError(e);
        }
        if (!received.toString().contains("Ijdwth DLC Minecraft 1.21.11")) {
            throw new AssertionError("Discord не получил статус: " + received);
        }
    }

    private static ByteBuffer readFully(SocketChannel channel, int size) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        while (buffer.hasRemaining()) {
            if (channel.read(buffer) < 0) throw new IOException("закрыто");
        }
        return buffer.flip();
    }

    /** Клик по координатам интерфейса. */
    private static void click(ClientGameTestContext context, int x, int y) {
        double scale = context.computeOnClient(client -> (double) client.getWindow().getScaleFactor());
        context.getInput().setCursorPos(x * scale, y * scale);
        context.waitTicks(1);
        context.getInput().pressMouse(0);
    }
}
