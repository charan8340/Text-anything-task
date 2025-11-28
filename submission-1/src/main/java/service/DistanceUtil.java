package service;

public class DistanceUtil {

    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dx = (lat2 - lat1) * 111000.0;
        double dy = (lng2 - lng1) * 111000.0;
        return Math.sqrt(dx*dx + dy*dy);
    }
}
