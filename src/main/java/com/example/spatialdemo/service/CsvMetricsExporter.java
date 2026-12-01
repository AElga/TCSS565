package com.example.spatialdemo.service;

import com.example.spatialdemo.config.SimulationProperties;
import com.example.spatialdemo.model.SimulationMetrics;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class CsvMetricsExporter {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private static final String CSV_HEADER = String.join(",",
            "Algorithm Name",
            "Spatial Method",
            "Sort Method",
            "Total Users",
            "Total Drivers",
            "Total Passengers",
            "Completed Users",
            "Completed Drivers",
            "Completed Passengers",
            "User Completion Rate (%)",
            "Solo-Only Drivers",
            "Carpool Drivers",
            "Incomplete Passengers",
            "Never Matched Passengers",
            "Partially Stranded Passengers",
            "Total Legs Attempted",
            "Total Legs Completed",
            "Leg Completion Rate (%)",
            "Total Carpool Leg Matches",
            "Total Vehicles Used",
            "Avg Vehicle Occupancy",
            "Total Origin Detour Dist",
            "Avg Origin Detour Dist",
            "Total Dest Deviation Dist",
            "Avg Dest Deviation Dist",
            "Total Departure Time Diff",
            "Avg Departure Time Diff",
            "Total Passenger Wait Time",
            "Avg Passenger Wait Time",
            "Strategy Time (ms)",
            "Total Sim Time (ms)"
    );

    public Path exportToCsv(SimulationProperties props, List<SimulationMetrics> metricsList) throws IOException {
        Path downloadsDir = resolveDownloadsDirectory();
        Files.createDirectories(downloadsDir);

        String filename = buildFilename(props);
        Path outputPath = downloadsDir.resolve(filename).toAbsolutePath();

        StringBuilder sb = new StringBuilder();
        sb.append(CSV_HEADER).append(System.lineSeparator());

        for (SimulationMetrics m : metricsList) {
            sb.append(String.format(Locale.US,
                    "%s,%s,%s,%d,%d,%d,%d,%d,%d,%.4f,%d,%d,%d,%d,%d,%d,%d,%.4f,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%d",
                    escapeCsv(m.algorithmName()),
                    escapeCsv(m.spatialMethod()),
                    escapeCsv(m.sortMethod()),
                    m.totalUsers(),
                    m.totalDrivers(),
                    m.totalPassengers(),
                    m.completedUsers(),
                    m.completedDrivers(),
                    m.completedPassengers(),
                    m.completionRate() * 100.0,
                    m.soloOnlyDrivers(),
                    m.carpoolDrivers(),
                    m.incompletePassengers(),
                    m.neverMatchedPassengers(),
                    m.partiallyStrandedPassengers(),
                    m.totalLegsAttempted(),
                    m.totalLegsCompleted(),
                    m.legCompletionRate() * 100.0,
                    m.totalCarpoolLegMatches(),
                    m.totalVehiclesUsed(),
                    m.averageVehicleOccupancy(),
                    m.totalOriginDetourDistance(),
                    m.averageOriginDetourDistance(),
                    m.totalDestinationDeviationDistance(),
                    m.averageDestinationDeviationDistance(),
                    m.totalDepartureTimeDifference(),
                    m.averageDepartureTimeDifference(),
                    m.totalPassengerWaitTime(),
                    m.averagePassengerWaitTime(),
                    m.strategyExecutionTimeNs() / 1_000_000.0,
                    m.totalSimulationTimeMs()
            )).append(System.lineSeparator());
        }

        Files.writeString(outputPath, sb.toString(), StandardCharsets.UTF_8);
        return outputPath;
    }

    private Path resolveDownloadsDirectory() {
        String userHome = System.getProperty("user.home");
        return Path.of(userHome, "Downloads");
    }

    private String buildFilename(SimulationProperties p) {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        return String.format(Locale.US,
                "sim_U%d_N%d_Map%.0f_Spat%.0f_Time%.0f_Dep%.0f_Hor%.0f_Cyc%.0f_Stops%d_Cap%d_Drv%.2f_Seed%d_%s.csv",
                p.userCount(),
                p.nodeCount(),
                p.mapSize(),
                p.spatialThreshold(),
                p.timeThreshold(),
                p.maxDepartureTime(),
                p.simulationHorizon(),
                p.cycleDuration(),
                p.maxUserStops(),
                p.vehicleCapacity(),
                p.driverRatio(),
                p.randomSeed(),
                timestamp
        );
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}