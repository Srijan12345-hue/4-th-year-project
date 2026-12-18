package com.example.demo.navigation;

import com.example.demo.classroom.ClassroomService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Walking map of the campus for students.
 * Each place is a point on the map. The walkways between the places form a
 * small graph with the distance in metres. A route is the shortest walk.
 * The classroom and the lab allotted to the signed-in student are added to
 * the map next to their building, so the student can get directions to them.
 */
@Service
public class NavigationService {

    private static final int WALK_METRES_PER_MINUTE = 70;

    public record Place(String id, String name, String category, String description, double x, double y) {
    }

    public record Walkway(String from, String to, int metres) {
    }

    public record MapView(List<Place> places, List<Walkway> walkways) {
    }

    public record RouteView(Place from, Place to, int distanceMetres, int minutes,
                            List<Place> path, List<String> steps) {
    }

    private record Hop(String id, int metres) {
    }

    private record Campus(List<Place> places, List<Walkway> walkways) {
    }

    private static final List<Place> PLACES = List.of(
            new Place("main-gate", "Main Gate", "Gate",
                    "The front gate of the college on the main road.", 50, 94),
            new Place("admin-office", "Admin Office", "Office",
                    "Admissions, fees, certificates and the principal's office.", 28, 78),
            new Place("academic-a", "Academic Block A", "Academic",
                    "Classrooms and labs of the first and second year.", 18, 54),
            new Place("academic-b", "Academic Block B", "Academic",
                    "Classrooms and labs of the third and fourth year.", 42, 50),
            new Place("central-library", "Central Library", "Library",
                    "Books, the reading hall and the online library desk.", 68, 62),
            new Place("auditorium", "Auditorium", "Events",
                    "Seminars, guest talks and college functions.", 84, 72),
            new Place("canteen", "Canteen", "Food",
                    "Snacks, meals and the canteen counter.", 72, 38),
            new Place("boys-hostel", "Boys Hostel", "Hostel",
                    "Boys hostel block and the warden office.", 14, 24),
            new Place("girls-hostel", "Girls Hostel", "Hostel",
                    "Girls hostel block and the warden office.", 34, 20),
            new Place("sports-ground", "Sports Ground", "Sports",
                    "Playground, track and the sports room.", 56, 16),
            new Place("bus-stand", "Bus Stand", "Transport",
                    "College buses and the campus bus stop.", 86, 88),
            new Place("medical-room", "Medical Room", "Health",
                    "First aid and the campus nurse.", 10, 72)
    );

    private static final List<Walkway> WALKWAYS = List.of(
            edge("main-gate", "admin-office", 110),
            edge("main-gate", "central-library", 120),
            edge("main-gate", "bus-stand", 95),
            edge("admin-office", "academic-a", 90),
            edge("admin-office", "medical-room", 70),
            edge("academic-a", "academic-b", 75),
            edge("academic-a", "boys-hostel", 95),
            edge("academic-b", "central-library", 90),
            edge("academic-b", "canteen", 70),
            edge("academic-b", "girls-hostel", 80),
            edge("central-library", "auditorium", 65),
            edge("central-library", "canteen", 80),
            edge("canteen", "sports-ground", 75),
            edge("canteen", "auditorium", 85),
            edge("boys-hostel", "girls-hostel", 70),
            edge("girls-hostel", "sports-ground", 80),
            edge("auditorium", "bus-stand", 70),
            edge("sports-ground", "bus-stand", 105)
    );

    private final ClassroomService classroomService;

