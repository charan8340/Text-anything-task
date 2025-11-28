package util;
import model.CircleZone;

public class ZoneMatchUtil {

    public static boolean isInsideCircle(double lat, double lon, CircleZone z) {
        double R = 6371000;

        double dLat = Math.toRadians(z.getCenterLat() - lat);
        double dLon = Math.toRadians(z.getCenterLng() - lon);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat))
                * Math.cos(Math.toRadians(z.getCenterLat()))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double distance = R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return distance <= z.getRadiusMeters();
    }
}
