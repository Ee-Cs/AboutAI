package kp.gui.redis;

import kp.clients.redis.models.Capsule;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static kp.clients.redis.services.ServicesConstants.CITY_COUNTRY_FUN;
import static kp.clients.redis.services.ServicesConstants.FULL_NAME_FUN;
import static kp.gui.GuiClientConstants.BISQUE;

public class EmployeesByOccupation {

    /**
     * Creates a custom renderer to color nodes according to the requested specifications.
     */
    public static DefaultTreeCellRenderer createRenderer(Set<String> occupationSet) {
        return new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                                                          boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);

                if (!sel && value instanceof DefaultMutableTreeNode node) {
                    int level = node.getLevel();
                    if (level == 1) {
                        setBackground(Color.YELLOW);
                    } else if (level == 2) {
                        setBackground(Color.CYAN);
                    } else if (level == 3) {
                        setBackground(BISQUE);
                    } else if (level == 4 && occupationSet.contains(node.toString())) {
                        setBackground(Color.GREEN);
                    } else {
                        setBackground(Color.WHITE);
                    }
                    setOpaque(true);
                }
                return this;
            }
        };
    }

    /**
     * Builds the tree structure under the root node "Occupational Groups".
     *
     * @param capsuleMap the capsule map
     * @return the tree node
     */
    public static DefaultMutableTreeNode createTreeNodes(Map<String, List<Capsule>> capsuleMap) {

        final DefaultMutableTreeNode root = new DefaultMutableTreeNode("Occupational Groups");
        if (capsuleMap == null || capsuleMap.isEmpty()) {
            return root;
        }
        final AtomicInteger atomic = new AtomicInteger();
        capsuleMap.forEach((occupationalGroup, capsuleList) -> {
            final DefaultMutableTreeNode occupationalGroupNode = new DefaultMutableTreeNode(
                    String.format("%d. %s", atomic.incrementAndGet(), occupationalGroup));
            final AtomicInteger empAtomic = new AtomicInteger();
            Optional.ofNullable(capsuleList).stream().flatMap(Collection::stream).forEach(capsule -> {
                final DefaultMutableTreeNode capsuleNode = new DefaultMutableTreeNode(
                        String.format("%d. %s %.3f", empAtomic.incrementAndGet(),
                                capsule.flag() ? "distance" : "similarity", capsule.score()));
                final DefaultMutableTreeNode employeeNode = new DefaultMutableTreeNode(
                        String.format("%s", FULL_NAME_FUN.apply(capsule.employee())));
                employeeNode.add(new DefaultMutableTreeNode(capsule.employee().occupation()));
                employeeNode.add(new DefaultMutableTreeNode(CITY_COUNTRY_FUN.apply(capsule.employee())));
                capsuleNode.add(employeeNode);
                occupationalGroupNode.add(capsuleNode);
            });
            root.add(occupationalGroupNode);
        });
        return root;
    }
}