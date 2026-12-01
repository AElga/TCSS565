package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.MatchResult;
import com.example.spatialdemo.model.User;
import com.github.davidmoten.rtree.Entries;
import com.github.davidmoten.rtree.Entry;
import com.github.davidmoten.rtree.RTree;
import com.github.davidmoten.rtree.geometry.Geometries;
import com.github.davidmoten.rtree.geometry.Point;
import com.github.davidmoten.rtree.geometry.Rectangle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record RTreeMatchmakingStrategy(
        double spatialThreshold,
        double timeThreshold,
        int vehicleCapacity,
        CandidateSorter sorter
) implements MatchmakingStrategy {

    @Override
    public String getSpatialMethodName() {
        return "R-Tree Spatial Index";
    }

    @Override
    public String getSortMethodName() {
        return sorter.getSortName();
    }

    @Override
    public List<MatchResult> findMatches(List<User> users) {
        List<MatchResult> results = new ArrayList<>();
        int maxPassengerSeats = Math.max(0, vehicleCapacity - 1);
        if (maxPassengerSeats == 0 || users.isEmpty()) return results;

        Set<String> matchedIds = new HashSet<>(users.size());
        List<User> drivers = new ArrayList<>();
        List<Entry<User, Point>> entries = new ArrayList<>(users.size());

        for (User user : users) {
            if (user.isDriver()) {
                drivers.add(user);
            }
            entries.add(Entries.entry(
                    user,
                    Geometries.point(user.originNode().x(), user.originNode().y())
            ));
        }

        RTree<User, Point> tree = RTree.maxChildren(16).create(entries);

        List<MatchCandidate> validCandidates = new ArrayList<>();

        for (User driver : drivers) {
            if (matchedIds.contains(driver.id())) continue;

            double dx = driver.originNode().x();
            double dy = driver.originNode().y();
            Rectangle searchRect = Geometries.rectangle(
                    dx - spatialThreshold,
                    dy - spatialThreshold,
                    dx + spatialThreshold,
                    dy + spatialThreshold
            );

            validCandidates.clear();

            tree.search(searchRect).forEach(entry -> {
                User rider = entry.value();
                if (!rider.id().equals(driver.id()) && !matchedIds.contains(rider.id())) {
                    MatchCandidate candidate = sorter.evaluate(driver, rider, spatialThreshold, timeThreshold);
                    if (candidate != null) {
                        validCandidates.add(candidate);
                    }
                }
            });

            if (validCandidates.isEmpty()) continue;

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