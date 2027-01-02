import com.example.visualhud.Media;
import com.example.visualhud.NowPlaying;

/** Проверка на Windows: системные вызовы не роняют Java, трек и обложка читаются. */
public class MediaCheck {
    public static void main(String[] args) throws Exception {
        System.out.println("windows=" + Media.WINDOWS);
        System.out.println("volume=" + Media.volume(0.1f) + " set=" + Media.setVolume(0.5f));
        Media.key(Media.PLAY);
        NowPlaying.start("spotify|soundcloud|powershell");
        for (int i = 0; i < 30 && NowPlaying.get() == null; i++) Thread.sleep(1000);
        Thread.sleep(2000);
        var track = NowPlaying.get();
        System.out.println("running=" + NowPlaying.running());
        if (track == null) {
            System.out.println("track=none");
        } else {
            System.out.println("track=" + track.text() + " playing=" + track.playing() + " cover="
                    + (track.cover().isEmpty() ? 0 : java.nio.file.Files.size(java.nio.file.Path.of(track.cover()))));
        }
        NowPlaying.stop();
        System.out.println("OK");
    }
}
