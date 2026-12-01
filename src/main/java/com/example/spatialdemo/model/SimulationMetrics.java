package com.example.spatialdemo.model;

import java.util.List;

public record SimulationMetrics(
        String algorithmName,
        String spatialMethod,
        String sortMethod,
        int totalUsers,
        int totalDrivers,
        int totalPassengers,
        int completedUsers,
        int completedDrivers,
        int completedPassengers,
        int soloOnlyDrivers,
        int carpoolDrivers,
        int neverMatchedPassengers,
        int partiallyStrandedPassengers,
        int totalLegsAttempted,
        int totalLegsCompleted,
        int totalCarpoolLegMatches,
        int totalVehiclesUsed,
        double totalOriginDetourDistance,
        double totalDestinationDeviationDistance,
        double totalDepartureTimeDifference,
        double totalPassengerWaitTime,
        long strategyExecutionTimeNs,
        long totalSimulationTimeMs,
        List<MatchResult> matches
) {
    public int incompleteUsers() {
        return totalUsers - completedUsers;
    }

    public int incompletePassengers() {
        return neverMatchedPassengers + partiallyStrandedPassengers;
    }

    public double completionRate() {
        return totalUsers > 0 ? (double) completedUsers / totalUsers : 0.0;
    }

    public double legCompletionRate() {
        return totalLegsAttempted > 0 ? (double) totalLegsCompleted / totalLegsAttempted : 0.0;
    }

    public double averageVehicleOccupancy() {
        return totalVehiclesUsed > 0 ? (double) totalLegsCompleted / totalVehiclesUsed : 0.0;
    }

    public double averageOriginDetourDistance() {
        return totalCarpoolLegMatches > 0 ? totalOriginDetourDistance / totalCarpoolLegMatches : 0.0;
    }

    public double averageDestinationDeviationDistance() {
        return totalCarpoolLegMatches > 0 ? totalDestinationDeviationDistance / totalCarpoolLegMatches : 0.0;
    }

    public double averageDepartureTimeDifference() {
        return totalCarpoolLegMatches > 0 ? totalDepartureTimeDifference / totalCarpoolLegMatches : 0.0;
    }

    public double averagePassengerWaitTime() {
        return totalPassengers > 0 ? totalPassengerWaitTime / totalPassengers : 0.0;
    }
}