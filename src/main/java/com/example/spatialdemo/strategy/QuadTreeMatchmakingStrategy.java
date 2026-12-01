package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.MatchResult;
import com.example.spatialdemo.model.User;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record QuadTreeMatchmakingStrategy(
        double spatialThreshold,
        double timeThreshold,
        int vehicleCapacity,
        CandidateSorter sorter
) implements MatchmakingStrategy {

    @Override
    public String getSpatialMethodName() {
        return "QuadTree Spatial Index";
    }

    @Override
    public String getSortMethodName() {
        return sorter.getSortName();
    }

    @Override
    public List<MatchResult> findMatches(List<User> users) {
        List<MatchResult> results = new ArrayList<>();
        int maxPassengerSeats = Math.max(0, vehicleCapacity - 1);
        if (maxPassengerSeats == 0) return results;

        Set<String> matchedIds = new HashSet<>();
        List<User> drivers = users.stream().filter(User::isDriver).toList();
        QuadTree2D tree = QuadTree2D.build(users);

        for (User driver : drivers) {
            if (matchedIds.contains(driver.id())) continue;

            double dx = driver.originNode().x();
            double dy = driver.originNode().y();
            List<User> nearby = tree.queryRange(
                    dx - spatialThreshold,
                    dy - spatialThreshold,
                    dx + spatialThreshold,
                    dy + spatialThreshold
            );

            List<MatchCandidate> validCandidates = new ArrayList<>();
            for (User rider : nearby) {
                if (rider.id().equals(driver.id()) || matchedIds.contains(rider.id())) continue;

                MatchCandidate candidate = sorter.evaluate(driver, rider, spatialThreshold, timeThreshold);
                if (candidate != null) {
                    validCandidates.add(candidate);
                }
            }

            sorter.sort(validCandidates);

            int seatsFilled = 0;
            for (MatchCandidate mc : validCandidates) {
                if (seatsFilled >= maxPassengerSeats) break;
                results.add(new MatchResult(
                        driver.id(),
                        mc.rider().id(),
                        mc.origDist(),
                        mc.avgStopDist(),
                        mc.totalDist(),
                        mc.timeDiff(),
                        mc.sharedLegs(),
                        getAlgorithmName()
                ));
                matchedIds.add(mc.rider().id());
                seatsFilled++;
            }

            if (seatsFilled > 0) {
                matchedIds.add(driver.id());
            }
        }
        return results;
    }
}