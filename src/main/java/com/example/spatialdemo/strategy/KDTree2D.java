package com.example.spatialdemo.strategy;

import com.example.spatialdemo.model.User;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record KDTree2D(Node root) {
    private static final Comparator<User> BY_X = Comparator.comparingDouble(u -> u.originNode().x());
    private static final Comparator<User> BY_Y = Comparator.comparingDouble(u -> u.originNode().y());

    private record Node(User user, int axis, double splitValue, Node left, Node right) {
    }

    static KDTree2D build(List<User> users) {
        if (users.isEmpty()) {
            return new KDTree2D(null);
        }
        List<User> copy = new ArrayList<>(users);
        return new KDTree2D(buildRecursive(copy, 0, copy.size(), 0));
    }

    private static Node buildRecursive(List<User> list, int start, int end, int depth) {
        if (start >= end) {
            return null;
        }
        int axis = depth % 2;
        Comparator<User> cmp = (axis == 0) ? BY_X : BY_Y;
        list.subList(start, end).sort(cmp);

        int mid = start + (end - start) / 2;
        User medianUser = list.get(mid);
        double splitValue = (axis == 0) ? medianUser.originNode().x() : medianUser.originNode().y();

        Node left = buildRecursive(list, start, mid, depth + 1);
        Node right = buildRecursive(list, mid + 1, end, depth + 1);
        return new Node(medianUser, axis, splitValue, left, right);
    }

    List<User> queryRange(double qMinX, double qMinY, double qMaxX, double qMaxY) {
        List<User> out = new ArrayList<>();
        queryRange(root, qMinX, qMinY, qMaxX, qMaxY, out);
        return out;
    }

    private static void queryRange(Node node, double qMinX, double qMinY, double qMaxX, double qMaxY, List<User> out) {
        if (node == null) {
            return;
        }

        double ux = node.user.originNode().x();
        double uy = node.user.originNode().y();
        if (ux >= qMinX && ux <= qMaxX && uy >= qMinY && uy <= qMaxY) {
            out.add(node.user);
        }

        double minBound = (node.axis == 0) ? qMinX : qMinY;
        double maxBound = (node.axis == 0) ? qMaxX : qMaxY;

        if (minBound <= node.splitValue) {
            queryRange(node.left, qMinX, qMinY, qMaxX, qMaxY, out);
        }
        if (maxBound >= node.splitValue) {
            queryRange(node.right, qMinX, qMinY, qMaxX, qMaxY, out);
        }
    }
}