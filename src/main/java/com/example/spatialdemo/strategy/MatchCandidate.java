package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;

public record MatchCandidate(
        String driverId,
        User rider,
        double origDist,
        double avgStopDist,
        double totalDist,
        double timeDiff,
        int sharedLegs
) {}