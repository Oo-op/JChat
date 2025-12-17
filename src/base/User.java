package base;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;

public class User {
    private final String name;
    private final Socket socket;
    private DataOutputStream dos;
    private InputStream is;

    public User(String name, Socket socket) {
        this.name = name;
        this.socket = socket;
    }

    public String getName() {
        return name;
    }

    public Socket getSocket() {
        return socket;
    }

    public DataOutputStream getDos() {
        return dos;
    }

    public InputStream getIs() {
        if (socket == null) return null;
        if (is == null) {
            try {
                is = socket.getInputStream();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return is;
    }

    public synchronized DataOutputStream getOutputStream() throws IOException {
        if (socket == null) {
            throw new IOException("User socket is null");
        }
        if (dos == null) {
            dos = new DataOutputStream(socket.getOutputStream());
        }
        return dos;
    }

    @Override
    public int hashCode() {
        return name != null ? name.hashCode() : 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof User)) return false;
        User other = (User) obj;
        return name != null && name.equals(other.name);
    }
}
