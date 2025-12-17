// ✅ 修复后的 MessageManager.java：群聊消息重复问题彻底解决
// 使用 timestamp 区分同内容的多条消息，避免误去重

package base;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MessageManager {
    private static final String MESSAGE_FILE = "messages_v2.dat";

    private static final Map<String, List<Message>> userMessages = new ConcurrentHashMap<>();
    private static final Map<Integer, List<Message>> groupMessages = new ConcurrentHashMap<>();

    public static class Message implements Serializable {
        public final String sender;
        public final String receiver;
        public final String content;
        public final long timestamp;
        public final boolean isGroup;

        public Message(String sender, String receiver, String content, boolean isGroup) {
            this.sender = sender;
            this.receiver = receiver;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
            this.isGroup = isGroup;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Message message = (Message) o;
            return isGroup == message.isGroup &&
                    timestamp == message.timestamp &&
                    Objects.equals(sender, message.sender) &&
                    Objects.equals(receiver, message.receiver) &&
                    Objects.equals(content, message.content);
        }

        @Override
        public int hashCode() {
            return Objects.hash(sender, receiver, content, timestamp, isGroup);
        }
    }

    public static void savePrivateMessage(String sender, String receiver, String content) {
        Message msg = new Message(sender, receiver, content, false);
        userMessages.computeIfAbsent(sender, k -> new ArrayList<>()).add(msg);
        userMessages.computeIfAbsent(receiver, k -> new ArrayList<>()).add(msg);
        saveToFile();
    }

    public static void saveGroupMessage(int groupId, String sender, String content) {
        Message msg = new Message(sender, String.valueOf(groupId), content, true);
        List<Message> messages = groupMessages.computeIfAbsent(groupId, k -> new ArrayList<>());
        if (!messages.contains(msg)) {
            messages.add(msg);
            saveToFile();
        }
    }

    public static List<Message> getPrivateChatHistory(String user1, String user2) {
        List<Message> result = new ArrayList<>();
        for (Message msg : userMessages.getOrDefault(user1, Collections.emptyList())) {
            if (!msg.isGroup && ((msg.sender.equals(user1) && msg.receiver.equals(user2)) ||
                    (msg.sender.equals(user2) && msg.receiver.equals(user1)))) {
                result.add(msg);
            }
        }
        result.sort(Comparator.comparingLong(m -> m.timestamp));
        return result;
    }

    public static List<Message> getGroupChatHistory(int groupId) {
        List<Message> result = new ArrayList<>(groupMessages.getOrDefault(groupId, Collections.emptyList()));
        result.sort(Comparator.comparingLong(m -> m.timestamp));
        return result;
    }

    private static void saveToFile() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(MESSAGE_FILE))) {
            oos.writeObject(userMessages);
            oos.writeObject(groupMessages);
        } catch (IOException e) {
            System.err.println("[错误] 保存消息记录失败: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void loadFromFile() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(MESSAGE_FILE))) {
            Map<String, List<Message>> loadedUser = (Map<String, List<Message>>) ois.readObject();
            Map<Integer, List<Message>> loadedGroup = (Map<Integer, List<Message>>) ois.readObject();
            userMessages.putAll(loadedUser);
            groupMessages.putAll(loadedGroup);
        } catch (FileNotFoundException e) {
            System.out.println("[INFO] 无历史记录文件，跳过加载。");
        } catch (Exception e) {
            System.err.println("[错误] 加载历史记录失败: " + e.getMessage());
        }
    }

    public static void removeGroupHistory(int groupId) {
        groupMessages.remove(groupId);
        saveToFile();
    }


    static {
        loadFromFile();
    }
}
