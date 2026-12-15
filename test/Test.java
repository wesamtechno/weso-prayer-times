import com.weso.salat.PrayerCalc;
import com.weso.salat.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

public class Test {
    public static void main(String[] a) {
        TimeZone tz = TimeZone.getTimeZone("Africa/Cairo");
        SimpleDateFormat f = new SimpleDateFormat("HH:mm");
        f.setTimeZone(tz);
        String[] names = {"Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha"};
        int[][] dates = {{2026,12,12},{2026,6,21},{2026,1,15},{2026,4,24},{2026,10,29}};
        Method m = Method.EGYPT;
        for (int[] d : dates) {
            PrayerCalc.Times t = PrayerCalc.compute(30.0444, 31.2357, d[0], d[1], d[2], m.fajrAngle, m.ishaAngle, m.ishaMinutes);
            StringBuilder sb = new StringBuilder();
            sb.append(d[0]).append('-').append(d[1]).append('-').append(d[2]).append("  ");
            for (int i = 0; i < 6; i++) sb.append(names[i]).append("=").append(f.format(new Date(t.millis[i]))).append("  ");
            sb.append(" | offset=").append(tz.getOffset(t.millis[2]) / 3600000.0).append("h");
            System.out.println(sb);
        }
    }
}
