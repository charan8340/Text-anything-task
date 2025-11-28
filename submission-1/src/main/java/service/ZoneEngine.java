package service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.CircleZone;
import model.Zone;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ZoneEngine {

    private final List<Zone> zones = new ArrayList<>();
    private final ObjectMapper mapper = new ObjectMapper();

    @PostConstruct
    public void loadZones() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("zones.json")) {
            if (is == null) throw new RuntimeException("zones.json not found in resources");
            List<Map<String, Object>> raw = mapper.readValue(is, new TypeReference<>() {});
            for (Map<String, Object> z : raw) {
                String id = String.valueOf(z.get("id"));
                double lat = Double.parseDouble(z.get("centerLat").toString());
                double lng = Double.parseDouble(z.get("centerLng").toString());
                double radius = Double.parseDouble(z.get("radiusMeters").toString());
                zones.add(new CircleZone(id, lat, lng, radius));
            }
            System.out.println("ZoneEngine loaded zones: " + zones.size());
        } catch (Exception e) {
            throw new RuntimeException("Failed to load zones.json", e);
        }
    }

    public List<Zone> getZones() { return zones; }
}
