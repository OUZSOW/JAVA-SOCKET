package P2_Message;

import java.io.Serializable;

public class Msg implements Serializable {

    private static final long serialVersionUID = 1L;

    // ==========================
    // Types de messages
    // ==========================
    public enum Type {
        REGISTER_REQUEST,
        REGISTER_SUCCESS,
        REGISTER_FAILURE,
        LOGIN_REQUEST,
        LOGIN_SUCCESS,
        LOGIN_FAILURE,
        CLIENT_TO_CLIENT,
        GET_CONVERSATIONS,
        CONVERSATIONS_LIST,
        DISCONNECT
    }

    private Type type;
    private String source;
    private String destination;
    private String contenu;
    private String password;
    private Object data;

    // Constructeur

    public Msg(Type type, String source, String destination, String contenu) {
        this.type = type;
        this.source = source;
        this.destination = destination;
        this.contenu = contenu;
    }


    // Getters

    public Type getType() {
        return type;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public String getContenu() {
        return contenu;
    }

    public String getPassword() {
        return password;
    }

    public Object getData() {
        return data;
    }


    // Setters

    public void setPassword(String password) {
        this.password = password;
    }

    public void setData(Object data) {
        this.data = data;
    }
}
