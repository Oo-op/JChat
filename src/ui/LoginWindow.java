package ui;

import javax.swing.*;

import base.Client;
import base.UserDataManager;

import java.awt.*;

public class LoginWindow extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private UserDataManager userDataManager;
    private Client client;

    public LoginWindow(Client client) {
        setTitle("登录");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        this.client = client;
        this.userDataManager = new UserDataManager();
        initializeUI();
    }

    private void initializeUI() {
        setTitle("聊天室登录");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JPanel inputPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.2;
        inputPanel.add(new JLabel("用户名:"), gbc);
        
        gbc.gridx = 1; gbc.weightx = 0.8;
        usernameField = new JTextField(15);
        inputPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.2;
        inputPanel.add(new JLabel("密码:"), gbc);
        
        gbc.gridx = 1; gbc.weightx = 0.8;
        passwordField = new JPasswordField(15);
        inputPanel.add(passwordField, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton loginButton = new JButton("登录");
        JButton registerButton = new JButton("注册");
        loginButton.setPreferredSize(new Dimension(100, 35));
        registerButton.setPreferredSize(new Dimension(100, 35));

        loginButton.addActionListener(e -> handleLogin());
        registerButton.addActionListener(e -> handleRegister());

        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        mainPanel.add(inputPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
        
        getRootPane().setDefaultButton(loginButton);
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "用户名和密码不能为空！");
            return;
        }

        if (userDataManager.validateUser(username, password)) {
            userDataManager = new UserDataManager();  // 重新加载 users.txt 文件
            client.setUsername(username);
            MainWindow mainWindow = new MainWindow(client);
            client.setMainWindow(mainWindow);

            client.startClient();
            dispose();

            // 创建并显示主窗口
            SwingUtilities.invokeLater(() -> {
                mainWindow.setVisible(true);
            });
        } else {
            JOptionPane.showMessageDialog(this, "用户名或密码错误！");
        }
    }

    private void handleRegister() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "用户名和密码不能为空！");
            return;
        }

        if (userDataManager.registerUser(username, password)) {
            JOptionPane.showMessageDialog(this, "注册成功！");
            userDataManager = new UserDataManager();
            client.setUserDataManager(userDataManager);
        } else {
            JOptionPane.showMessageDialog(this, "用户名已存在！");
        }
    }
}