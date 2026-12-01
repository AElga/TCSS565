package com.example.spatialdemo;

import com.example.spatialdemo.model.SimulationMetrics;
import com.example.spatialdemo.model.User;
import com.example.spatialdemo.model.VirtualMap;
import com.example.spatialdemo.service.CsvMetricsExporter;
import com.example.spatialdemo.service.SimulationService;
import com.example.spatialdemo.strategy.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

@SpringBootApplication
@EnableConfigurationProperties(com.example.spatialdemo.config.SimulationProperties.class)
public class SpatialDemoApplication implements CommandLineRunner {

    private final SimulationService simulationService;
    private final CsvMetricsExporter csvMetricsExporter;
    private final ApplicationContext applicationContext;

    public SpatialDemoApplication(SimulationService simulationService,
                                  CsvMetricsExporter csvMetricsExporter,
                                  ApplicationContext applicationContext) {
        this.simulationService = simulationService;
        this.csvMetricsExporter = csvMetricsExporter;
        this.applicationContext = applicationContext;
    }

    public static void main(String[] args) {
        SpringApplication.run(SpatialDemoApplication.class, args);
    }

    @Override
    public void run(String... args) {
        var props = simulationService.getProperties();
        VirtualMap map = simulationService.getVirtualMap();

        System.out.printf("Nodes: %d (Virtual Map active)%n", map.nodes().size());
        System.out.printf("Users: %d | Horizon: %.1f | Cycle: %.1f | Max Stops: %d | Vehicle Capacity: %d%n",
                props.userCount(), props.simulationHorizon(), props.cycleDuration(), props.maxUserStops(), props.vehicleCapacity());

        List<CandidateSorter> sorters = List.of(
                new FirstAvailableSorter(),
                new ClosestDistanceSorter(),
                new MultiLegTrajectorySorter()
        );

        List<MatchmakingStrategy> strategies = new ArrayList<>();
        for (CandidateSorter sorter : sorters) {
            strategies.add(new BaselineMatchmakingStrategy(
                    props.spatialThreshold(), props.timeThreshold(), props.vehicleCapacity(), sorter));
            strategies.add(new QuadTreeMatchmakingStrategy(
                    props.spatialThreshold(), props.timeThreshold(), props.vehicleCapacity(), sorter));
            strategies.add(new KDTreeMatchmakingStrategy(
                    props.spatialThreshold(), props.timeThreshold(), props.vehicleCapacity(), sorter));
            strategies.add(new RTreeMatchmakingStrategy(
                    props.spatialThreshold(), props.timeThreshold(), props.vehicleCapacity(), sorter));
        }

        int warmupUserCount = Math.min(1000, props.userCount());
        List<User> warmupUsers = simulationService.generateSyntheticUsers(warmupUserCount);
        System.out.printf("Warming up JVM across %d strategies (%d synthetic users)...%n",
                strategies.size(), warmupUserCount);
        for (int pass = 0; pass < 3; pass++) {
            for (MatchmakingStrategy strategy : strategies) {
                simulationService.runSimulation(strategy, warmupUsers);
            }
        }

        List<User> users = simulationService.generateSyntheticUsers();
        System.out.printf("Population Initialized: [%d Participants with multi-stop itineraries]%n", users.size());

        List<SimulationMetrics> recordedMetrics = new ArrayList<>(strategies.size());
        for (MatchmakingStrategy strategy : strategies) {
            System.out.println();
            SimulationMetrics metrics = simulationService.runSimulation(strategy, users);
            recordedMetrics.add(metrics);
            printMetrics(metrics);
        }

        System.out.println();
        promptCsvExport(props, recordedMetrics);

        System.out.println("Simulation complete. Exiting...");
        int exitCode = SpringApplication.exit(applicationContext, () -> 0);
        System.exit(exitCode);
    }

    private void promptCsvExport(com.example.spatialdemo.config.SimulationProperties props,
                                 List<SimulationMetrics> recordedMetrics) {
        System.out.print("Export metrics to CSV? (y/n): ");
        Scanner scanner = new Scanner(System.in);
        if (scanner.hasNextLine()) {
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("y") || input.equalsIgnoreCase("yes")) {
                try {
                    Path savedPath = csvMetricsExporter.exportToCsv(props, recordedMetrics);
                    System.out.println("CSV saved to: " + savedPath);
                } catch (IOException e) {
                    System.err.println("Failed to write CSV file: " + e.getMessage());
                }
            } else {
                System.out.println("CSV export skipped.");
            }
        }
    }

    private void printMetrics(SimulationMetrics m) {
        System.out.printf("ALGORITHM: %s%n", m.algorithmName());
        System.out.printf("  Spatial / Sort           : %s | %s%n", m.spatialMethod(), m.sortMethod());
        System.out.printf("  Population               : %d total - %d drivers, %d passengers%n",
                m.totalUsers(), m.totalDrivers(), m.totalPassengers());
        System.out.printf("  Completed Users          : %d / %d (%.2f%%) - %d drivers, %d passengers%n",
                m.completedUsers(), m.totalUsers(), m.completionRate() * 100.0,
                m.completedDrivers(), m.completedPassengers());
        System.out.printf("    - Driver Breakdown     : %d solo-only | %d carpool%n",
                m.soloOnlyDrivers(), m.carpoolDrivers());
        System.out.printf("  Incomplete Passengers    : %d total - %d never matched, %d partially stranded%n",
                m.incompletePassengers(), m.neverMatchedPassengers(), m.partiallyStrandedPassengers());
        System.out.printf("  Legs Completed           : %d / %d (%.2f%%) | %d carpool leg-matches%n",
                m.totalLegsCompleted(), m.totalLegsAttempted(), m.legCompletionRate() * 100.0,
                m.totalCarpoolLegMatches());
        System.out.printf("  Vehicles Used            : %d vehicle-legs | Avg Occupancy %.2f%n",
                m.totalVehiclesUsed(), m.averageVehicleOccupancy());
        System.out.printf("  Origin Detour Dist       : total %.2f | avg %.4f%n",
                m.totalOriginDetourDistance(), m.averageOriginDetourDistance());
        System.out.printf("  Dest Deviation Dist      : total %.2f | avg %.4f%n",
                m.totalDestinationDeviationDistance(), m.averageDestinationDeviationDistance());
        System.out.printf("  Departure Time Diff      : total %.2f | avg %.4f%n",
                m.totalDepartureTimeDifference(), m.averageDepartureTimeDifference());
        System.out.printf("  Passenger Wait Time      : total %.2f | avg %.4f%n",
                m.totalPassengerWaitTime(), m.averagePassengerWaitTime());
        System.out.printf("  Strategy Time            : %.3f ms | Total Sim Time %d ms%n",
                m.strategyExecutionTimeNs() / 1_000_000.0, m.totalSimulationTimeMs());
    }
}