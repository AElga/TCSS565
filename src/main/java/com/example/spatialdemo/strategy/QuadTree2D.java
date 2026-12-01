package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;

import java.util.ArrayList;
import java.util.List;

final class QuadTree2D {
    private static final int MAX_BUCKET_SIZE = 16;
    private static final int MAX_DEPTH = 16;

    private final double minX;
    private final double minY;
    private final double maxX;
    private final double maxY;
    private final double midX;
    private final double midY;
    private final int depth;

    private final List<User> points = new ArrayList<>();
    private QuadTree2D nw;
    private QuadTree2D ne;
    private QuadTree2D sw;
    private QuadTree2D se;
    private boolean divided = false;

    QuadTree2D(double minX, double minY, double maxX, double maxY, int depth) {
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        this.midX = minX + (maxX - minX) * 0.5;
        this.midY = minY + (maxY - minY) * 0.5;
        this.depth = depth;
    }

    static QuadTree2D build(List<User> users) {
        if (users.isEmpty()) {
            return new QuadTree2D(0, 0, 1, 1, 0);
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        for (User u : users) {
            double x = u.originNode().x();
            double y = u.originNode().y();
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
        }
        QuadTree2D root = new QuadTree2D(minX - 1e-6, minY - 1e-6, maxX + 1e-6, maxY + 1e-6, 0);
        for (User u : users) {
            root.insert(u);
        }
        return root;
    }

    void insert(User user) {
        double x = user.originNode().x();
        double y = user.originNode().y();
        if (!contains(x, y)) {
            return;
        }

        if (!divided) {
            if (points.size() < MAX_BUCKET_SIZE || depth >= MAX_DEPTH) {
                points.add(user);
                return;
            }
            subdivide();
        }

        insertIntoChild(user, x, y);
    }

    private void subdivide() {
        nw = new QuadTree2D(minX, midY, midX, maxY, depth + 1);
        ne = new QuadTree2D(midX, midY, maxX, maxY, depth + 1);
        sw = new QuadTree2D(minX, minY, midX, midY, depth + 1);
        se = new QuadTree2D(midX, minY, maxX, midY, depth + 1);
        divided = true;

        for (User existing : points) {
            insertIntoChild(existing, existing.originNode().x(), existing.originNode().y());
        }
        points.clear();
    }

    private void insertIntoChild(User user, double x, double y) {
        if (y >= midY) {
            if (x < midX) nw.insert(user);
            else ne.insert(user);
        } else {
            if (x < midX) sw.insert(user);
            else se.insert(user);
        }
    }

    List<User> queryRange(double qMinX, double qMinY, double qMaxX, double qMaxY) {
        List<User> out = new ArrayList<>();
        queryRange(qMinX, qMinY, qMaxX, qMaxY, out);
        return out;
    }

    private void queryRange(double qMinX, double qMinY, double qMaxX, double qMaxY, List<User> out) {
        if (!intersects(qMinX, qMinY, qMaxX, qMaxY)) {
            return;
        }

        if (!divided) {
            for (User u : points) {
                double x = u.originNode().x();
                double y = u.originNode().y();
                if (x >= qMinX && x <= qMaxX && y >= qMinY && y <= qMaxY) {
                    out.add(u);
                }
            }
            return;
        }

        nw.queryRange(qMinX, qMinY, qMaxX, qMaxY, out);
        ne.queryRange(qMinX, qMinY, qMaxX, qMaxY, out);
        sw.queryRange(qMinX, qMinY, qMaxX, qMaxY, out);
        se.queryRange(qMinX, qMinY, qMaxX, qMaxY, out);
    }

    private boolean contains(double x, double y) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY;
    }

    private boolean intersects(double qMinX, double qMinY, double qMaxX, double qMaxY) {
        return !(qMaxX < minX || qMinX > maxX || qMaxY < minY || qMinY > maxY);
    }
}