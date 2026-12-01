package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;
import java.util.List;

public record FirstAvailableSorter() implements CandidateSorter {
    @Override
    public String getSortName() {
        return "Input Order";
    }

    @Override
    public MatchCandidate evaluate(User driver, User candidate, double spatialThreshold, double timeThreshold) {
        return CandidateSorter.evaluateSingleLeg(driver, candidate, spatialThreshold, timeThreshold);
    }

    @Override
    public void sort(List<MatchCandidate> candidates) {

    }
}