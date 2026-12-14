package matteroverdrive.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Bounded legacy-API flight route search for the companion drone. It searches
 * only loaded air blocks, so a failed route never forces chunk loads.
 */
final class DroneFlightPathfinder {
    private static final int SEARCH_RADIUS = 16;
    private static final int MAX_EXPANDED_NODES = 2048;
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private DroneFlightPathfinder() {
    }

    static List<Vec3> findPath(World world, int startX, int startY, int startZ,
                               double targetX, double targetY, double targetZ) {
        Position start = new Position(startX, startY, startZ);
        Position goal = findVisibleGoal(world, start, targetX, targetY, targetZ);
        if (goal == null || start.equals(goal)) {
            return Collections.emptyList();
        }

        PriorityQueue<SearchNode> open = new PriorityQueue<SearchNode>(64, new Comparator<SearchNode>() {
            @Override
            public int compare(SearchNode first, SearchNode second) {
                int scoreOrder = Integer.compare(first.score, second.score);
                return scoreOrder != 0 ? scoreOrder : Integer.compare(first.heuristic, second.heuristic);
            }
        });
        Map<Position, Integer> bestCosts = new HashMap<Position, Integer>();
        Map<Position, Position> parents = new HashMap<Position, Position>();
        bestCosts.put(start, 0);
        open.add(new SearchNode(start, 0, distance(start, goal)));

        int expanded = 0;
        while (!open.isEmpty() && expanded < MAX_EXPANDED_NODES) {
            SearchNode current = open.poll();
            Integer bestCost = bestCosts.get(current.position);
            if (bestCost == null || current.cost != bestCost.intValue()) {
                continue;
            }
            if (current.position.equals(goal)) {
                return reconstruct(start, goal, parents);
            }
            expanded++;

            for (int[] direction : DIRECTIONS) {
                Position next = new Position(current.position.x + direction[0],
                        current.position.y + direction[1], current.position.z + direction[2]);
                if (!withinSearchBounds(start, next) || !isOpenAir(world, next)) {
                    continue;
                }

                int nextCost = current.cost + 1;
                Integer oldCost = bestCosts.get(next);
                if (oldCost != null && oldCost.intValue() <= nextCost) {
                    continue;
                }

                bestCosts.put(next, nextCost);
                parents.put(next, current.position);
                open.add(new SearchNode(next, nextCost, distance(next, goal)));
            }
        }
        return Collections.emptyList();
    }

    private static Position findVisibleGoal(World world, Position start,
                                            double targetX, double targetY, double targetZ) {
        int centerX = floor(targetX);
        int centerY = floor(targetY);
        int centerZ = floor(targetZ);
        Position best = null;
        double bestDistance = Double.MAX_VALUE;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    Position candidate = new Position(centerX + dx, centerY + dy, centerZ + dz);
                    if (!withinSearchBounds(start, candidate) || !isOpenAir(world, candidate)) {
                        continue;
                    }

                    double cx = candidate.x + 0.5D;
                    double cy = candidate.y + 0.25D;
                    double cz = candidate.z + 0.5D;
                    double deltaX = cx - targetX;
                    double deltaY = cy - targetY;
                    double deltaZ = cz - targetZ;
                    double distance = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
                    if (distance >= bestDistance || !hasLineOfSight(world, cx, cy, cz,
                            targetX, targetY + 0.25D, targetZ)) {
                        continue;
                    }
                    bestDistance = distance;
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static boolean hasLineOfSight(World world, double fromX, double fromY, double fromZ,
                                          double toX, double toY, double toZ) {
        double deltaX = toX - fromX;
        double deltaY = toY - fromY;
        double deltaZ = toZ - fromZ;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(deltaX),
                Math.max(Math.abs(deltaY), Math.abs(deltaZ))) * 4.0D));
        for (int step = 0; step <= steps; step++) {
            double fraction = step / (double) steps;
            int x = floor(fromX + deltaX * fraction);
            int y = floor(fromY + deltaY * fraction);
            int z = floor(fromZ + deltaZ * fraction);
            if (!world.blockExists(x, y, z) || !world.isAirBlock(x, y, z)) {
                return false;
            }
        }

        return true;
    }

    private static boolean isOpenAir(World world, Position position) {
        return position.y >= 0 && position.y < 256
                && world.blockExists(position.x, position.y, position.z)
                && world.isAirBlock(position.x, position.y, position.z);
    }

    private static boolean withinSearchBounds(Position start, Position position) {
        return Math.abs(position.x - start.x) <= SEARCH_RADIUS
                && Math.abs(position.y - start.y) <= SEARCH_RADIUS
                && Math.abs(position.z - start.z) <= SEARCH_RADIUS;
    }

    private static int distance(Position first, Position second) {
        return Math.abs(first.x - second.x) + Math.abs(first.y - second.y) + Math.abs(first.z - second.z);
    }

    private static int floor(double value) {
        int integer = (int) value;
        return value < integer ? integer - 1 : integer;
    }

    private static List<Vec3> reconstruct(Position start, Position goal, Map<Position, Position> parents) {
        ArrayList<Vec3> reversed = new ArrayList<Vec3>();
        Position current = goal;
        while (!current.equals(start)) {
            reversed.add(Vec3.createVectorHelper(current.x + 0.5D, current.y, current.z + 0.5D));
            current = parents.get(current);
            if (current == null) {
                return Collections.emptyList();
            }
        }
        Collections.reverse(reversed);
        return reversed;
    }

    private static final class SearchNode {
        private final Position position;
        private final int cost;
        private final int heuristic;
        private final int score;

        private SearchNode(Position position, int cost, int heuristic) {
            this.position = position;
            this.cost = cost;
            this.heuristic = heuristic;
            this.score = cost + heuristic;
        }
    }

    private static final class Position {
        private final int x;
        private final int y;
        private final int z;

        private Position(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Position)) {
                return false;
            }
            Position position = (Position) other;
            return x == position.x && y == position.y && z == position.z;
        }

        @Override
        public int hashCode() {
            int result = x;
            result = 31 * result + y;
            result = 31 * result + z;
            return result;
        }
    }
}
