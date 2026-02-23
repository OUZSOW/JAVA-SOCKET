# JAVA-SOCKET
  PRESENTER PAR OUSMANE SOW ET CHEIKH OMAR FOUTIYOU DIALLO
  
  Application de messagerie instantanée en Java

Description
ChatApp est une application de messagerie instantanée développée en Java dans le cadre d'un mini-projet pour le module de Java Socket. Elle permet à plusieurs utilisateurs de communiquer en temps réel via une architecture client-serveur basée sur les sockets TCP. 

Fonctionnalités
L'application propose un système complet d'authentification. Chaque utilisateur peut créer un compte avec un pseudo et un mot de passe, puis se connecter. Le serveur empêche les doubles connexions simultanées avec le même compte et vérifie les identifiants avant d'autoriser l'accès.

La messagerie est entièrement en temps réel grâce aux sockets TCP. Les messages privés sont échangés directement entre deux utilisateurs via le serveur. Si le destinataire est hors ligne au moment de l'envoi, le message est mis en file d'attente et lui est automatiquement livré dès sa prochaine connexion. Toutes les conversations sont sauvegardées et restent accessibles après déconnexion.Ces informations se mettent à jour automatiquement lors des connexions et déconnexions.

Le projet est organisé en deux packages principaux. Le package serveur contient la logique côté serveur et la logique coté client et le package message contient la logique côté message.

Côté serveur, la classe Serveur gère l'écoute des connexions entrantes sur le port 5003. Pour chaque client qui s'inscrit, un thread  est créé , permettant des communications simultanées sans blocage. Côté client, la classe Client gère la connexion TCP et interprète les réponses du serveur et d'un autre client. 

La communication entre le client et le serveur se fait en texte pur sur TCP, avec une commande par ligne. Le client peut envoyer des commandes pour s'inscrire, se connecter, envoyer un message,se déconnecter. Le serveur répond avec des codes standardisés indiquant le succès ou l'échec de chaque opération, et envoie des notifications en temps réel à tous les clients concernés lors d'événements comme une connexion, une déconnexion ou la réception d'un message mais aussi le serveur peut supprimer un utilisateur.

Toutes les données sont stockées dans des fichiers JSON dans un dossier nommé datauser, créé automatiquement au premier lancement du serveur. Un fichier utilisateurs.json contient tous les comptes enregistrés. Chaque conversation est stockée dans un fichier séparé dont le nom est composé des pseudos des deux participants triés alphabétiquement, ce qui garantit l'unicité du fichier quel que soit l'expéditeur. 

Le projet nécessite uniquement le JDK Java 11 ou supérieur, sans aucune dépendance externe.

Pour lancer l'application, il faut toujours démarrer le serveur en premier en exécutant la classe serveur.Serveur, puis cliquer sur le bouton Démarrer dans l'interface graphique. Ensuite, autant d'instances de client que souhaité peuvent être lancées pour simuler plusieurs utilisateurs. Chaque utilisateur doit créer un compte via l'onglet Inscription avant de pouvoir se connecter.

Le projet utilise uniquement des technologies incluses dans le JDK standard Java. La communication réseau repose sur les Java Sockets en mode TCP. Le serveur est multi-threadé avec un thread par client connecté.
