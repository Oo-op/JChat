package base;

import java.io.*;
import java.net.Socket;
import java.util.Set;

import ui.GroupChatWindow;

public class ServerReaderThread extends Thread {
    private final Socket socket;
    private PrintWriter writer;
    public ServerReaderThread(Socket socket) {
        this.socket = socket;
    }
    public void sendMessage(String message) {
        try {
            if (writer == null) {
                writer = new PrintWriter(socket.getOutputStream(), true);
            }
            writer.println(message);
        } catch (Exception e) {
            System.err.println("发送消息失败: " + e.getMessage());
        }
    }

    private void broadcastOnlineUserList() {
        Set<User> users = UserManager.getOnlineUsers();
        StringBuilder sb = new StringBuilder("USER_LIST_UPDATE#");
        for (User u : users) {
            sb.append(u.getName()).append(",");
        }
        if (sb.length() > "USER_LIST_UPDATE#".length()) {
            sb.deleteCharAt(sb.length() - 1); // 移除末尾 ,
        }
        String message = sb.toString();
        System.out.println("[DEBUG] 广播: " + message);  // ✅ 调试
        for (User u : users) {
            try {
                DataOutputStream dos = new DataOutputStream(u.getSocket().getOutputStream());
                dos.writeUTF(message);
                dos.flush();
            } catch (IOException e) {
                System.err.println("发送在线用户列表失败: " + u.getName());
            }
        }
    }

    private void sendUserListTo(User user) {
        Set<User> users = UserManager.getOnlineUsers();
        StringBuilder sb = new StringBuilder("USER_LIST_UPDATE#");
        for (User u : users) {
            sb.append(u.getName()).append(",");
        }
        if (sb.length() > "USER_LIST_UPDATE#".length()) {
            sb.deleteCharAt(sb.length() - 1);
        }
        String message = sb.toString();

        try {
            DataOutputStream dos = new DataOutputStream(user.getSocket().getOutputStream());
            dos.writeUTF(message);
            dos.flush();
            System.out.println("[DEBUG] 单独发送用户列表给: " + user.getName());
        } catch (IOException e) {
            System.err.println("发送用户列表失败: " + user.getName());
        }
    }

    private void sendRegisteredUserListTo(User user) {
        Set<String> allUsernames = UserDataManager.getAllUsernames();  // 从注册表中拿数据
        StringBuilder sb = new StringBuilder("REGISTERED_USERS#");
        for (String name : allUsernames) {
            sb.append(name).append(",");
        }
        if (sb.length() > "REGISTERED_USERS#".length()) {
            sb.deleteCharAt(sb.length() - 1); // 去掉最后一个逗号
        }

        try {
            DataOutputStream dos = new DataOutputStream(user.getSocket().getOutputStream());
            dos.writeUTF(sb.toString());
            dos.flush();
            System.out.println("[DEBUG] 发送注册用户列表给: " + user.getName() + " → " + sb);
        } catch (IOException e) {
            System.err.println("发送注册用户列表失败: " + user.getName());
        }
    }

    private void broadcastRegisteredUserList() {
        Set<String> allUsernames = UserDataManager.getAllUsernames();  // 所有注册用户
        StringBuilder sb = new StringBuilder("REGISTERED_USERS#");
        for (String name : allUsernames) {
            sb.append(name).append(",");
        }
        if (sb.length() > "REGISTERED_USERS#".length()) {
            sb.deleteCharAt(sb.length() - 1);
        }
        String message = sb.toString();
        System.out.println("[DEBUG] 广播注册用户列表: " + message);

        for (User u : UserManager.getOnlineUsers()) {
            try {
                DataOutputStream dos = new DataOutputStream(u.getSocket().getOutputStream());
                dos.writeUTF(message);
                dos.flush();
            } catch (IOException e) {
                System.err.println("发送注册用户列表失败: " + u.getName());
            }
        }
    }




