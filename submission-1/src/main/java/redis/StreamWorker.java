package redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import model.Zone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import service.DistanceUtil;
import service.ZoneEngine;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Component
public class StreamWorker {

    private static final Logger log = LoggerFactory.getLogger(StreamWorker.class);

    private final RedisTemplate<String, String> redis;
    private final ZoneEngine zoneEngine;
    private final ObjectMapper mapper = new ObjectMapper();

    public StreamWorker(RedisTemplate<String, String> redis, ZoneEngine zoneEngine) {
        this.redis = redis;
        this.zoneEngine = zoneEngine;
    }

    // poll every 200ms and block pop with 1s timeout
    @Scheduled(fixedDelay = 200)
    public void poll() {
        try {
            String json = redis.opsForList().rightPop("gps:events", 1, TimeUnit.SECONDS);
            if (json == null) return; // nothing
            Map<String, Object> m = mapper.readValue(json, Map.class);
            processEvent(m);
        } catch (Exception e) {
            log.error("worker error", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void processEvent(Map<String, Object> m) {
        try {
            String vehicleId = String.valueOf(m.get("vehicleId"));
            double lat = Double.parseDouble(String.valueOf(m.get("lat")));
            double lng = Double.parseDouble(String.valueOf(m.get("lng")));
            long ts = Long.parseLong(String.valueOf(m.get("ts")));

            String liveKey = "vehicle:" + vehicleId + ":live";
            Map<Object, Object> live = redis.opsForHash().entries(liveKey);
            Set<String> prevZones = new HashSet<>();
            long lastTs = 0;
            if (live != null && !live.isEmpty()) {
                Object zonesVal = live.get("zones");
                if (zonesVal != null) {
                    String[] arr = mapper.readValue(zonesVal.toString(), String[].class);
                    prevZones.addAll(Arrays.asList(arr));
                }
                Object tsObj = live.get("last_ts");
                if (tsObj != null) lastTs = Long.parseLong(tsObj.toString());
            }

            // ignore old/duplicate
            if (ts <= lastTs) return;

            // naive linear scan
            Set<String> current = new HashSet<>();
            for (Zone z : zoneEngine.getZones()) {
                double d = DistanceUtil.distanceMeters(z.getCenterLat(), z.getCenterLng(), lat, lng);
                if (d <= z.getRadiusMeters()) current.add(z.getId());
            }

            Set<String> entered = new HashSet<>(current);
            entered.removeAll(prevZones);

            Set<String> exited = new HashSet<>(prevZones);
            exited.removeAll(current);

            // push per-vehicle events and trim
            for (String zid : entered) {
                Map<String, Object> ev = Map.of(
                        "vehicleId", vehicleId,
                        "type", "enter",
                        "zone", zid,
                        "ts", ts,
                        "lat", lat,
                        "lng", lng
                );
                try {
                    String evJson = mapper.writeValueAsString(ev);
                    String vlist = "vehicle:" + vehicleId + ":events";
                    redis.opsForList().leftPush(vlist, evJson);
                    redis.opsForList().trim(vlist, 0, 999); // keep last 1000
                } catch (Exception ex) {
                    log.error("error pushing enter event", ex);
                }
            }

            for (String zid : exited) {
                Map<String, Object> ev = Map.of(
                        "vehicleId", vehicleId,
                        "type", "exit",
                        "zone", zid,
                        "ts", ts,
                        "lat", lat,
                        "lng", lng
                );
                try {
                    String evJson = mapper.writeValueAsString(ev);
                    String vlist = "vehicle:" + vehicleId + ":events";
                    redis.opsForList().leftPush(vlist, evJson);
                    redis.opsForList().trim(vlist, 0, 999);
                } catch (Exception ex) {
                    log.error("error pushing exit event", ex);
                }
            }

            // update live hash
            Map<String, String> updates = new HashMap<>();
            updates.put("zones", mapper.writeValueAsString(current.toArray(new String[0])));
            updates.put("last_ts", String.valueOf(ts));
            updates.put("lat", String.valueOf(lat));
            updates.put("lng", String.valueOf(lng));
            redis.opsForHash().putAll(liveKey, updates);

        } catch (Exception e) {
            log.error("processEvent error", e);
        }
    }
}
