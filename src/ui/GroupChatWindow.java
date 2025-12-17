package ui;

import javax.swing.*;

import base.Client;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GroupChatWindow extends JFrame {
    private final Client client;
    private final int groupId;
    private final JTextArea chatArea;
    private final JTextField inputField;
    private final Set<String> displayedMessages = new HashSet<>(); // ✅ 防止重复显示

    public GroupChatWindow(Client client, int groupId) {
        this.client = client;
        this.groupId = groupId;

        setTitle("群聊窗口 - 群号 " + groupId);
        setSize(600, 400);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(chatArea);

        inputField = new JTextField();
        JButton sendButton = new JButton("发送");
        sendButton.addActionListener(this::sendMessage);
        inputField.addActionListener(this::sendMessage);

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        // ✅ 加载历史
        loadHistory();

        // ✅ 注册窗口关闭行为
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                client.unregisterGroupWindow(groupId);
                // 只关闭窗口，不退出群聊
            }
        });

        // 新增“退出群聊”按钮
        JButton leaveGroupBtn = new JButton("退出群聊");
        leaveGroupBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "确定要退出群聊吗？退出后本地消息也会被删除。", "确认退出", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                client.sendCommand("/leave_group:" + groupId);
                client.removeGroupHistory(groupId); // 删除本地消息
                client.removeMyGroup(groupId); // 移除我的群聊列表
                client.unregisterGroupWindow(groupId);
                dispose();
            }
        });
        // 在窗口底部添加按钮
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(inputPanel, BorderLayout.CENTER);
        bottomPanel.add(leaveGroupBtn, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
        // addWindowListener(new WindowAdapter() {
        //     public void windowClosing(WindowEvent e) {
        //         client.unregisterGroupWindow(groupId);
        //         client.sendCommand("/leave_group:" + groupId);
        //     }
        // });

        // ✅ 加入群聊
        client.joinGroupChat(groupId);
        setVisible(true);
    }

    private void loadHistory() {
        List<MessageManager.Message> history = MessageManager.getGroupChatHistory(groupId);
        for (MessageManager.Message msg : history) {
            String line = msg.sender + ": " + msg.content;
            if (displayedMessages.add(line)) {
                chatArea.append(line + "\n");
            }
        }
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void sendMessage(ActionEvent e) {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            try {
                String fullMessage = "/send_group:" + groupId + "|" + text;

                // ✅ 仅发送，不保存、不显示（由广播统一处理）
                client.sendCommand(fullMessage);

                inputField.setText("");
                inputField.requestFocus();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "发送失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void appendMessage(String msg) {
        SwingUtilities.invokeLater(() -> {
            if (displayedMessages.add(msg)) {
                chatArea.append(msg + "\n");
                chatArea.setCaretPosition(chatArea.getDocument().getLength());
            }
        });
    }
}
