package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.Node;
import com.example.spatialdemo.model.Stop;
import com.example.spatialdemo.model.User;

import java.util.Comparator;
import java.util.List;

public record MultiLegTrajectorySorter() implements CandidateSorter {
    private static final Comparator<MatchCandidate> COMPARATOR =
            Comparator.comparingInt(MatchCandidate::sharedLegs).reversed()
                    .thenComparingDouble(MatchCandidate::totalDist)
                    .thenComparingDouble(MatchCandidate::timeDiff);

    @Override
    public String getSortName() {
        return "Multi-Leg Trajectory (Shared Legs + Min Deviation)";
    }

    @Override
    public MatchCandidate evaluate(User driver, User candidate, double spatialThreshold, double timeThreshold) {
        if (driver.itinerary().isEmpty() || candidate.itinerary().isEmpty()) {
            return null;
        }

        double origDist = driver.originNode().distanceTo(candidate.originNode());
        double timeDiff = Math.abs(driver.departureTime() - candidate.departureTime());

        if (origDist > spatialThreshold || timeDiff > timeThreshold) {
            return null;
        }

        int maxLookahead = Math.min(driver.itinerary().size(), candidate.itinerary().size());
        int sharedLegs = 0;
        double stopDistSum = 0;
        double currentDriverTime = driver.departureTime();
        Node lastDriverNode = driver.originNode();

        for (int k = 0; k < maxLookahead; k++) {
            Stop dStop = driver.itinerary().get(k);
            Stop cStop = candidate.itinerary().get(k);

            double legDist = lastDriverNode.distanceTo(dStop.node());
            currentDriverTime += legDist * 1.2;
            lastDriverNode = dStop.node();

            double stopDist = dStop.node().distanceTo(cStop.node());
            if (stopDist > spatialThreshold || currentDriverTime > cStop.latestDeadline()) {
                break;
            }

            stopDistSum += stopDist;
            sharedLegs++;
        }

        if (sharedLegs == 0) {
            return null;
        }

        double avgStopDist = stopDistSum / sharedLegs;
        double totalDist = origDist + avgStopDist;

        return new MatchCandidate(driver.id(), candidate, origDist, avgStopDist, totalDist, timeDiff, sharedLegs);
    }

    @Override
    public void sort(List<MatchCandidate> candidates) {
        candidates.sort(COMPARATOR);
    }
}