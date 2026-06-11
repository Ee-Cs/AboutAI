package kp.gui.redis;

import kp.clients.redis.models.Employee;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.*;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static kp.clients.redis.services.ServicesConstants.CITY_COUNTRY_FUN;
import static kp.clients.redis.services.ServicesConstants.FULL_NAME_FUN;
import static kp.gui.GuiClientConstants.BISQUE;

/**
 * Employees aggregated by gender.
 */
public class EmployeesByGender {

    /**
     * Creates a custom renderer to color nodes according to the requested specifications.
     */
    public static DefaultTreeCellRenderer createRenderer() {
        return new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                                                          boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);

                if (!sel && value instanceof DefaultMutableTreeNode node) {
                    switch (node.getLevel()) {
                        case 1:
                            setBackground(Color.YELLOW);
                            break;
                        case 2:
                            setBackground(BISQUE);
                            break;
                        case 3:
                            setBackground(Color.GREEN);
                            break;
                        default:
                            setBackground(Color.WHITE);
                            break;
                    }
                    setOpaque(true);
                }
                return this;
            }
        };
    }

    /**
     * Builds the tree structure under the root node "Genders".
     *
     * @param employeeMap the employee map
     * @return the tree node
     */
    public static DefaultMutableTreeNode createTreeNodes(Map<String, Map<String, List<Employee>>> employeeMap) {

        final DefaultMutableTreeNode root = new DefaultMutableTreeNode("Genders");
        if (employeeMap == null || employeeMap.isEmpty()) {
            return root;
        }
        final AtomicInteger genderAtomic = new AtomicInteger();
        employeeMap.forEach((gender, employeeByCountryMap) -> {
            final DefaultMutableTreeNode genderNode = new DefaultMutableTreeNode(
                    String.format("%d. %s", genderAtomic.incrementAndGet(), gender));
            final AtomicInteger countryAtomic = new AtomicInteger();
            employeeByCountryMap.forEach((country, employeeList) -> {
                final DefaultMutableTreeNode countryNode = new DefaultMutableTreeNode(
                        String.format("%d. %s", countryAtomic.incrementAndGet(), country));
                final AtomicInteger empAtomic = new AtomicInteger();
                Optional.ofNullable(employeeList).stream().flatMap(Collection::stream).forEach(employee -> {
                    final DefaultMutableTreeNode empNode = new DefaultMutableTreeNode(
                            String.format("%d. %s", empAtomic.incrementAndGet(), FULL_NAME_FUN.apply(employee)));
                    empNode.add(new DefaultMutableTreeNode(CITY_COUNTRY_FUN.apply(employee)));
                    empNode.add(new DefaultMutableTreeNode(employee.occupation()));
                    countryNode.add(empNode);
                });
                genderNode.add(countryNode);
            });
            root.add(genderNode);
        });
        return root;
    }
}