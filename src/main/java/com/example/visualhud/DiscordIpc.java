package com.example.visualhud;

import com.google.gson.JsonObject;

import java.io.Closeable;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Связь с приложением Discord на этом же компьютере (Rich Presence). */
public final class DiscordIpc implements Closeable {
    private RandomAccessFile pipe;
    private SocketChannel socket;

    public DiscordIpc(String appId) throws IOException {
        open();
        JsonObject hello = new JsonObject();
        hello.addProperty("v", 1);
        hello.addProperty("client_id", appId);
        String answer = exchange(0, hello.toString());
        if (!answer.contains("READY")) {
            close();
            throw new IOException("Discord отклонил подключение: " + answer);
        }
    }

    private void open() throws IOException {
        boolean windows = System.getProperty("os.name", "").toLowerCase().startsWith("win");
        for (int i = 0; i < 10; i++) {
            if (windows) {
                try {
                    pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                    return;
                } catch (IOException ignored) {
                }
                continue;
            }
            for (String dir : new String[]{System.getenv("XDG_RUNTIME_DIR"), System.getenv("TMPDIR"), "/tmp"}) {
                if (dir == null) continue;
                Path path = Path.of(dir, "discord-ipc-" + i);
                if (!Files.exists(path)) continue;
                try {
                    socket = SocketChannel.open(StandardProtocolFamily.UNIX);
                    socket.connect(UnixDomainSocketAddress.of(path));
                    return;
                } catch (IOException e) {
                    socket.close();
                    socket = null;
                }
            }
        }
        throw new IOException("Discord не запущен");
    }

    private String exchange(int opcode, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer out = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(opcode).putInt(body.length).put(body).flip();
        if (pipe != null) {
            pipe.write(out.array());
        } else {
            while (out.hasRemaining()) socket.write(out);
        }
        ByteBuffer header = read(8);
        header.getInt();
        int length = header.getInt();
        if (length < 0 || length > 65536) throw new IOException("плохой ответ Discord");
        return new String(read(length).array(), StandardCharsets.UTF_8);
    }

    private ByteBuffer read(int size) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        if (pipe != null) {
            pipe.readFully(buffer.array());
            return buffer;
        }
        while (buffer.hasRemaining()) {
            if (socket.read(buffer) < 0) throw new IOException("Discord закрыл соединение");
        }
        return buffer.flip();
    }

    public void activity(String details, String state, long startSeconds, String imageUrl) throws IOException {
        JsonObject activity = new JsonObject();
        if (!imageUrl.isEmpty()) {
            JsonObject assets = new JsonObject();
            assets.addProperty("large_image", imageUrl);
            if (state.length() >= 2) assets.addProperty("large_text", state);
            activity.add("assets", assets);
        }
        activity.addProperty("details", details);
        if (!state.isEmpty()) activity.addProperty("state", state);
        JsonObject time = new JsonObject();
        time.addProperty("start", startSeconds);
        activity.add("timestamps", time);
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);
        JsonObject frame = new JsonObject();
        frame.addProperty("cmd", "SET_ACTIVITY");
        frame.add("args", args);
        frame.addProperty("nonce", UUID.randomUUID().toString());
        exchange(1, frame.toString());
    }

    @Override
    public void close() throws IOException {
        if (pipe != null) pipe.close();
        if (socket != null) socket.close();
    }
}
