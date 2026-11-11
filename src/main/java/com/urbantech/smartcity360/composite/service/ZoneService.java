package com.urbantech.smartcity360.composite.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.common.BadRequestException;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.common.Refs;
import com.urbantech.smartcity360.composite.pattern.Building;
import com.urbantech.smartcity360.composite.pattern.PowerState;
import com.urbantech.smartcity360.composite.pattern.Zone;
import com.urbantech.smartcity360.composite.pattern.ZoneComponent;
import com.urbantech.smartcity360.composite.pattern.ZoneType;
import com.urbantech.smartcity360.composite.persistence.ZoneEntity;
import com.urbantech.smartcity360.composite.persistence.ZoneRepository;

/**
 * Stores zones as rows and, for every request, rebuilds the Composite tree from them. Commands run on the
 * in-memory tree (the pattern) and the resulting power changes are written back in the same transaction.
 */
@Service
public class ZoneService {

    private static final String PREFIX = "Z";

    private final ZoneRepository zones;

    public ZoneService(ZoneRepository zones) {
        this.zones = zones;
    }

    @Transactional(readOnly = true)
    public ZoneDto tree() {
        return toDto(loadModel().root);
    }

    @Transactional(readOnly = true)
    public ZoneDto get(String id) {
        return toDto(loadModel().find(id));
    }

    @Transactional(readOnly = true)
    public OperationResult usage(String id) {
        ZoneComponent zone = loadModel().find(id);
        return result(zone, "REPORT_USAGE", 0, zone.getName() + " is drawing " + format(zone.reportUsage())
                + " kWh across " + zone.buildingCount() + " buildings");
    }

    @Transactional
    public OperationResult shutdown(String id) {
        Model model = loadModel();
        ZoneComponent zone = model.find(id);
        int affected = zone.shutdownPower();
        savePowerChanges(model);
        String message = affected == 0 ? zone.getName() + " is already shut down, so nothing changed"
                : "Power cut to " + affected + " building(s) under " + zone.getName();
        return result(zone, "SHUTDOWN_POWER", affected, message);
    }

    @Transactional
    public OperationResult restore(String id) {
        Model model = loadModel();
        ZoneComponent zone = model.find(id);
        int affected = zone.restorePower();
        savePowerChanges(model);
        String message = affected == 0 ? zone.getName() + " is already fully powered, so nothing changed"
                : "Power restored to " + affected + " building(s) under " + zone.getName();
        return result(zone, "RESTORE_POWER", affected, message);
    }

    @Transactional
    public ZoneDto addChild(String parentRef, String name, Double loadKwh) {
        long parentId = Refs.parse(PREFIX, parentRef);
        ZoneEntity parent = zones.findById(parentId).orElseThrow(() -> new NotFoundException("Zone not found: " + parentRef));
        if (parent.getType() == ZoneType.BUILDING) {
            throw new BadRequestException("Buildings cannot contain other zones");
        }
        if (name == null || name.isBlank()) {
            throw new BadRequestException("Name is required");
        }
        ZoneType childType = parent.getType().childType();
        boolean building = childType == ZoneType.BUILDING;
        if (building && (loadKwh == null || loadKwh <= 0)) {
            throw new BadRequestException("A building needs a load greater than 0 kWh");
        }
        ZoneEntity saved = zones.save(new ZoneEntity(name.trim(), childType, building ? loadKwh : null, parentId));
        return new ZoneDto(Refs.format(PREFIX, saved.getId()), saved.getName(), childType, building ? loadKwh : 0.0,
                building ? 1 : 0, PowerState.ON, List.of());
    }

    @Transactional
    public void delete(String id) {
        Model model = loadModel();
        ZoneComponent node = model.find(id);
        if (node == model.root) {
            throw new BadRequestException("The city root cannot be deleted");
        }
        List<Long> ids = new ArrayList<>();
        collectIds(node, ids);
        zones.deleteAllById(ids);
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        Model model = loadModel();
        long districts = model.rows.values().stream().filter(z -> z.getType() == ZoneType.DISTRICT).count();
        long streets = model.rows.values().stream().filter(z -> z.getType() == ZoneType.STREET).count();
        return new Summary((int) districts, (int) streets, model.root.buildingCount(), model.root.reportUsage(),
                model.root.getPowerState());
    }

