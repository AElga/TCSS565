package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;
import java.util.Comparator;
import java.util.List;

public record ClosestDistanceSorter() implements CandidateSorter {
    private static final Comparator<MatchCandidate> COMPARATOR =
            Comparator.comparingDouble(MatchCandidate::totalDist)
                    .thenComparingDouble(MatchCandidate::timeDiff);

    @Override
    public String getSortName() {
        return "Closest Distance";
    }

    @Override
    public MatchCandidate evaluate(User driver, User candidate, double spatialThreshold, double timeThreshold) {
        return CandidateSorter.evaluateSingleLeg(driver, candidate, spatialThreshold, timeThreshold);
    }

    @Override
    public void sort(List<MatchCandidate> candidates) {
        candidates.sort(COMPARATOR);
    }
}