// 所有消息统一在接收时保存，避免重复展示
package base;

import java.io.DataInputStream;
import java.io.InputStream;
import java.net.Socket;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class ClientReadThread extends Thread {
    private Socket socket;
    private Client client;

    public ClientReadThread(Socket socket, Client client) {
        this.socket = socket;
        this.client = client;
    }

    @Override
    public void run() {
        try {
            InputStream is = socket.getInputStream();
            DataInputStream dis = new DataInputStream(is);
            while (true) {
                try {
                    String message = dis.readUTF();

                    if (message.startsWith("GROUP:")) {
                        // 格式：GROUP:<groupId>|[groupId] sender: content
                        String[] parts = message.substring(6).split("\\|", 2);
                        if (parts.length == 2) {
                            int groupId = Integer.parseInt(parts[0]);
                            String msgContent = parts[1];

                            int colonIndex = msgContent.indexOf(": ");
                            if (colonIndex != -1) {
                                String senderLine = msgContent.substring(0, colonIndex);
                                String content = msgContent.substring(colonIndex + 2);

                                String sender = senderLine.replaceFirst("\\[.*?]", "").trim();

                                // ✅ 去重保存（只客户端接收处负责保存）
                                MessageManager.saveGroupMessage(groupId, sender, content);

                                // ✅ 委托 UI 展示（窗口不存在也会自动弹）
                                client.appendGroupMessage(groupId, msgContent);
                            }
                        }
                    }

                    else if (message.startsWith("PRIVATE:")) {
                        // 格式：PRIVATE:sender:content
                        String[] parts = message.split(":", 3);
                        if (parts.length == 3) {
                            String sender = parts[1];
                            String content = parts[2];

                            // ✅ 始终保存，再由窗口展示或标记红点
                            client.appendPrivateMessage(sender, content);
                        }
                    }

                    else if (message.startsWith("USERS:")) {
                        String usersStr = message.substring(6);
                        String[] userArray = usersStr.split(",");
                        Set<String> onlineUsers = new HashSet<>(Arrays.asList(userArray));
                        Set<String> allUsers = client.getUserDataManager().getAllUsernames();
                        client.updateOnlineUsers(allUsers, onlineUsers);
                    }

                    else if (message.startsWith("REGISTERED_USERS#")) {
                        String[] names = message.substring("REGISTERED_USERS#".length()).split(",");
                        Set<String> allUsers = new HashSet<>();
                        for (String name : names) {
                            if (!name.trim().isEmpty()) allUsers.add(name.trim());
                        }
                        client.setRegisteredUsers(allUsers);
                        System.out.println("[DEBUG] 注册用户列表接收并保存: " + allUsers);
                    }

                    else if (message.startsWith("USER_LIST_UPDATE#")) {
                        String[] names = message.substring("USER_LIST_UPDATE#".length()).split(",");
                        Set<String> onlineUsers = new HashSet<>();
                        for (String name : names) {
                            if (!name.trim().isEmpty()) onlineUsers.add(name.trim());
                        }
                        Set<String> allUsers = client.getRegisteredUsers();
                        client.updateUserList(allUsers, onlineUsers);
                    }

                    else if (message.startsWith("系统: 你的账号在其他地方登录，你已被强制下线")) {
                        javax.swing.JOptionPane.showMessageDialog(null, "你的账号在其他地方登录，你已被强制下线", "下线通知", javax.swing.JOptionPane.WARNING_MESSAGE);
                        client.logout(); // 自动退出
                        break;
                    }

                    else if (!message.equals("请输入你的昵称") && !message.equals("输入消息发送，输入'exit'退出")) {
                        System.out.println("[系统] " + message);
                    }

                } catch (Exception e) {
                    System.out.println("连接已断开");
                    UserManager.userLogout(socket);
                    dis.close();
                    socket.close();
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("发生错误: " + e.getMessage());
        }
    }
} 