    @Transactional
    public void seedIfEmpty() {
        if (zones.count() > 0) {
            return;
        }
        Random random = new Random(42);
        ZoneEntity city = zones.save(new ZoneEntity("Metro City", ZoneType.CITY, null, null));
        for (String name : new String[]{"Central", "Harbour", "Greenfield"}) {
            ZoneEntity district = zones.save(new ZoneEntity(name + " District", ZoneType.DISTRICT, null, city.getId()));
            for (int s = 1; s <= 3; s++) {
                ZoneEntity street = zones.save(new ZoneEntity(name + " Street " + s, ZoneType.STREET, null, district.getId()));
                for (int b = 1; b <= 4; b++) {
                    zones.save(new ZoneEntity("Building " + s + "-" + b, ZoneType.BUILDING,
                            40.0 + random.nextInt(260), street.getId()));
                }
            }
        }
    }

    // ---- internals ----

    /** The rows plus the Composite tree built from them. */
    private static final class Model {
        final Map<Long, ZoneEntity> rows = new LinkedHashMap<>();
        final Map<Long, ZoneComponent> nodes = new LinkedHashMap<>();
        ZoneComponent root;

        ZoneComponent find(String ref) {
            ZoneComponent node = nodes.get(Refs.parse(PREFIX, ref));
            if (node == null) {
                throw new NotFoundException("Zone not found: " + ref);
            }
            return node;
        }
    }

    private Model loadModel() {
        Model model = new Model();
        List<ZoneEntity> all = zones.findAllByOrderByIdAsc();
        for (ZoneEntity row : all) {
            model.rows.put(row.getId(), row);
            model.nodes.put(row.getId(), toComponent(row));
        }
        for (ZoneEntity row : all) {
            if (row.getParentId() == null) {
                if (model.root == null) {
                    model.root = model.nodes.get(row.getId());
                }
            } else {
                ZoneComponent parent = model.nodes.get(row.getParentId());
                if (parent == null) {
                    throw new IllegalStateException("Zone " + row.getId() + " refers to a missing parent");
                }
                parent.add(model.nodes.get(row.getId()));
            }
        }
        if (model.root == null) {
            throw new NotFoundException("No city has been set up yet");
        }
        return model;
    }

    private static ZoneComponent toComponent(ZoneEntity row) {
        String ref = Refs.format(PREFIX, row.getId());
        return row.getType() == ZoneType.BUILDING
                ? new Building(ref, row.getName(), row.getLoadKwh() == null ? 0 : row.getLoadKwh(), row.isPowered())
                : new Zone(ref, row.getName(), row.getType());
    }

    /** Writes back only the buildings whose power state was changed by the command. */
    private void savePowerChanges(Model model) {
        List<ZoneEntity> changed = new ArrayList<>();
        for (ZoneEntity row : model.rows.values()) {
            if (row.getType() != ZoneType.BUILDING) {
                continue;
            }
            boolean on = model.nodes.get(row.getId()).getPowerState() == PowerState.ON;
            if (on != row.isPowered()) {
                row.setPowered(on);
                changed.add(row);
            }
        }
        if (!changed.isEmpty()) {
            zones.saveAll(changed);
        }
    }

    private void collectIds(ZoneComponent node, List<Long> out) {
        out.add(Refs.parse(PREFIX, node.getId()));
        node.getChildren().forEach(child -> collectIds(child, out));
    }

    private OperationResult result(ZoneComponent zone, String action, int affected, String message) {
        return new OperationResult(zone.getId(), zone.getName(), action, affected, zone.reportUsage(),
                zone.getPowerState(), message);
    }

    private ZoneDto toDto(ZoneComponent node) {
        List<ZoneDto> kids = node.getChildren().stream().map(this::toDto).toList();
        return new ZoneDto(node.getId(), node.getName(), node.getType(), node.reportUsage(),
                node.buildingCount(), node.getPowerState(), kids);
    }

    private static String format(double value) {
        return String.format("%.1f", value);
    }

    public record ZoneDto(String id, String name, ZoneType type, double usageKwh, int buildingCount,
                          PowerState powerState, List<ZoneDto> children) {
    }

    public record OperationResult(String zoneId, String zoneName, String action, int buildingsAffected,
                                  double usageKwh, PowerState powerState, String message) {
    }

    public record Summary(int districts, int streets, int buildings, double usageKwh, PowerState powerState) {
    }
}
