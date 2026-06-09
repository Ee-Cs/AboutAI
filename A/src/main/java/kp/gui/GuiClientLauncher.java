package kp.gui;

import kp.clients.redis.models.Employee;
import kp.clients.redis.services.EmployeeDirectVectorService;
import kp.gui.redis.EmployeesByGender;
import kp.gui.redis.EmployeesByOccupation;
import kp.gui.redis.EmployeesNearCity;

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
        frame.setPreferredSize(WINDOW_DIMENSION);
        frame.setMinimumSize(WINDOW_DIMENSION);
        frame.setMaximumSize(WINDOW_DIMENSION);
        frame.getContentPane().add(createTabbedPane());
        frame.pack();
        frame.setVisible(true);
    }

    /**
     * Creates tabbed pane.
     *
     * @return the tabbed pane
     */
    private static JTabbedPane createTabbedPane() {

        final JTabbedPane tabbedPane = new JTabbedPane();
        for (int index = 0; index < 3; index++) {
            final Box box = Box.createVerticalBox();
            box.add(createQueryButton(index, box));
            final String title = switch (index) {
                case 0 -> FIND_EMPLOYEES_BY_OCCUPATION_TITLE;
                case 1 -> FIND_EMPLOYEES_NEAR_CITY_TITLE;
                default -> FIND_EMPLOYEES_BY_GENDER_TITLE;
            };
            tabbedPane.addTab(title, null, box, null);
        }
        return tabbedPane;
    }

    /**
     * Creates query button.
     *
     * @param index the index
     * @param box   the box container
     * @return the button
     */
    private static JButton createQueryButton(int index, Box box) {

        final JButton button = new JButton(QUERY_BUTTON_LABEL);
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
            box.add(createScrollPane(index));
            box.revalidate();
            box.repaint();
        });
        return button;
    }

    /**
     * Creates scroll pane.
     *
     * @param index the index
     * @return the scroll pane
     */
    private static JScrollPane createScrollPane(int index) {

        final DefaultMutableTreeNode rootNode;
        final DefaultTreeCellRenderer renderer;

        switch (index) {
            case 0:
                final Map<String, List<Employee>> employeeMap1 =
                        EmployeeDirectVectorService.findEmployeesFromOccupationalGroup();
                rootNode = EmployeesByOccupation.createTreeNodes(employeeMap1);
                final Set<String> occupationSet = employeeMap1.values().stream()
                        .flatMap(Collection::stream).map(Employee::occupation).collect(Collectors.toSet());
                renderer = EmployeesByOccupation.createRenderer(occupationSet);
                break;
            case 1:
                final Map<String, List<Employee>> employeeMap2 =
                        EmployeeDirectVectorService.findEmployeesNearCity();
                rootNode = EmployeesNearCity.createTreeNodes(employeeMap2);
                final Set<String> cityAndCountrySet = employeeMap2.values().stream()
                        .flatMap(Collection::stream).map(CITY_COUNTRY_FUN).collect(Collectors.toSet());
                renderer = EmployeesNearCity.createRenderer(cityAndCountrySet);
                break;
            default:
                final Map<String, Map<String, List<Employee>>> employeeMap3 =
                        EmployeeDirectVectorService.aggregateEmployeesByGender();
                rootNode = EmployeesByGender.createTreeNodes(employeeMap3);
                renderer = EmployeesByGender.createRenderer();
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
