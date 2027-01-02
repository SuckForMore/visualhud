import com.example.visualhud.Media;

/** Проверка на Windows: вызовы системных функций не роняют Java. */
public class MediaCheck {
    public static void main(String[] args) {
        System.out.println("windows=" + Media.WINDOWS);
        System.out.println("track=[" + Media.nowPlaying() + "]");
        System.out.println("volume=" + Media.volume(0.1f));
        Media.key(Media.PLAY);
        System.out.println("OK");
    }
}
