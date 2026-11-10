package com.urbantech.smartcity360.decorator.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.urbantech.smartcity360.common.BadRequestException;
import com.urbantech.smartcity360.common.NotFoundException;
import com.urbantech.smartcity360.decorator.persistence.EnergyMeter;
import com.urbantech.smartcity360.decorator.persistence.EnergyMeterRepository;
import com.urbantech.smartcity360.decorator.persistence.MeterReading;
import com.urbantech.smartcity360.decorator.persistence.MeterReadingRepository;
import com.urbantech.smartcity360.decorator.persistence.MeterStatus;

/** Meter registry and the stored history of readings sent through the Decorator pipeline. */
@Service
public class MeterService {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final EnergyMeterRepository meters;
    private final MeterReadingRepository readings;

    public MeterService(EnergyMeterRepository meters, MeterReadingRepository readings) {
        this.meters = meters;
        this.readings = readings;
    }

    @Transactional(readOnly = true)
    public List<MeterView> list() {
        return meters.findAllByOrderByCodeAsc().stream().map(this::view).toList();
    }

    @Transactional
    public MeterView register(RegisterMeter request) {
        String code = request.code().trim().toUpperCase();
        if (meters.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("A meter with the code " + code + " is already registered");
        }
        return view(meters.save(new EnergyMeter(code, request.location().trim(), request.status())));
    }

    @Transactional
    public MeterView update(long id, UpdateMeter request) {
        EnergyMeter meter = meters.findById(id).orElseThrow(() -> new NotFoundException("Meter not found"));
        meter.update(request.location().trim(), request.status());
        return view(meters.save(meter));
    }

    @Transactional(readOnly = true)
    public List<ReadingView> readings(long meterId) {
        if (!meters.existsById(meterId)) {
            throw new NotFoundException("Meter not found");
        }
        return readings.findTop20ByMeterIdOrderByIdDesc(meterId).stream().map(MeterService::view).toList();
    }

    /** Fails if the meter does not exist or is offline, so nothing is processed for it. */
    @Transactional(readOnly = true)
    public void requireOnline(long meterId) {
        EnergyMeter meter = meters.findById(meterId).orElseThrow(() -> new NotFoundException("Meter not found"));
        if (meter.getStatus() != MeterStatus.ONLINE) {
            throw new BadRequestException("Meter " + meter.getCode() + " is offline and cannot send readings");
        }
    }

    @Transactional
    public void record(long meterId, String payload, List<String> layerNames, int originalBytes,
                       int transmittedBytes, boolean verified, String note, String user) {
        EnergyMeter meter = meters.findById(meterId).orElseThrow(() -> new NotFoundException("Meter not found"));
        String layers = layerNames.isEmpty() ? "NONE" : String.join(",", layerNames);
        String shortNote = note == null ? null : (note.length() > 300 ? note.substring(0, 300) : note);
        readings.save(new MeterReading(meter, sumKwh(payload), layers, originalBytes, transmittedBytes,
                verified, shortNote, user));
    }

    @Transactional(readOnly = true)
    public MeterStats stats() {
        return new MeterStats(meters.count(), meters.countByStatus(MeterStatus.ONLINE));
    }

    @Transactional
    public void seedIfEmpty() {
        if (meters.count() > 0) {
            return;
        }
        meters.save(new EnergyMeter("M-2041", "Central District, Main Street", MeterStatus.ONLINE));
        meters.save(new EnergyMeter("M-2042", "Central District, Market Street", MeterStatus.ONLINE));
        meters.save(new EnergyMeter("M-3010", "Harbour District, Quay Road", MeterStatus.ONLINE));
        meters.save(new EnergyMeter("M-4005", "Greenfield District, Park Lane", MeterStatus.OFFLINE));
    }

    /** Adds up the "kwh" values of a payload shaped like {"readings":[{"kwh":1.2}, ...]}; null for any other text. */
    static Double sumKwh(String payload) {
        try {
            JsonNode items = JSON.readTree(payload).path("readings");
            if (!items.isArray()) {
                return null;
            }
            double total = 0;
            boolean found = false;
            for (JsonNode item : items) {
                JsonNode value = item.path("kwh");
                if (value.isNumber()) {
                    total += value.asDouble();
                    found = true;
                }
            }
            return found ? Math.round(total * 100.0) / 100.0 : null;
        } catch (Exception e) {
            return null;
        }
    }

    private MeterView view(EnergyMeter m) {
        MeterReading last = readings.findFirstByMeterIdOrderByIdDesc(m.getId()).orElse(null);
        return new MeterView(m.getId(), m.getCode(), m.getLocation(), m.getStatus().name(),
                last == null ? null : last.getRecordedAt(), last == null ? null : last.getTotalKwh(),
                last == null ? null : last.isVerified(), readings.countByMeterId(m.getId()));
    }

    private static ReadingView view(MeterReading r) {
        return new ReadingView(r.getId(), r.getRecordedAt(), r.getTotalKwh(), r.getLayers(), r.getOriginalBytes(),
                r.getTransmittedBytes(), r.isVerified(), r.getNote(), r.getProcessedBy());
    }

    public record MeterView(long id, String code, String location, String status, Instant lastReadingAt,
                            Double lastTotalKwh, Boolean lastVerified, long readingCount) {
    }

    public record ReadingView(long id, Instant recordedAt, Double totalKwh, String layers, int originalBytes,
                              int transmittedBytes, boolean verified, String note, String processedBy) {
    }

    public record RegisterMeter(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{3,30}", message = "use 3 to 30 letters, digits or dashes") String code,
            @NotBlank @Size(max = 80) String location,
            @NotNull MeterStatus status) {
    }

    public record UpdateMeter(@NotBlank @Size(max = 80) String location, @NotNull MeterStatus status) {
    }

    public record MeterStats(long total, long online) {
    }
}