    @Override
    public void run() {
        try (InputStream is = socket.getInputStream();
             DataInputStream dis = new DataInputStream(is);
             OutputStream os = socket.getOutputStream();
             DataOutputStream dos = new DataOutputStream(os)) {

            // 获取用户名并注册
            dos.writeUTF("请输入你的昵称");
            dos.flush();
            String name = dis.readUTF();
            // 移除可能的 LOGIN: 前缀
            if (name.startsWith("LOGIN:")) {
                name = name.substring(6);
            }
            User user = new User(name, socket);
            UserManager.userLogin(user);
            // ✅ 新增：发送注册用户列表给当前用户
            sendRegisteredUserListTo(user);
            broadcastRegisteredUserList();


            sendUserListTo(user);
            broadcastOnlineUserList();//add
            System.out.println(name + " 已加入聊天室");
            writer = new PrintWriter(socket.getOutputStream(), true);
            // 主菜单循环
            boolean inGroupChat = false;
            GroupChatWindow groupChatWindow = null;

            while (true) {//
                String command = dis.readUTF();

                if (command.equals("/get_users")) {
                    // 返回在线用户列表
                    StringBuilder usersStr = new StringBuilder("USERS:");
                    Set<User> onlineUsers = UserManager.getOnlineUsers();
                    for (User u : onlineUsers) {
                        usersStr.append(u.getName()).append(",");
                    }
                    if (usersStr.length() > 6) {
                        usersStr.deleteCharAt(usersStr.length() - 1); // 去掉最后的逗号
                    }
                    dos.writeUTF(usersStr.toString());
                    dos.flush();

                }
                // 在 ServerReaderThread.java 中添加群聊消息处理
                else if (command.startsWith("/join_group:")) {
                    int groupId = Integer.parseInt(command.substring("/join_group:".length()));
                    GroupManager.addUserToGroup(user.getName(), groupId);

                    // 通知群内其他成员
                    Set<String> members = GroupManager.getGroupMembers(groupId);
                    for (String member : members) {
                        if (!member.equals(user.getName())) {
                            User target = UserManager.getUser(member);
                            if (target != null && UserManager.isUserOnline(target)) {
                                DataOutputStream targetDos = new DataOutputStream(target.getSocket().getOutputStream());
                                targetDos.writeUTF("系统: " + user.getName() + " 加入了群聊 [" + groupId + "]");
                                targetDos.flush();
                            }
                        }
                    }
                }
                else if (command.startsWith("/send_group:")) {
                    // 格式: /send_group:123|你好
                    String payload = command.substring("/send_group:".length());
                    int sepIndex = payload.indexOf('|');
                    if (sepIndex != -1) {
                        int groupId = Integer.parseInt(payload.substring(0, sepIndex));
                        String msg = payload.substring(sepIndex + 1);

                        // ✅ 保存群聊消息记录
                        MessageManager.saveGroupMessage(groupId, user.getName(), msg);

                        // ✅ 群内广播（原逻辑保留）
                        Set<String> members = GroupManager.getGroupMembers(groupId);
                        for (String member : members) {
                            User target = UserManager.getUser(member);
                            if (target != null && UserManager.isUserOnline(target)) {
                                DataOutputStream targetDos = new DataOutputStream(target.getSocket().getOutputStream());
                                targetDos.writeUTF("GROUP:" + groupId + "|[" + groupId + "] " + user.getName() + ": " + msg);
                                targetDos.flush();
                            }
                        }
                    }
                }

                else if (command.startsWith("/leave_group:")) {
                    int groupId = Integer.parseInt(command.substring("/leave_group:".length()));
                    GroupManager.removeUserFromGroup(user.getName(), groupId);

                    // 通知群内其他成员
                    Set<String> members = GroupManager.getGroupMembers(groupId);
                    for (String member : members) {
                        User target = UserManager.getUser(member);
                        if (target != null && UserManager.isUserOnline(target)) {
                            DataOutputStream targetDos = new DataOutputStream(target.getSocket().getOutputStream());
                            targetDos.writeUTF("系统: " + user.getName() + " 离开了群聊 [" + groupId + "]");
                            targetDos.flush();
                        }
                    }
                }




                // 在 ServerReaderThread.java 中添加私聊消息处理
                else if (command.startsWith("PRIVATE:")) {
                    // 格式: PRIVATE:targetUser:message
                    String[] parts = command.split(":", 3);
                    if (parts.length == 3) {
                        String targetUser = parts[1];
                        String message = parts[2];

                        User target = UserManager.getUser(targetUser);
                        if (target != null && UserManager.isUserOnline(target)) {
                            System.out.println("[DEBUG] 服务端成功找到目标用户: " + target.getName());
                            System.out.println("[DEBUG] 正在转发消息: " + message + " → " + target.getSocket());
                            DataOutputStream targetDos = new DataOutputStream(target.getSocket().getOutputStream());
                            targetDos.writeUTF("PRIVATE:" + user.getName() + ":" + message);
                            targetDos.flush();
                        } else {
                            // 通知发送者目标用户不在线
                            dos.writeUTF("系统: " + targetUser + " 已离线，消息发送失败");
                            dos.flush();
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("用户断开连接: " + socket.getRemoteSocketAddress());
        } finally {
            UserManager.userLogout(socket);
        }
    }
}


