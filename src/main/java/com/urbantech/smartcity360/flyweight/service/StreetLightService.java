package com.urbantech.smartcity360.flyweight.service;

import java.lang.ref.Reference;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.common.BadRequestException;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.flyweight.pattern.HeavyStreetLight;
import com.urbantech.smartcity360.flyweight.pattern.StreetLight;
import com.urbantech.smartcity360.flyweight.pattern.StreetLightFactory;
import com.urbantech.smartcity360.flyweight.pattern.StreetLightType;
import com.urbantech.smartcity360.flyweight.persistence.StreetLightEntity;
import com.urbantech.smartcity360.flyweight.persistence.StreetLightRepository;

/**
 * Lamp rows live in MySQL. Whenever lamps are loaded into memory they are built through the shared
 * {@link StreetLightFactory}, so thousands of in-memory lamps still point at a handful of specifications.
 */
@Service
public class StreetLightService {

    static final int MAX_LIGHTS = 500_000;
    static final int MAX_BENCHMARK = 200_000;
    private static final int INSERT_CHUNK = 2_000;
    /** Rough JVM sizes behind the memory estimate shown in the stats panel. */
    private static final int CONTEXT_BYTES = 40;
    private static final int SPEC_BYTES = 360;
    private static final String INSERT_SQL =
            "insert into street_lights (pos_x, pos_y, street_no, model, powered_on) values (?, ?, ?, ?, ?)";

    private final StreetLightRepository repository;
    private final JdbcTemplate jdbc;
    private final StreetLightFactory factory = new StreetLightFactory();
    private final Random random = new Random();

    public StreetLightService(StreetLightRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Transactional
    public int generate(int count, String model) {
        if (count < 1) {
            throw new BadRequestException("Count must be at least 1");
        }
        long existing = repository.count();
        if (existing + count > MAX_LIGHTS) {
            throw new BadRequestException("The platform holds at most " + MAX_LIGHTS + " lights; "
                    + (MAX_LIGHTS - existing) + " more can be added");
        }
        boolean mixed = model == null || model.isBlank();
        if (!mixed && !StreetLightFactory.MODELS.contains(model)) {
            throw new BadRequestException("Unknown model: " + model);
        }
        List<Object[]> chunk = new ArrayList<>(INSERT_CHUNK);
        for (int i = 0; i < count; i++) {
            String chosen = mixed ? StreetLightFactory.MODELS.get(random.nextInt(StreetLightFactory.MODELS.size())) : model;
            chunk.add(new Object[]{random.nextInt(20_000), random.nextInt(20_000), 1 + random.nextInt(400), chosen, true});
            if (chunk.size() == INSERT_CHUNK) {
                jdbc.batchUpdate(INSERT_SQL, chunk);
                chunk.clear();
            }
        }
        if (!chunk.isEmpty()) {
            jdbc.batchUpdate(INSERT_SQL, chunk);
        }
        return count;
    }

    @Transactional(readOnly = true)
    public LightPage page(int page, int size, String model, Boolean on) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        String modelFilter = (model == null || model.isBlank()) ? null : model;
        Page<StreetLightEntity> result = repository.search(modelFilter, on, PageRequest.of(safePage, safeSize, Sort.by("id")));
        int hour = LocalTime.now().getHour();
        List<LightView> items = result.getContent().stream().map(row -> toView(hydrate(row), hour)).toList();
        return new LightPage(items, (int) result.getTotalElements(), safePage, safeSize);
    }

    @Transactional
    public LightView toggle(long id) {
        StreetLightEntity row = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Street light not found: " + id));
        row.setPowered(!row.isPowered());
        return toView(hydrate(repository.save(row)), LocalTime.now().getHour());
    }

    @Transactional
    public int setAll(boolean on) {
        return repository.setAllPowered(on);
    }

