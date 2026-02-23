package P1_Serveur;

import P2_Message.Msg;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Client {

    private static ObjectOutputStream out;
    private static ObjectInputStream in;
    private static String pseudo;

    private static final Scanner sc = new Scanner(System.in);

    private static volatile boolean authenticated = false;
    private static volatile boolean waitingResponse = false;

    public static void main(String[] args) throws Exception {

        Socket socket = new Socket("localhost", 5003);
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());

        System.out.println(" Connecté au serveur");

        // Thread réception
        new Thread(() -> {
            try {
                while (true) {
                    Msg msg = (Msg) in.readObject();
                    handleIncomingMessage(msg);
                }
            } catch (Exception e) {
                System.out.println(" Deconnexion du serveur ");
                System.exit(0);
            }
        }).start();

        showAuthMenu();
        mainMenu();
    }

    // ==========================
    // Menu authentification
    // ==========================

    private static void showAuthMenu() throws Exception {

        while (!authenticated) {

            System.out.println("\n╔═════════════════════════════╗");
            System.out.println("║   DALAL AK JAAM WAKH BA MARR  ║");
            System.out.println("╚═══════════════════════════════╝");
            System.out.println("1  Se connecter");
            System.out.println("2  S'inscrire");
            System.out.print("Choix : ");

            int choix = Integer.parseInt(sc.nextLine());

            switch (choix) {
                case 1:
                    login();
                    break;
                case 2:
                    register();
                    break;
                default:
                    System.out.println("️ Choix invalide");
            }

            Thread.sleep(200);
        }
    }

    private static void register() throws Exception {

        System.out.println("\n INSCRIPTION ");
        System.out.print("Identifiant : ");
        String user = sc.nextLine();
        System.out.print("Mot de passe : ");
        String password = sc.nextLine();
        System.out.print("Confirmer mot de passe : ");
        String confirm = sc.nextLine();

        if (!password.equals(confirm)) {
            System.out.println(" Les mots de passe ne correspondent pas");
            return;
        }

        waitingResponse = true;

        Msg msg = new Msg(
                Msg.Type.REGISTER_REQUEST,
                user,
                "SERVER",
                ""
        );

        msg.setPassword(password);

        out.writeObject(msg);
        out.flush();

        waitServerResponse();
    }


    private static void login() throws Exception {

        System.out.println("\n CONNEXION ");
        System.out.print("Identifiant : ");
        String user = sc.nextLine();
        System.out.print("Mot de passe : ");
        String password = sc.nextLine();

        waitingResponse = true;

        Msg msg = new Msg(
                Msg.Type.LOGIN_REQUEST,
                user,
                "SERVER",
                ""
        );

        msg.setPassword(password);

        out.writeObject(msg);
        out.flush();

        waitServerResponse();

        if (authenticated) {
            pseudo = user;
        }
    }

    private static void waitServerResponse() throws InterruptedException {

        int attempts = 0;

        while (waitingResponse && attempts < 30) {
            Thread.sleep(100);
            attempts++;
        }
    }


    private static void handleIncomingMessage(Msg msg) {

        switch (msg.getType()) {

            case REGISTER_SUCCESS:
                System.out.println("\n " + msg.getContenu());
                waitingResponse = false;
                break;

            case REGISTER_FAILURE:
            case LOGIN_FAILURE:
                System.out.println("\n " + msg.getContenu());
                waitingResponse = false;
                break;

            case LOGIN_SUCCESS:
                authenticated = true;
                waitingResponse = false;
                System.out.println(  msg.getContenu());
                break;

            case CLIENT_TO_CLIENT:
                System.out.println("\n [" + msg.getSource() + "] : " + msg.getContenu());
                break;

            case CONVERSATIONS_LIST:
                displayConversations((Map<String, List<Msg>>) msg.getData());
                break;
        }
    }

    // ==========================
    // Menu principal
    // ==========================

    private static void mainMenu() throws Exception {

        while (true) {

            System.out.println("\n═══════════════════════════");
            System.out.println("1 → Voir mes conversations");
            System.out.println("2 → Nouveau message");
            System.out.println("3 → Se deconnecter");
            System.out.println("═══════════════════════════");
            System.out.print("Choix\n:  ");

            int choix = Integer.parseInt(sc.nextLine());

            switch (choix) {
                case 1:
                    Conversations();
                    break;
                case 2:
                    NewMessage();
                    break;
                case 3:
                    disconnect();
                    return;
                default:
                    System.out.println(" Choix invalide");
            }
        }
    }

    private static void Conversations() throws Exception {

        out.writeObject(new Msg(
                Msg.Type.GET_CONVERSATIONS,
                pseudo,
                "SERVER",
                ""
        ));

        out.flush();
        Thread.sleep(500);
    }

    private static void displayConversations(Map<String, List<Msg>> conversations) {

        System.out.println("\n VOS CONVERSATIONS :");

        if (conversations.isEmpty()) {
            System.out.println("Aucune conversation");
            return;
        }

        for (Map.Entry<String, List<Msg>> entry : conversations.entrySet()) {

            System.out.println("\n Avec " + entry.getKey() );

            for (Msg msg : entry.getValue()) {

                String prefix = msg.getSource().equals(pseudo)
                        ? "Vous"
                        : msg.getSource();

                System.out.println(prefix + " : " + msg.getContenu());
            }
        }
    }

    private static void NewMessage() throws Exception {

        System.out.print("Destinataire : ");
        String dest = sc.nextLine();

        System.out.print("Message : ");
        String content = sc.nextLine();

        Msg msg = new Msg(
                Msg.Type.CLIENT_TO_CLIENT,
                pseudo,
                dest,
                content
        );

        out.writeObject(msg);
        out.flush();

        System.out.println("Message envoyer");
    }

    private static void disconnect() throws Exception {

        out.writeObject(new Msg(
                Msg.Type.DISCONNECT,
                pseudo,
                "SERVER",
                ""
        ));

        out.flush();

        System.out.println("Déconnexion Réussi");
        System.exit(0);
    }
}
