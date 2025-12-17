package base;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GroupManager {
    // 群组号 -> 群组成员集合
    private static final Map<Integer, Set<String>> groups = new ConcurrentHashMap<>();
    
    // 用户 -> 所在群组集合
    private static final Map<String, Set<Integer>> userGroups = new ConcurrentHashMap<>();

    // 添加用户到群组
    public static void addUserToGroup(String username, int groupNumber) {
        groups.computeIfAbsent(groupNumber, k -> new HashSet<>()).add(username);
        userGroups.computeIfAbsent(username, k -> new HashSet<>()).add(groupNumber);
    }

    // 从群组移除用户
    public static void removeUserFromGroup(String username, int groupNumber) {
        Set<String> groupMembers = groups.get(groupNumber);
        if (groupMembers != null) {
            groupMembers.remove(username);
            if (groupMembers.isEmpty()) {
                groups.remove(groupNumber);
            }
        }
        
        Set<Integer> userGroupSet = userGroups.get(username);
        if (userGroupSet != null) {
            userGroupSet.remove(groupNumber);
            if (userGroupSet.isEmpty()) {
                userGroups.remove(username);
            }
        }
    }

    // 获取群组成员
    public static Set<String> getGroupMembers(int groupNumber) {
        return groups.getOrDefault(groupNumber, new HashSet<>());
    }

    // 获取用户所在的群组
    public static Set<Integer> getUserGroups(String username) {
        return userGroups.getOrDefault(username, new HashSet<>());
    }

    // 检查用户是否在群组中
    public static boolean isUserInGroup(String username, int groupNumber) {
        Set<String> groupMembers = groups.get(groupNumber);
        return groupMembers != null && groupMembers.contains(username);
    }

    // 获取群组数量
    public static int getGroupCount() {
        return groups.size();
    }

    // 记录用户在群聊窗口中的状态
    private static final Map<String, Set<Integer>> userActiveWindows = new ConcurrentHashMap<>();

    // 设置用户在群聊窗口中的状态
    public static void setUserActiveInGroup(String username, int groupNumber, boolean active) {
        if (active) {
            userActiveWindows.computeIfAbsent(username, k -> new HashSet<>()).add(groupNumber);
        } else {
            Set<Integer> activeGroups = userActiveWindows.get(username);
            if (activeGroups != null) {
                activeGroups.remove(groupNumber);
                if (activeGroups.isEmpty()) {
                    userActiveWindows.remove(username);
                }
            }
        }
    }

    // 检查用户是否在群聊窗口中
    public static boolean isUserActiveInGroup(String username, int groupNumber) {
        Set<Integer> activeGroups = userActiveWindows.get(username);
        return activeGroups != null && activeGroups.contains(groupNumber);
    }
}