    @Transactional(readOnly = true)
    public Stats stats() {
        long total = repository.count();
        long lit = repository.countByPowered(true);
        repository.countByModel().forEach(row -> factory.getType((String) row[0]));
        long shared = total * CONTEXT_BYTES + (long) factory.typeCount() * SPEC_BYTES;
        long naive = total * (CONTEXT_BYTES + SPEC_BYTES);
        return new Stats((int) total, lit, factory.typeCount(), factory.requestCount(), shared, naive);
    }

    @Transactional(readOnly = true)
    public List<TypeView> types() {
        Map<String, Long> counts = new HashMap<>();
        repository.countByModel().forEach(row -> counts.put((String) row[0], ((Number) row[1]).longValue()));
        return StreetLightFactory.MODELS.stream().sorted().map(model -> {
            StreetLightType t = factory.getType(model);
            return new TypeView(t.getModel(), t.getDescription(), t.getWattage(), t.getLumens(), t.getColorTempK(),
                    t.schedule(), counts.getOrDefault(model, 0L));
        }).toList();
    }

    /** In-memory comparison of shared versus per-lamp specifications (does not touch the database). */
    public synchronized Benchmark benchmark(int count) {
        if (count < 1000 || count > MAX_BENCHMARK) {
            throw new BadRequestException("Benchmark size must be between 1,000 and " + MAX_BENCHMARK);
        }
        StreetLightFactory benchFactory = new StreetLightFactory();
        long[] flyTime = new long[1];
        long flyBytes = measure(() -> {
            long start = System.nanoTime();
            List<StreetLight> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(new StreetLight(i, i % 20_000, i % 9_000, i % 400,
                        benchFactory.getType(StreetLightFactory.MODELS.get(i % 3)), true));
            }
            flyTime[0] = System.nanoTime() - start;
            return list;
        });

        StreetLightFactory specSource = new StreetLightFactory();
        long[] heavyTime = new long[1];
        long heavyBytes = measure(() -> {
            long start = System.nanoTime();
            List<HeavyStreetLight> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(new HeavyStreetLight(i, i % 20_000, i % 9_000, i % 400,
                        specSource.getType(StreetLightFactory.MODELS.get(i % 3))));
            }
            heavyTime[0] = System.nanoTime() - start;
            return list;
        });

        double saved = heavyBytes > 0 ? 100.0 * (heavyBytes - flyBytes) / heavyBytes : 0;
        return new Benchmark(count, benchFactory.typeCount(), flyBytes, heavyBytes, saved,
                flyTime[0] / 1_000_000.0, heavyTime[0] / 1_000_000.0);
    }

    @Transactional
    public void seedIfEmpty() {
        if (repository.count() == 0) {
            generate(300, null);
        }
    }

    // ---- internals ----

    private StreetLight hydrate(StreetLightEntity row) {
        return new StreetLight(row.getId(), row.getPosX(), row.getPosY(), row.getStreetNo(),
                factory.getType(row.getModel()), row.isPowered());
    }

    private LightView toView(StreetLight l, int hour) {
        StreetLightType t = l.getType();
        return new LightView(l.getId(), l.getX(), l.getY(), l.getStreetNo(), l.isOn(), t.getModel(),
                t.getWattage(), l.currentBrightness(hour));
    }

    private long measure(Supplier<Object> builder) {
        System.gc();
        long before = usedHeap();
        Object held = builder.get();
        System.gc();
        long after = usedHeap();
        Reference.reachabilityFence(held);
        return Math.max(0, after - before);
    }

    private static long usedHeap() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    public record LightView(long id, int x, int y, int streetNo, boolean on, String model, int wattage, int brightness) {
    }

    public record LightPage(List<LightView> items, int total, int page, int size) {
    }

    public record TypeView(String model, String description, int wattage, int lumens, int colorTempK,
                           int[] schedule, long lightsUsingIt) {
    }

    public record Stats(int totalLights, long lightsOn, int sharedTypes, long factoryRequests,
                        long estimatedBytesWithFlyweight, long estimatedBytesWithout) {
    }

    public record Benchmark(int count, int sharedTypes, long flyweightBytes, long naiveBytes, double savedPercent,
                            double flyweightMillis, double naiveMillis) {
    }
}