    public NavigationService(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    /** Every place on the campus map, with the student's classroom and lab. */
    public MapView map(User user) {
        Campus campus = campusFor(user);
        return new MapView(campus.places(), campus.walkways());
    }

    /** The shortest walking path from one place to another. */
    public RouteView route(User user, String fromValue, String toValue) {
        Campus campus = campusFor(user);
        Place from = find(campus.places(), fromValue);
        Place to = find(campus.places(), toValue);

        if (from.id().equals(to.id())) {
            return new RouteView(from, to, 0, 0, List.of(from),
                    List.of("You are already at " + from.name() + "."));
        }

        Map<String, List<Walkway>> graph = buildGraph(campus.walkways());
        Map<String, Integer> best = new HashMap<>();
        Map<String, String> cameFrom = new HashMap<>();
        PriorityQueue<Hop> open = new PriorityQueue<>(Comparator.comparingInt(Hop::metres));
        best.put(from.id(), 0);
        open.add(new Hop(from.id(), 0));

        while (!open.isEmpty()) {
            Hop hop = open.poll();
            if (hop.metres() > best.getOrDefault(hop.id(), Integer.MAX_VALUE)) {
                continue;
            }
            if (hop.id().equals(to.id())) {
                break;
            }
            for (Walkway walkway : graph.getOrDefault(hop.id(), List.of())) {
                String other = walkway.from().equals(hop.id()) ? walkway.to() : walkway.from();
                int next = hop.metres() + walkway.metres();
                if (next < best.getOrDefault(other, Integer.MAX_VALUE)) {
                    best.put(other, next);
                    cameFrom.put(other, hop.id());
                    open.add(new Hop(other, next));
                }
            }
        }

        if (!best.containsKey(to.id())) {
            throw new NotFoundException("No walking path links " + from.name() + " and " + to.name());
        }

        List<Place> path = new ArrayList<>();
        for (String id = to.id(); id != null; id = cameFrom.get(id)) {
            path.add(find(campus.places(), id));
            if (id.equals(from.id())) {
                break;
            }
        }
        path = path.reversed();

        List<String> steps = new ArrayList<>();
        steps.add("Start at " + from.name() + ".");
        int total = 0;
        for (int i = 1; i < path.size(); i++) {
            Place a = path.get(i - 1);
            Place b = path.get(i);
            int metres = metresBetween(graph, a.id(), b.id());
            total += metres;
            steps.add("Walk " + metres + " m " + direction(a, b) + " to " + b.name() + ".");
        }

        int minutes = Math.max(1, (int) Math.ceil(total / (double) WALK_METRES_PER_MINUTE));
        return new RouteView(from, to, total, minutes, path, steps);
    }

    /** Places on the campus map that match a word in the name, type or description. */
    public List<Place> search(User user, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return List.of();
        }
        Campus campus = campusFor(user);
        return campus.places().stream()
                .filter(place -> matches(place, needle))
                .sorted(Comparator.comparingInt((Place place) -> rank(place, needle))
                        .thenComparing(Place::name))
                .toList();
    }

