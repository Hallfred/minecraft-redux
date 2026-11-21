package com.haugen.redux.worldgen;

import net.minecraft.world.level.biome.Climate;

import java.util.Arrays;
import java.util.List;

/** Reuses a nearby result as a search bound while retaining the tree's first-leaf tie break. */
final class StableClimateSearch<T> {
    private record Node<T>(Climate.RTree.Node<T> vanilla, int order, List<Node<T>> children) {}
    private final Node<T> root;

    StableClimateSearch(Climate.RTree<T> index) {
        root = wrap(index.root, new int[1]);
    }

    private static <T> Node<T> wrap(Climate.RTree.Node<T> node, int[] order) {
        int firstLeaf = order[0];
        if (node instanceof Climate.RTree.SubTree<T> branch) {
            return new Node<>(node, firstLeaf, Arrays.stream(branch.children).map(child -> wrap(child, order)).toList());
        }
        order[0]++;
        return new Node<>(node, firstLeaf, List.of());
    }

    /** Thread-confined scratch state for queries on one tree. */
    static final class Cursor<T> {
        private Node<T> best;
        private long distance;

        Climate.RTree.Leaf<T> nearest(StableClimateSearch<T> tree, long[] target) {
            distance = best == null ? Long.MAX_VALUE : best.vanilla().distance(target);
            search(tree.root, target);
            return (Climate.RTree.Leaf<T>) best.vanilla();
        }

        private void search(Node<T> node, long[] target) {
            long lowerBound = node.vanilla().distance(target);
            if (best != null && (lowerBound > distance || (lowerBound == distance && node.order() >= best.order()))) return;
            if (node.children().isEmpty()) {
                best = node;
                distance = lowerBound;
                return;
            }
            for (int i = 0; i < node.children().size(); i++) search(node.children().get(i), target);
        }
    }
}
