package base;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {
    // 线程安全的在线用户集合
    static final Set<User> onlineUsers = ConcurrentHashMap.newKeySet();
    
    // 用户名到用户的映射
    private static final Map<String, User> usernameToUser = new ConcurrentHashMap<>();

    // 用户上线
    public static synchronized void userLogin(User user) {
        // 检查是否有同名用户在线
        User existingUser = usernameToUser.get(user.getName());
        if (existingUser != null) {
            // 踢出原用户
            try {
                DataOutputStream dos = new DataOutputStream(existingUser.getSocket().getOutputStream());
                dos.writeUTF("系统: 你的账号在其他地方登录，你已被强制下线");
                dos.flush();
            } catch (IOException e) {
                System.err.println("通知原用户下线失败: " + e.getMessage());
            }
            // 移除原用户
            onlineUsers.remove(existingUser);
            usernameToUser.remove(user.getName());
            System.out.println("[系统] " + existingUser.getName() + " 被强制下线");
        }
        
        // 添加新用户
        onlineUsers.add(user);
        usernameToUser.put(user.getName(), user);
        System.out.println("[系统] " + user.getName() + " 上线");
    }

    // 用户下线（通过User对象）
    public static synchronized void userLogout(User user) {
        if (onlineUsers.remove(user)) {
            usernameToUser.remove(user.getName());
            System.out.println("[系统] " + user.getName() + " 下线");
        }
    }

    // 用户下线（通过Socket对象）
    public static synchronized void userLogout(Socket socket) {
        onlineUsers.removeIf(user -> {
            boolean match = user.getSocket().equals(socket);
            if (match) {
                usernameToUser.remove(user.getName());
                System.out.println("[系统] " + user.getName() + " 异常断开");
            }
            return match;
        });
    }

    // 检查用户是否在线
    public static boolean isUserOnline(User user) {
        return onlineUsers.contains(user) &&
                !user.getSocket().isClosed() &&
                user.getSocket().isConnected();
    }

    // 通过Socket查找在线用户
    public static User getOnlineUser(Socket socket) {
        for (User user : onlineUsers) {
            if (user.getSocket().equals(socket)) {
                return user;
            }
        }
        return null;
    }

    // 获取在线用户列表（返回不可修改的副本）
    public static Set<User> getOnlineUsers() {
        return Collections.unmodifiableSet(onlineUsers);
    }

    // 获取在线人数
    public static int getOnlineCount() {
        return onlineUsers.size();
    }

    // 通过用户名获取用户对象
    public static User getUser(String username) {
        return usernameToUser.get(username);
    }
}