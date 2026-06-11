package kp.gui.redis;

import kp.clients.redis.models.Employee;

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

public class DELETE_EmployeesByOccupation {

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
                        setBackground(BISQUE);
                    } else if (level == 3 && occupationSet.contains(node.toString())) {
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
     * @param employeeMap the employee map
     * @return the tree node
     */
    public static DefaultMutableTreeNode createTreeNodes(Map<String, List<Employee>> employeeMap) {

        final DefaultMutableTreeNode root = new DefaultMutableTreeNode("Occupational Groups");
        if (employeeMap == null || employeeMap.isEmpty()) {
            return root;
        }
        final AtomicInteger atomic = new AtomicInteger();
        employeeMap.forEach((occupationalGroup, employeeList) -> {
            final DefaultMutableTreeNode occupationalGroupNode = new DefaultMutableTreeNode(
                    String.format("%d. %s", atomic.incrementAndGet(), occupationalGroup));
            final AtomicInteger empAtomic = new AtomicInteger();
            Optional.ofNullable(employeeList).stream().flatMap(Collection::stream).forEach(employee -> {
                final DefaultMutableTreeNode empNode = new DefaultMutableTreeNode(
                        String.format("%d. %s", empAtomic.incrementAndGet(), FULL_NAME_FUN.apply(employee)));
                empNode.add(new DefaultMutableTreeNode(employee.occupation()));
                empNode.add(new DefaultMutableTreeNode(CITY_COUNTRY_FUN.apply(employee)));
                occupationalGroupNode.add(empNode);
            });
            root.add(occupationalGroupNode);
        });
        return root;
    }
}