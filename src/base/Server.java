package base;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    // 存储所有在线用户的线程
    private static final Map<String, ServerReaderThread> onlineUsers = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(8881)) {
            System.out.println("服务器已启动，监听端口: 8881");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("新用户连接: " + socket.getRemoteSocketAddress());

                ServerReaderThread thread = new ServerReaderThread(socket);
                thread.start();
            }
        } catch (Exception e) {
            System.err.println("服务器启动失败: " + e.getMessage());
        }
    }

    public static void addOnlineUser(String username, ServerReaderThread thread) {
        onlineUsers.put(username, thread);
        broadcastMessage("[系统] " + username + " 上线了", "系统");
    }

    public static void removeOnlineUser(String username) {
        if (onlineUsers.remove(username) != null) {
            broadcastMessage("[系统] " + username + " 下线了", "系统");
        }
    }

    public static void broadcastMessage(String message, String sender) {
        onlineUsers.forEach((name, thread) -> {
            if (!name.equals(sender)) {
                thread.sendMessage(message);
            }
        });
    }
}