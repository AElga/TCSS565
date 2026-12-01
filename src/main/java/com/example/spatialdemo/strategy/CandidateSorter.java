package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;
import java.util.List;

public interface CandidateSorter {
    String getSortName();

    MatchCandidate evaluate(User driver, User candidate, double spatialThreshold, double timeThreshold);

    void sort(List<MatchCandidate> candidates);

    static MatchCandidate evaluateSingleLeg(User driver, User candidate, double spatialThreshold, double timeThreshold) {
        if (driver.itinerary().isEmpty() || candidate.itinerary().isEmpty()) {
            return null;
        }
        double destDist = driver.currentDestinationCoordinate().distanceTo(candidate.currentDestinationCoordinate());
        double origDist = driver.origin().distanceTo(candidate.origin());
        double timeDiff = Math.abs(driver.departureTime() - candidate.departureTime());

        if (destDist <= spatialThreshold && origDist <= spatialThreshold && timeDiff <= timeThreshold) {
            double totalDist = origDist + destDist;
            return new MatchCandidate(driver.id(), candidate, origDist, destDist, totalDist, timeDiff, 1);
        }
        return null;
    }
}