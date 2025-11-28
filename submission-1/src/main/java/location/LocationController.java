package location;

import org.springframework.web.bind.annotation.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api")
public class LocationController {

    private final RedisTemplate<String, String> redis;
    private final ObjectMapper mapper = new ObjectMapper();

    public LocationController(RedisTemplate<String, String> redis) {
        this.redis = redis;
    }

    // POST /api/location -> push JSON to gps:events list
    @PostMapping("/location")
    public ResponseEntity<?> receive(@RequestBody Map<String, Object> body) {
        if (!body.containsKey("vehicleId") || !body.containsKey("lat")
                || !body.containsKey("lng") || !body.containsKey("ts")) {
            return ResponseEntity.badRequest().body("vehicleId, lat, lng, ts required");
        }

        String vehicleId = String.valueOf(body.get("vehicleId"));
        Boolean known = redis.opsForSet().isMember("vehicles:set", vehicleId);
        if (known == null || !known) {
            return ResponseEntity.badRequest().body("unknown vehicleId: " + vehicleId);
        }

        try {
            String json = mapper.writeValueAsString(body);
            redis.opsForList().leftPush("gps:events", json);
            return ResponseEntity.accepted().body("stored");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("error storing event");
        }
    }

    @GetMapping("/vehicles")
    public ResponseEntity<List<String>> listVehicles() {
        Set<String> ids = redis.opsForSet().members("vehicles:set");
        if (ids == null) return ResponseEntity.ok(Collections.emptyList());
        List<String> list = new ArrayList<>(ids);
        Collections.sort(list);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/vehicles/{id}/events")
    public ResponseEntity<List<Map<String, Object>>> getVehicleEvents(@PathVariable("id") String id,
                                                                      @RequestParam(value="limit", defaultValue="100") int limit) {
        String listKey = "vehicle:" + id + ":events";
        List<String> raw = redis.opsForList().range(listKey, 0, limit - 1);
        if (raw == null) raw = Collections.emptyList();
        List<Map<String,Object>> out = new ArrayList<>();
        for (String s : raw) {
            try {
                Map<String,Object> m = mapper.readValue(s, Map.class);
                out.add(m);
            } catch (Exception ex) { }
        }
        return ResponseEntity.ok(out);
    }

    @GetMapping("/health-check")
    public ResponseEntity<String> hc() { return ResponseEntity.ok("ok"); }

    @PostMapping("/bootstrap/vehicles")
    public ResponseEntity<String> bootstrap() {
        Set<String> ids = redis.opsForSet().members("vehicles:set");
        return ResponseEntity.ok("vehicles in set: " + (ids == null ? 0 : ids.size()));
    }
}
