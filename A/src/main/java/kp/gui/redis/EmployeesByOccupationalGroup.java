package kp.gui.redis;

import kp.clients.redis.models.Capsule;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static kp.clients.redis.services.ServicesConstants.CITY_COUNTRY_FUN;
import static kp.clients.redis.services.ServicesConstants.FULL_NAME_FUN;

/**
 * Employees found by occupational group.
 */
public class EmployeesByOccupationalGroup {

    /**
     * Builds the tree structure under the root node "Occupational Groups".
     *
     * @param capsuleMap the capsule map
     * @return the tree node
     */
    public static DefaultMutableTreeNode createTreeNodes(Map<String, List<Capsule>> capsuleMap) {

        final DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Occupational Groups");
        if (capsuleMap == null || capsuleMap.isEmpty()) {
            return rootNode;
        }
        final AtomicInteger occAtomic = new AtomicInteger();
        capsuleMap.forEach((occupationalGroup, capsuleList) -> {
            final DefaultMutableTreeNode occupationalGroupNode = new DefaultMutableTreeNode(
                    String.format("%d. %s", occAtomic.incrementAndGet(), occupationalGroup));
            final AtomicInteger empAtomic = new AtomicInteger();
            Optional.ofNullable(capsuleList).stream().flatMap(Collection::stream).forEach(capsule -> {
                final DefaultMutableTreeNode capsuleNode = new DefaultMutableTreeNode(
                        String.format("%d. %s score %.3f", empAtomic.incrementAndGet(),
                                capsule.flag() ? "distance" : "similarity", capsule.score()));
                final DefaultMutableTreeNode employeeNode = new DefaultMutableTreeNode(
                        String.format("%s", FULL_NAME_FUN.apply(capsule.employee())));
                employeeNode.add(new DefaultMutableTreeNode(capsule.employee().occupation()));
                employeeNode.add(new DefaultMutableTreeNode(CITY_COUNTRY_FUN.apply(capsule.employee())));
                capsuleNode.add(employeeNode);
                occupationalGroupNode.add(capsuleNode);
            });
            rootNode.add(occupationalGroupNode);
        });
        return rootNode;
    }
}