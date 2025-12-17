// ✅ 整合后的 Client.java，修复"未打开窗口时消息不保存"问题
package base;

import javax.swing.*;

import ui.GroupChatWindow;
import ui.LoginWindow;
import ui.MainWindow;
import ui.PrivateChatWindow;

import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Client {
    private Socket socket;
    private String username;
    private DataOutputStream dos;
    private ClientReadThread readThread;
    private UserDataManager userDataManager = new UserDataManager();
    private MainWindow mainWindow;

    private Set<String> registeredUsers = new HashSet<>();
    private Map<Integer, GroupChatWindow> groupChatWindows = new ConcurrentHashMap<>();
    private Map<String, PrivateChatWindow> privateChatWindows = new ConcurrentHashMap<>();

    private Set<String> pendingPrivateMessages = new HashSet<>();
    private Set<Integer> pendingGroupMessages = new HashSet<>();

    private Set<Integer> myGroups = new HashSet<Integer>();
    public Set<Integer> getMyGroups() { return myGroups; }
    public void addMyGroup(int groupId) { myGroups.add(groupId); saveMyGroups(); if (mainWindow != null) mainWindow.refreshGroupList(); }
    public void removeMyGroup(int groupId) { myGroups.remove(groupId); saveMyGroups(); if (mainWindow != null) mainWindow.refreshGroupList(); }
    public void removeGroupHistory(int groupId) { MessageManager.removeGroupHistory(groupId); }

    public void saveMyGroups() {
        if (username == null) return;
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("mygroups_" + username + ".dat"))) {
            oos.writeObject(myGroups);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public void loadMyGroups() {
        if (username == null) return;
        File file = new File("mygroups_" + username + ".dat");
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                myGroups = (Set<Integer>) ois.readObject();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public Socket getSocket() { return socket; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; loadMyGroups(); }
    public void setMainWindow(MainWindow mainWindow) { this.mainWindow = mainWindow; }
    public UserDataManager getUserDataManager() { return userDataManager; }
    public void setUserDataManager(UserDataManager userDataManager) { this.userDataManager = userDataManager; }
    public void setRegisteredUsers(Set<String> users) { this.registeredUsers = users; }
    public Set<String> getRegisteredUsers() { return registeredUsers; }

    public Set<String> getPendingPrivateUsers() { return pendingPrivateMessages; }

    public Set<Integer> getPendingGroupMessages() { return pendingGroupMessages; }
    public void addPendingGroupMessage(int groupId) {
        pendingGroupMessages.add(groupId);
        if (mainWindow != null) mainWindow.refreshGroupList();
    }
    public void clearPendingGroupMessage(int groupId) {
        if (pendingGroupMessages.remove(groupId) && mainWindow != null) {
            mainWindow.refreshGroupList();
        }
    }

    public void registerGroupWindow(int groupId, GroupChatWindow window) {
        groupChatWindows.put(groupId, window);
    }
    public void unregisterGroupWindow(int groupId) {
        groupChatWindows.remove(groupId);
    }
    public boolean hasGroupWindow(int groupId) {
        return groupChatWindows.containsKey(groupId);
    }
    public void focusGroupWindow(int groupId) {
        GroupChatWindow window = groupChatWindows.get(groupId);
        if (window != null) {
            window.setVisible(true);
            window.toFront();
            clearPendingGroupMessage(groupId);
        }
    }

    public void appendGroupMessage(int groupId, String message) {
        GroupChatWindow win = groupChatWindows.get(groupId);
        if (win != null) {
            win.appendMessage(message);
        } else {
            System.out.println("[提示] 自动打开群聊窗口: groupId=" + groupId);
            SwingUtilities.invokeLater(() -> {
                GroupChatWindow newWin = new GroupChatWindow(this, groupId);
                groupChatWindows.put(groupId, newWin);
                // ❌ 不需要再 newWin.appendMessage(message)
            });
            addPendingGroupMessage(groupId);
        }
    }

    public void openPrivateChat(String targetUsername) {
        if (privateChatWindows.containsKey(targetUsername)) {
            PrivateChatWindow window = privateChatWindows.get(targetUsername);
            window.setVisible(true);
            window.toFront();
            clearPendingPrivateMessage(targetUsername);
            return;
        }
        PrivateChatWindow privateChatWindow = new PrivateChatWindow(this, username, targetUsername);
        privateChatWindows.put(targetUsername, privateChatWindow);
        privateChatWindow.setVisible(true);
        clearPendingPrivateMessage(targetUsername);
    }
    public boolean hasPrivateWindow(String username) {
        return privateChatWindows.containsKey(username);
    }
    public void closePrivateChat(String username) {
        privateChatWindows.remove(username);
    }

    public void appendPrivateMessage(String sender, String message) {
        // ✅ 永远保存消息
        MessageManager.savePrivateMessage(sender, username, message);

        SwingUtilities.invokeLater(() -> {
            if (privateChatWindows.containsKey(sender)) {
                privateChatWindows.get(sender).appendMessage(sender + ": " + message);
            } else {
                addPendingPrivateMessage(sender);
            }
        });
    }

    public void sendCommand(String command) {
        try {
            if (dos != null) {
                dos.writeUTF(command);
                dos.flush();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void updateUserList(Set<String> allUsers, Set<String> onlineUsers) {
        if (mainWindow != null) {
            mainWindow.updateUsers(new ArrayList<>(allUsers), onlineUsers);
        } else {
            System.out.println("[ERROR] mainWindow 为 null，无法更新用户列表！");
        }
    }

    public void updateOnlineUsers(Set<String> allUsers, Set<String> onlineUsers) {
        if (mainWindow != null) {
            mainWindow.updateUsers(new ArrayList<>(allUsers), onlineUsers);
        }
        System.out.println("收到用户列表: 全部=" + allUsers.size() + ", 在线=" + onlineUsers.size());
    }

    public void logout() {
        try {
            if (dos != null) {
                dos.writeUTF("LOGOUT:" + username);
                dos.flush();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            if (mainWindow != null) {
                mainWindow.dispose();
            }
            System.exit(0);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void startClient() {
        try {
            socket = new Socket("127.0.0.1", 8881);
            dos = new DataOutputStream(socket.getOutputStream());

            readThread = new ClientReadThread(socket, this);
            readThread.start();

            dos.writeUTF("LOGIN:" + username);
            dos.flush();

            System.out.println("登录成功！开始聊天吧！");
            loadMyGroups();  // 登录成功后加载群聊列表
            if (mainWindow != null) {
                mainWindow.refreshGroupList();  // 刷新主窗口的群聊列表
            }
        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "连接服务器失败！", "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void addPendingPrivateMessage(String username) {
        pendingPrivateMessages.add(username);
        if (mainWindow != null) mainWindow.refreshUserList();
    }
    public void clearPendingPrivateMessage(String username) {
        if (pendingPrivateMessages.remove(username) && mainWindow != null) {
            mainWindow.refreshUserList();
        }
    }

    public void joinGroupChat(int groupId) {
        try {
            if (dos != null) {
                dos.writeUTF("/join_group:" + groupId);
                dos.flush();
                addMyGroup(groupId);
            }
        } catch (IOException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "加入群聊失败", "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Client client = new Client();
            LoginWindow loginWindow = new LoginWindow(client);
            loginWindow.setVisible(true);
        });
    }
}
