package com.example.spatialdemo.model;

public record MatchResult(
        String driverId,
        String passengerId,
        double originDistance,
        double destinationDistance,
        double totalSpatialDeviation,
        double departureTimeDifference,
        int sharedLegs,
        String algorithmName
) {}