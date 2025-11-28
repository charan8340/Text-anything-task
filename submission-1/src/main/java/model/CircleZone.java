package model;

public class CircleZone implements Zone {
    private final String id;
    private final double centerLat;
    private final double centerLng;
    private final double radiusMeters;

    public CircleZone(String id, double centerLat, double centerLng, double radiusMeters) {
        this.id = id;
        this.centerLat = centerLat;
        this.centerLng = centerLng;
        this.radiusMeters = radiusMeters;
    }

    @Override public String getId() { return id; }
    @Override public double getCenterLat() { return centerLat; }
    @Override public double getCenterLng() { return centerLng; }
    @Override public double getRadiusMeters() { return radiusMeters; }

    @Override
    public String toString() {
        return "CircleZone{" + id + "," + centerLat + "," + centerLng + "," + radiusMeters + "}";
    }
}