    private static boolean matches(Place place, String needle) {
        return contains(place.name(), needle)
                || contains(place.category(), needle)
                || contains(place.description(), needle);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    /** A name that starts with the word comes first, then a name that contains it. */
    private static int rank(Place place, String needle) {
        String name = place.name() == null ? "" : place.name().toLowerCase(Locale.ROOT);
        if (name.startsWith(needle)) {
            return 0;
        }
        return name.contains(needle) ? 1 : 2;
    }

    // ------------------------------------------------------ student's own rooms

    /**
     * The static campus plus the classroom and the lab of this student.
     * Each room sits next to the map place of its building and is joined to
     * that place by a short walk.
     */
    private Campus campusFor(User user) {
        List<Place> places = new ArrayList<>(PLACES);
        List<Walkway> walkways = new ArrayList<>(WALKWAYS);
        try {
            ClassroomService.MyClassView mine = classroomService.myClass(user);
            if (mine != null && mine.allotted()) {
                addMyRoom(places, walkways, mine, "my-classroom", "Your classroom",
                        mine.classroom(), mine.classroomBuilding(), 11, 5, 20);
                addMyRoom(places, walkways, mine, "my-lab", "Your lab",
                        mine.lab(), mine.labBuilding(), 5, 13, 25);
            }
        } catch (NotFoundException ignored) {
            // An account without a student record still sees the campus map.
        }
        return new Campus(List.copyOf(places), List.copyOf(walkways));
    }

    private static void addMyRoom(List<Place> places, List<Walkway> walkways,
                                  ClassroomService.MyClassView mine, String id, String name,
                                  String number, String building,
                                  double offsetX, double offsetY, int metres) {
        if (number == null || number.isBlank()) {
            return;
        }
        Place anchor = anchorFor(building);
        double stepX = anchor.x() > 50 ? -1 : 1;
        double stepY = anchor.y() > 50 ? -1 : 1;
        double x = clamp(anchor.x() + stepX * offsetX);
        double y = clamp(anchor.y() + stepY * offsetY);

        StringBuilder detail = new StringBuilder("Room ").append(number.trim());
        if (building != null && !building.isBlank()) {
            detail.append(", ").append(building.trim());
        }
        if (mine.section() != null && !mine.section().isBlank()) {
            detail.append(" · Section ").append(mine.section());
            if (mine.year() != null) {
                detail.append(", Year ").append(mine.year());
            }
        }

        places.add(new Place(id, name, "Your room", detail.toString(), x, y));
        walkways.add(new Walkway(id, anchor.id(), metres));
    }

    /** The map place of a building name, or Academic Block A when it does not match. */
    private static Place anchorFor(String building) {
        if (building != null && !building.isBlank()) {
            String needle = building.trim().toLowerCase(Locale.ROOT);
            if (needle.length() >= 3) {
                for (Place place : PLACES) {
                    String hay = place.name().toLowerCase(Locale.ROOT);
                    if (hay.contains(needle) || needle.contains(hay)) {
                        return place;
                    }
                }
            }
        }
        return find(PLACES, "academic-a");
    }

    // ------------------------------------------------------------------ helpers

    private static Walkway edge(String from, String to, int metres) {
        return new Walkway(from, to, metres);
    }

    private static Map<String, List<Walkway>> buildGraph(List<Walkway> walkways) {
        Map<String, List<Walkway>> graph = new HashMap<>();
        for (Walkway walkway : walkways) {
            for (String end : List.of(walkway.from(), walkway.to())) {
                List<Walkway> edges = graph.get(end);
                if (edges == null) {
                    edges = new ArrayList<>();
                    graph.put(end, edges);
                }
                edges.add(walkway);
            }
        }
        return graph;
    }

    private static Place find(List<Place> places, String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Choose a place on the campus map");
        }
        String key = value.trim();
        return places.stream()
                .filter(place -> place.id().equalsIgnoreCase(key) || place.name().equalsIgnoreCase(key))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Place " + key + " is not on the campus map"));
    }

    private static int metresBetween(Map<String, List<Walkway>> graph, String fromId, String toId) {
        for (Walkway walkway : graph.getOrDefault(fromId, List.of())) {
            boolean match = (walkway.from().equals(fromId) && walkway.to().equals(toId))
                    || (walkway.from().equals(toId) && walkway.to().equals(fromId));
            if (match) {
                return walkway.metres();
            }
        }
        return 0;
    }

    private static double clamp(double value) {
        return Math.max(4, Math.min(96, value));
    }

    /** Compass direction on the map. The top of the map is north. */
    private static String direction(Place from, Place to) {
        double degrees = (Math.toDegrees(Math.atan2(to.y() - from.y(), to.x() - from.x())) + 360) % 360;
        if (degrees < 22.5 || degrees >= 337.5) {
            return "east";
        }
        if (degrees < 67.5) {
            return "south-east";
        }
        if (degrees < 112.5) {
            return "south";
        }
        if (degrees < 157.5) {
            return "south-west";
        }
        if (degrees < 202.5) {
            return "west";
        }
        if (degrees < 247.5) {
            return "north-west";
        }
        if (degrees < 292.5) {
            return "north";
        }
        return "north-east";
    }
}
