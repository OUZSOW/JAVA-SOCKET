package P1_Serveur;

import P2_Message.Msg;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Serveur {

    private static final int PORT = 5003;
    private static final String USERS_FILE = "users.dat";

    private final Map<String, String> users = new ConcurrentHashMap<>();
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final Map<String, List<Msg>> conversations = new ConcurrentHashMap<>();

    public Serveur() {
        loadUsers();
    }

    public static void main(String[] args) {
        try {
            new Serveur().start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    // Chargement utilisateurs

    @SuppressWarnings("unchecked")
    private void loadUsers() {
        File file = new File(USERS_FILE);

        if (file.exists()) {
            try (ObjectInputStream ois =
                         new ObjectInputStream(new FileInputStream(file))) {

                Map<String, String> loadedUsers =
                        (Map<String, String>) ois.readObject();

                users.putAll(loadedUsers);
                System.out.println(  users.size() + " utilisateur charger");

            } catch (Exception e) {
                System.out.println(" Erreur chargement : " + e.getMessage());
            }
        } else {
            System.out.println(" Aucun utilisateur enregistrer");
        }
    }

    private synchronized void saveUsers() {
        try (ObjectOutputStream oos =
                     new ObjectOutputStream(new FileOutputStream(USERS_FILE))) {

            oos.writeObject(new HashMap<>(users));
            System.out.println(" Utilisateurs sauvegardés");

        } catch (Exception e) {
            System.out.println(" Erreur sauvegarde : " + e.getMessage());
        }
    }



    // Démarrage serveur

    public void start() throws IOException {

        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Serveur démarré sur le port " + PORT);

        // Thread console admin
        new Thread(() -> {

            Scanner sc = new Scanner(System.in);

            while (true) {
                try {
                    System.out.print("Commande admin : ");
                    String cmd = sc.nextLine();

                    if (cmd.startsWith("delete ")) {
                        String user = cmd.substring(7).trim();
                        deleteUser(user);
                    }

                } catch (Exception e) {
                    System.out.println("Erreur console admin : " + e);
                }
            }

        }).start();

        // Boucle clients
        while (true) {
            Socket socket = serverSocket.accept();
            new ClientHandler(socket).start();
        }
    }


    private synchronized void deleteUser(String user) {

        // déconnecter si connecté
        ClientHandler handler = clients.get(user);
        if (handler != null) {
            handler.disconnect();
        }

        // supprimer le compte
        if (users.remove(user) != null) {

            System.out.println("Utilisateur supprimé : " + user);
            saveUsers();
            loadUsers();
        } else {
            System.out.println("Utilisateur introuvable : " + user);
        }

        // supprimer conversations (optionnel)
        conversations.entrySet().removeIf(e -> e.getKey().contains(user));
    }





    // Classe Client

    class ClientHandler extends Thread {

        private final Socket socket;
        private ObjectOutputStream out;
        private ObjectInputStream in;
        private String pseudo;
        private boolean authenticated = false;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {

            try {
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                // Phase authentification
                while (!authenticated) {

                    Msg msg = (Msg) in.readObject();

                    if (msg.getType() == Msg.Type.REGISTER_REQUEST) {
                        handleRegistration(msg);
                    } else if (msg.getType() == Msg.Type.LOGIN_REQUEST) {
                        handleLogin(msg);
                    }
                }

                // Boucle principale
                while (true) {

                    Msg msg = (Msg) in.readObject();

                    switch (msg.getType()) {

                        case CLIENT_TO_CLIENT:
                            handlePrivateMessage(msg);
                            break;

                        case GET_CONVERSATIONS:
                            sendConversationsList();
                            break;

                        case DISCONNECT:
                            disconnect();
                            return;

                        default:
                            System.out.println(" Type inconnu");
                    }
                }

            } catch (Exception e) {
                disconnect();
            }
        }


        // Inscription

        private void handleRegistration(Msg msg) throws IOException {

            String user = msg.getSource();
            String pass = msg.getPassword();

            if (users.containsKey(user)) {

                sendMessage(new Msg(
                        Msg.Type.REGISTER_FAILURE,
                        "SERVER",
                        user,
                        "Identifiant déjà utilisé"
                ));

            } else {

                users.put(user, pass);
                saveUsers();

                sendMessage(new Msg(
                        Msg.Type.REGISTER_SUCCESS,
                        "SERVER",
                        user,
                        "Inscription réussie "
                ));

                System.out.println(" Nouvel utilisateur : " + user);
            }
        }


        // Connexion

        private void handleLogin(Msg msg) throws IOException {

            String user = msg.getSource();
            String pass = msg.getPassword();

            if (!users.containsKey(user)) {

                sendMessage(new Msg(
                        Msg.Type.LOGIN_FAILURE,
                        "SERVER",
                        user,
                        "Identifiant inexistant"
                ));

            } else if (!users.get(user).equals(pass)) {

                sendMessage(new Msg(
                        Msg.Type.LOGIN_FAILURE,
                        "SERVER",
                        user,
                        "Mot de passe incorrect"
                ));

            } else if (clients.containsKey(user)) {

                sendMessage(new Msg(
                        Msg.Type.LOGIN_FAILURE,
                        "SERVER",
                        user,
                        "Déjà connecté"
                ));

            } else {

                pseudo = user;
                authenticated = true;
                clients.put(pseudo, this);

                sendMessage(new Msg(
                        Msg.Type.LOGIN_SUCCESS,
                        "SERVER",
                        pseudo,
                        "Connecté avec succès"
                ));

                System.out.println( pseudo + " connecté");
            }
        }

        // Message privé

        private void handlePrivateMessage(Msg msg) throws IOException {

            String dest = msg.getDestination();
            String convKey = getConversationKey(msg.getSource(), dest);

            conversations
                    .computeIfAbsent(convKey, k -> new ArrayList<>())
                    .add(msg);

            ClientHandler destHandler = clients.get(dest);

            if (destHandler != null) {

                destHandler.sendMessage(msg);

                System.out.println( msg.getSource()
                        + dest
                        + msg.getContenu());

            } else {

                sendMessage(new Msg(
                        Msg.Type.CLIENT_TO_CLIENT,
                        "SERVER",
                        pseudo,
                         dest + " n'est pas connecté"
                ));
            }
        }


        // Liste conversations

        private void sendConversationsList() throws IOException {

            Map<String, List<Msg>> userConversations = new HashMap<>();

            for (Map.Entry<String, List<Msg>> entry : conversations.entrySet()) {

                String[] users = entry.getKey().split(" ");

                if (users[0].equals(pseudo) || users[1].equals(pseudo)) {

                    String otherUser =
                            users[0].equals(pseudo) ? users[1] : users[0];

                    userConversations.put(otherUser, entry.getValue());
                }
            }

            Msg response = new Msg(
                    Msg.Type.CONVERSATIONS_LIST,
                    "SERVER",
                    pseudo,
                    "Vos conversations"
            );

            response.setData(userConversations);
            sendMessage(response);
        }


        // Méthodes utilitaires

        private void sendMessage(Msg msg) throws IOException {
            out.writeObject(msg);
            out.flush();
        }

        private void disconnect() {
            if (pseudo != null) {
                clients.remove(pseudo);
                System.out.println( pseudo + " déconnecté");
            }

            try {
                socket.close();
            } catch (IOException ignored) {}
        }

        private String getConversationKey(String u1, String u2) {
            return u1.compareTo(u2) < 0
                    ? u1 + " " + u2
                    : u2 + " " + u1;
        }
    }
}
