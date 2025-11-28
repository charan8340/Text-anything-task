# Test-1: Geofence Event Processing

## installation Run with Docker

Prereqs:
- Docker & Docker Compose installed.

Steps:

1. Build & start app + redis
```bash
docker-compose up --build -d
```

2. Assumptions:
- The data is direclty being pushed from the vehicle (continously) so assumed we need asynchronous queue to handle it.
- currently I have assumed the shape of all zones to be center so got their longitude and latitude and radius.
- assumed we have fixed vehicles and fixed zones so created two json files named vehicles.json and zones.json with information.

3. Design decisions:
- Frontend to view the vehicle status of entering or exiting zones.
- Followed MVC design the request gets at controller then from it uses service layers functions to add it to the redis queue.
- from the redis queue it pops from the front and calls the functions to check whether it has exited or entered any zone.
- There can be more shapes of the zone so currently assumed zone to be inteface and shape circle let implement it polygon or any other shape.
- The zone and vehicle zone loads the data from json files to the running server.

4. configuration files needed to run service:
- java, spring boot
- redis
- docker to get the whole project.

5. if given more time I could have improved these feautres: 
- implement event streaming using kafka or any other asynchronous queues so that our application can be more scalable.
- zone checking algorithm using postgis or with any better one.
- authentication and authorization so that we can check the data received from the vehicle is real and mocked (received from actual person or not).
- Database integrations to store the vehicles data so that from the frontend we have dynamic data.
- dynamically adding or removing zones.


6. Performance thinking: 
- using asynchronous queues to keep the application scalable.
- error handling with logging information so that the debugging can be easier.

## What this app does

1. Vehicles POST GPS points to `POST /api/location`.
2. The controller **pushes the raw point into a Redis queue** (`gps:events`) — this keeps the HTTP handler fast and avoids data loss.
3. A worker pops items from that Redis queue and checks zones (loaded from `zones.json`) to generate:
   - `enter` events
   - `exit` events
4. Worker updates per-vehicle live state and per-vehicle event lists in Redis.
5. A minimal frontend reads known vehicles and per-vehicle events to display them.

---

## Why are using Redis queue?
as we are getting coordinates directly they can be flowed so we asynchronous queues (redis) which stores the vechicle sent coordinate and our http endpoint simply sends received and doesn't wait to send the response.

- We **store coordinates in Redis** as a FIFO queue (`gps:events`) right when they arrive.
- The worker processes these coordinates asynchronously (one-by-one).
- This avoids overload, keeps the API fast, and prevents losing data when there are bursts.


## How entry/exit detection works - algorithm to detect the coordinate entered or exited any zone.

1. Worker pops a coordinate from `gps:events`.
2. Load `vehicle:{id}:live` to get previous zones and last timestamp.
3. If `ts` is older than `last_ts`, ignore (prevents re-processing older updates).
4. For each zone in `zones.json`:
   - compute distance from point to zone center
   - if `distance <= radius` -> point is inside that zone
5. Compare `previous zones` and `current zones`:
   - `entered = current - previous`
   - `exited = previous - current`
6. For each entered/exited zone: push an event into `geofence:vehicle:{id}:events`.
7. Update `vehicle:{id}:live` with new zones, coords, and timestamp.

---

## How to run (local)

1. Start Redis (example with Docker):

- docker run --name geofence-redis -p 6379:6379 -d redis:7
- mvn clean package
- mvn spring-boot:run
- The application or front end page runs at: http://localhost:8080/
- There we can select the vehicle details to check it's status of entered any zone or exited.
