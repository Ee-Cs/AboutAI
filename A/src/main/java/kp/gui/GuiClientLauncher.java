package kp.gui;

import kp.clients.redis.models.Capsule;
import kp.clients.redis.models.Employee;
import kp.clients.redis.services.EmployeeDirectVectorService;
import kp.clients.redis.services.EmployeeIndexedSearchService;
import kp.gui.redis.*;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

import static kp.clients.redis.services.ServicesConstants.CITY_COUNTRY_FUN;
import static kp.gui.GuiClientConstants.*;

/**
 * Swing application.
 */
public class GuiClientLauncher {
    /**
     * Private constructor to prevent instantiation.
     */
    private GuiClientLauncher() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * The primary entry point for launching the GUI application.
     */
    static void main() {
        EmployeeDirectVectorService.addEmployeesDataset();
        SwingUtilities.invokeLater(GuiClientLauncher::createAndShowGUI);
    }

    /**
     * Creates and shows GUI.
     */
    private static void createAndShowGUI() {

        JFrame frame = new JFrame(TITLE);
        Optional.ofNullable(GuiClientLauncher.class.getResource(APP_ICON))
                .map(ImageIcon::new).map(ImageIcon::getImage).ifPresent(frame::setIconImage);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        final JPanel jPanel = new JPanel();
        jPanel.setLayout(new GridLayout(1, 2, 5, 0));
        jPanel.add(createTabbedPane(List.of("L1", "L2", "L3")));
        jPanel.add(createTabbedPane(List.of("R1", "R2")));
        frame.getContentPane().add(jPanel);
        frame.pack();
        frame.setVisible(true);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    /**
     * Creates tabbed pane.
     *
     * @param keyList thr key list
     * @return the tabbed pane
     */
    private static JTabbedPane createTabbedPane(List<String> keyList) {

        final JTabbedPane tabbedPane = new JTabbedPane();
        keyList.forEach(key -> {
            final Box box = Box.createVerticalBox();
            box.add(createQueryButton(key, box));
            tabbedPane.addTab(LABEL_MAP.get(key).get("Title"), null, box, LABEL_MAP.get(key).get("Tip"));
        });
        return tabbedPane;
    }

    /**
     * Creates query button.
     *
     * @param key the key
     * @param box the box container
     * @return the button
     */
    private static JButton createQueryButton(String key, Box box) {

        final JButton button = new JButton(LABEL_MAP.get(key).get("Button"));
        button.setPreferredSize(QUERY_BUTTON_DIMENSION);
        button.setMaximumSize(QUERY_BUTTON_DIMENSION);
        button.setMinimumSize(QUERY_BUTTON_DIMENSION);
        button.setMargin(new Insets(0, 1, 0, 1));
        button.setVerticalAlignment(SwingConstants.TOP);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.addActionListener(_ -> {
            if (box.getComponentCount() > 1) {
                box.remove(box.getComponentCount() - 1);
            }
            box.add(createScrollPane(key));
            box.revalidate();
            box.repaint();
        });
        return button;
    }

    /**
     * Creates scroll pane.
     *
     * @param selector the selector
     * @return the scroll pane
     */
    private static JScrollPane createScrollPane(String selector) {

        final DefaultMutableTreeNode rootNode;
        final DefaultTreeCellRenderer renderer;

        switch (selector) {
            case "L1":
                final Map<String, List<Employee>> employeeMap1 =
                        EmployeeDirectVectorService.findEmployeesFromOccupationalGroup();
                rootNode = EmployeesByOccupation.createTreeNodes(employeeMap1);
                final Set<String> occupationSet1 = employeeMap1.values().stream()
                        .flatMap(Collection::stream).map(Employee::occupation).collect(Collectors.toSet());
                renderer = EmployeesByOccupation.createRenderer(occupationSet1);
                break;
            case "L2":
                final Map<String, List<Employee>> employeeMap2 =
                        EmployeeDirectVectorService.findEmployeesNearCity();
                rootNode = EmployeesNearCity.createTreeNodes(employeeMap2);
                final Set<String> cityAndCountrySet1 = employeeMap2.values().stream()
                        .flatMap(Collection::stream).map(CITY_COUNTRY_FUN).collect(Collectors.toSet());
                renderer = EmployeesNearCity.createRenderer(cityAndCountrySet1);
                break;
            case "L3":
                final Map<String, Map<String, List<Employee>>> employeeMap3 =
                        EmployeeDirectVectorService.aggregateEmployeesByGender();
                rootNode = EmployeesByGender.createTreeNodes(employeeMap3);
                renderer = EmployeesByGender.createRenderer();
                break;
            case "R1":
                final Map<String, List<Capsule>> capsuleMap1 =
                        EmployeeIndexedSearchService.findEmployeesFromOccupationalGroup();
                rootNode = EmployeesAndDistanceByOccupation.createTreeNodes(capsuleMap1);
                final Set<String> occupationSet2 = capsuleMap1.values().stream()
                        .flatMap(Collection::stream).map(Capsule::employee)
                        .map(Employee::occupation).collect(Collectors.toSet());
                renderer = EmployeesAndDistanceByOccupation.createRenderer(occupationSet2);
                break;
            default:
                final Map<String, List<Capsule>> capsuleMap2 =
                        EmployeeIndexedSearchService.findEmployeesNearCity();
                rootNode = EmployeesAndDistanceNearCity.createTreeNodes(capsuleMap2);
                final Set<String> cityAndCountrySet2 = capsuleMap2.values().stream()
                        .flatMap(Collection::stream).map(Capsule::employee)
                        .map(CITY_COUNTRY_FUN).collect(Collectors.toSet());
                renderer = EmployeesAndDistanceNearCity.createRenderer(cityAndCountrySet2);
                break;
        }
        final JTree tree = new JTree(rootNode);
        renderer.setOpenIcon(null);
        renderer.setClosedIcon(null);
        renderer.setLeafIcon(null);
        tree.setCellRenderer(renderer);
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
        return new JScrollPane(tree);
    }
}
