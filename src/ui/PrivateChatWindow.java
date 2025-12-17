// ✅ 重写后的 PrivateChatWindow.java
// 目标：发送和接收的私聊消息能持久保存，并在重新打开窗口时自动加载

package ui;

import javax.swing.*;

import base.Client;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.DataOutputStream;
import java.util.List;

public class PrivateChatWindow extends JFrame {
    private final Client client;
    private final String currentUser;
    private final String targetUser;
    private final JTextArea chatArea;
    private final JTextField inputField;

    public PrivateChatWindow(Client client, String currentUser, String targetUser) {
        this.client = client;
        this.currentUser = currentUser;
        this.targetUser = targetUser;

        setTitle("私聊 - " + currentUser + " ↔ " + targetUser);
        setSize(500, 400);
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

        // 加载历史记录
        loadHistory();

        // 关闭窗口时移除
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                client.closePrivateChat(targetUser);
            }
        });
    }

    private void loadHistory() {
        List<MessageManager.Message> history = MessageManager.getPrivateChatHistory(currentUser, targetUser);
        for (MessageManager.Message msg : history) {
            String who = msg.sender.equals(currentUser) ? "我" : msg.sender;
            appendMessage(who + ": " + msg.content);
        }
    }

    private void sendMessage(ActionEvent e) {
        String content = inputField.getText().trim();
        if (!content.isEmpty()) {
            try {
                String command = "PRIVATE:" + targetUser + ":" + content;
                DataOutputStream dos = new DataOutputStream(client.getSocket().getOutputStream());
                dos.writeUTF(command);
                dos.flush();

                // 本地显示和保存
                appendMessage("我: " + content);
                MessageManager.savePrivateMessage(currentUser, targetUser, content);

                inputField.setText("");
                inputField.requestFocus();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "发送失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void appendMessage(String msg) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(msg + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }
}
