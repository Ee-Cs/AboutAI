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

public class EmployeesNearCity {

    /**
     * Builds the tree structure under the root node "Cities".
     *
     * @param capsuleMap the capsule map
     * @return the tree node
     */
    public static DefaultMutableTreeNode createTreeNodes(Map<String, List<Capsule>> capsuleMap) {

        final DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Cities");
        if (capsuleMap == null || capsuleMap.isEmpty()) {
            return rootNode;
        }
        final AtomicInteger cityAtomic = new AtomicInteger();
        capsuleMap.forEach((cityAndCountry, capsuleList) -> {
            final DefaultMutableTreeNode cityAndCountryNode = new DefaultMutableTreeNode(
                    String.format("%d. %s", cityAtomic.incrementAndGet(), cityAndCountry));
            final AtomicInteger empAtomic = new AtomicInteger();
            Optional.ofNullable(capsuleList).stream().flatMap(Collection::stream).forEach(capsule -> {
                final DefaultMutableTreeNode capsuleNode = new DefaultMutableTreeNode(
                        String.format("%d. %s %.3f", empAtomic.incrementAndGet(),
                                capsule.flag() ? "distance" : "similarity", capsule.score()));
                final DefaultMutableTreeNode employeeNode = new DefaultMutableTreeNode(
                        String.format("%s", FULL_NAME_FUN.apply(capsule.employee())));
                employeeNode.add(new DefaultMutableTreeNode(CITY_COUNTRY_FUN.apply(capsule.employee())));
                employeeNode.add(new DefaultMutableTreeNode(capsule.employee().occupation()));
                capsuleNode.add(employeeNode);
                cityAndCountryNode.add(capsuleNode);
            });
            rootNode.add(cityAndCountryNode);
        });
        return rootNode;
    }
}