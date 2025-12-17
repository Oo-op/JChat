package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import base.Client;
import base.UserDataManager;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;

public class MainWindow extends JFrame {
    private Client client;
    private JList<UserDisplay> onlineUsersList;
    private DefaultListModel<UserDisplay> usersModel;
    private JTextField groupIdField;
    private UserDataManager userDataManager;

    private JList<Integer> groupList;
    private DefaultListModel<Integer> groupListModel;


    // 用户显示类，包含用户名和在线状态
    private static class UserDisplay {
        private String username;
        private boolean online;

        public UserDisplay(String username, boolean online) {
            this.username = username;
            this.online = online;
        }

        public String getUsername() {
            return username;
        }

        public boolean isOnline() {
            return online;
        }

        @Override
        public String toString() {
            return username;
        }
    }

    public MainWindow(Client client) {
        this.client = client;
        this.userDataManager = new UserDataManager();
        initComponents();
        setupUserListRenderer();
        setupUserListClickListener();
    }

    private void initComponents() {
        setTitle("聊天室主界面 - " + client.getUsername());
        setSize(600, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // 左侧群聊列表
        groupListModel = new DefaultListModel<>();
        groupList = new JList<>(groupListModel);
        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        groupList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Integer groupId = groupList.getSelectedValue();
                    if (groupId != null) {
                        if (client.hasGroupWindow(groupId)) {
                            client.focusGroupWindow(groupId);
                        } else {
                            GroupChatWindow win = new GroupChatWindow(client, groupId);
                            client.registerGroupWindow(groupId, win);
                        }
                    }
                }
            }
        });
        JScrollPane groupListScrollPane = new JScrollPane(groupList);
        groupListScrollPane.setPreferredSize(new Dimension(120, 0));

        // 中间在线用户列表
        usersModel = new DefaultListModel<>();
        onlineUsersList = new JList<>(usersModel);
        JScrollPane usersScrollPane = new JScrollPane(onlineUsersList);
        usersScrollPane.setPreferredSize(new Dimension(180, 0));

        // 右侧功能区
        JPanel functionPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        functionPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // 私聊按钮
        JButton privateChatBtn = new JButton("开始私聊");
        privateChatBtn.addActionListener(this::startPrivateChat);

        // 群聊按钮（带群号输入）
        JPanel groupChatPanel = new JPanel(new BorderLayout());
        groupIdField = new JTextField("输入群号");
        JButton groupChatBtn = new JButton("加入群聊");
        groupChatBtn.addActionListener(this::startGroupChat);
        groupChatPanel.add(groupIdField, BorderLayout.CENTER);
        groupChatPanel.add(groupChatBtn, BorderLayout.EAST);

        // 退出按钮
        JButton exitBtn = new JButton("退出登录");
        exitBtn.addActionListener(e -> {
            client.logout();
            dispose();
        });

        functionPanel.add(privateChatBtn);
        functionPanel.add(groupChatPanel);
        functionPanel.add(exitBtn);

        // 主布局（三栏）
        JSplitPane leftSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, groupListScrollPane, usersScrollPane);
        leftSplit.setDividerLocation(120);
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftSplit, functionPanel);
        mainSplit.setDividerLocation(300);
        add(mainSplit);
    }

    private void setupUserListRenderer() {
        onlineUsersList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                if (value instanceof UserDisplay) {
                    UserDisplay userDisplay = (UserDisplay) value;

                    // 默认颜色：蓝（在线）或灰（离线）
                    if (userDisplay.isOnline()) {
                        setForeground(Color.BLUE);
                    } else {
                        setForeground(Color.GRAY);
                    }

                    // 🔴 如果该用户有未读私聊 → 设置为红色
                    if (client.getPendingPrivateUsers().contains(userDisplay.getUsername())) {
                        setForeground(Color.RED);
                    }

                    // 设置显示文本
                    setText(userDisplay.getUsername());
                }

                return c;
            }
        });
    }

    public void refreshUserList() {
        SwingUtilities.invokeLater(() -> onlineUsersList.repaint());
    }

    public void refreshGroupList() {
        SwingUtilities.invokeLater(() -> {
            groupListModel.clear();
            for (Integer groupId : client.getMyGroups()) {
                groupListModel.addElement(groupId);
            }
        });
    }




    private void setupUserListClickListener() {
        onlineUsersList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int index = onlineUsersList.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        UserDisplay selectedUser = usersModel.getElementAt(index);
                        if (selectedUser.isOnline()) {
                            openPrivateChat(selectedUser.getUsername());
                        } else {
                            showMessage("提示", selectedUser.getUsername() + " 当前不在线");
                        }
                    }
                }
            }
        });
    }
    private void startPrivateChat(ActionEvent e) {
        UserDisplay selectedUser = onlineUsersList.getSelectedValue();
        if (selectedUser == null || selectedUser.getUsername().equals(client.getUsername())) {
            JOptionPane.showMessageDialog(this, "请选择有效的私聊对象");
            return;
        }

        if (selectedUser.isOnline()) {
            client.openPrivateChat(selectedUser.getUsername());
        } else {
            JOptionPane.showMessageDialog(this, selectedUser.getUsername() + " 当前不在线");
        }
    }

    // 在 MainWindow.java 中修改 startGroupChat 方法
    private void startGroupChat(ActionEvent e) {
        String groupIdStr = groupIdField.getText().trim();
        if (groupIdStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入群号", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        try {
            int groupId = Integer.parseInt(groupIdStr);

            // 检查是否已有该群聊窗口
            if (client.hasGroupWindow(groupId)) {
                client.focusGroupWindow(groupId);
                return;
            }

            // 创建新的群聊窗口
            GroupChatWindow groupChatWindow = new GroupChatWindow(client, groupId);
            client.registerGroupWindow(groupId, groupChatWindow);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "群号必须是数字", "错误", JOptionPane.ERROR_MESSAGE);
        }
    }


    private void openPrivateChat(String username) {
        System.out.println("打开与 " + username + " 的私聊");
        // 实际私聊逻辑实现
    }

    public void updateUsers(List<String> allUsers, Set<String> onlineUsers) {
        System.out.println("[DEBUG] MainWindow.updateUsers 被调用，users = " + allUsers);
        SwingUtilities.invokeLater(() -> {
            usersModel.clear();
            for (String username : allUsers) {
                boolean isOnline = onlineUsers.contains(username);
                System.out.println("→ 加入列表: " + username + " [" + (isOnline ? "在线" : "离线") + "]");
                usersModel.addElement(new UserDisplay(username, isOnline));
            }
        });
    }

    private void showMessage(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    public UserDataManager getUserDataManager() {
        return userDataManager;
    }
}