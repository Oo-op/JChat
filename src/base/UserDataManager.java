package base;

import java.io.*;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
public class UserDataManager {
    private static final String USER_DATA_FILE = "userdata.dat";
    private Map<String, String> userCredentials; // username -> password

    public UserDataManager() {
        userCredentials = new HashMap<>();
        loadUserData();
    }

    @SuppressWarnings("unchecked")
    private void loadUserData() {
        File file = new File(USER_DATA_FILE);
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                userCredentials = (Map<String, String>) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
    }

    private void saveUserData() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(USER_DATA_FILE))) {
            oos.writeObject(userCredentials);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean registerUser(String username, String password) {
        if (userCredentials.containsKey(username)) {
            return false; // 用户名已存在
        }
        userCredentials.put(username, password);
        saveUserData();
        return true;
    }

    public boolean validateUser(String username, String password) {
        String storedPassword = userCredentials.get(username);
        return storedPassword != null && storedPassword.equals(password);
    }

    public static Set<String> getAllUsernames() {
        File file = new File(USER_DATA_FILE);
        if (!file.exists()) return Collections.emptySet();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Map<String, String> userCredentials = (Map<String, String>) ois.readObject();
            return userCredentials.keySet();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return Collections.emptySet();
        }
    }

} 