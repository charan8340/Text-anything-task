package service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.Vehicle;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.util.*;

@Component
public class VehicleEngine {

    private final List<Vehicle> vehicles = new ArrayList<>();
    private final ObjectMapper mapper = new ObjectMapper();
    private final RedisTemplate<String, String> redis;

    @Autowired
    public VehicleEngine(RedisTemplate<String, String> redis) {
        this.redis = redis;
    }

    @PostConstruct
    public void loadVehicles() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("vehicles.json")) {
            if (is == null) throw new RuntimeException("vehicles.json not found in resources");
            List<Map<String, Object>> raw = mapper.readValue(is, new TypeReference<>() {});
            for (Map<String, Object> m : raw) {
                String id = String.valueOf(m.get("id"));
                String name = m.getOrDefault("name", id).toString();
                String phone = m.getOrDefault("phone", "").toString();
                String modelVal = m.getOrDefault("model", "").toString();
                Vehicle v = new Vehicle(id, name, phone, modelVal);
                vehicles.add(v);

                // register in Redis (vehicles:set and vehicle:{id}:info)
                try {
                    redis.opsForSet().add("vehicles:set", id);
                    Map<String, String> info = new HashMap<>();
                    info.put("name", name);
                    info.put("phone", phone);
                    info.put("model", modelVal);
                    redis.opsForHash().putAll("vehicle:" + id + ":info", info);
                } catch (Exception e) {
                    System.out.println("Warning: failed to register vehicle " + id + " to Redis: " + e.getMessage());
                }
            }
            System.out.println("VehicleEngine loaded vehicles: " + vehicles.size());
        } catch (Exception e) {
            throw new RuntimeException("Failed to load vehicles.json", e);
        }
    }

    public List<Vehicle> getVehicles() { return Collections.unmodifiableList(vehicles); }
}
