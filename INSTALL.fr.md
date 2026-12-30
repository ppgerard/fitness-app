# Installer l'application

[In English](INSTALL.md)

Il te faut un téléphone avec Android 8.0 ou plus récent. Il n'y a pas de version iPhone.

## Installer
1. Sur le téléphone, ouvre la [dernière version](https://github.com/ppgerard/fitness-app/releases/latest). Sous « Assets », touche le fichier qui finit par `.apk`.
2. Ouvre le fichier une fois téléchargé. Android demande si ton navigateur peut installer des applications : autorise-le, reviens en arrière et touche Installer.
3. Android peut avertir que l'application ne vient pas du Play Store. C'est normal pour une application partagée directement. Ne l'installe que depuis cette page.

Si le téléphone refuse :
- **Samsung** : désactive Paramètres > Sécurité et confidentialité > Blocage automatique, installe, puis réactive-le.
- **« Applications de développeurs non validés »** : certains pays demandent ce réglage, et d'autres suivront en 2027. Android fait attendre 24 heures la première fois. [Google l'explique ici](https://support.google.com/android/answer/17588095?hl=fr).

## Premiers pas
- Autorise les notifications : elles montrent le repos entre deux séries sur l'écran verrouillé.
- Dans les réglages (en haut à droite), choisis kg ou lb, et cache les onglets dont tu n'as pas besoin. L'application est en français ou en anglais, comme ton téléphone ; tu peux aussi choisir là.
- **Musculation** : crée un programme et ses séances, ou commence une séance vide. Une soixantaine d'exercices sont déjà là, et tu peux ajouter les tiens.
- **Course et natation** : voir plus bas.

**Xiaomi, Redmi et POCO** : ces téléphones peuvent arrêter une application quand l'écran est éteint. Si le téléphone ne vibre pas à la fin d'un repos, ouvre Paramètres > Applications > Gérer les applications, choisis celle-ci,
active « Démarrage automatique », et règle l'économie de batterie sur « Aucune restriction ». Les noms changent un peu d'une version à l'autre.

## Ajouter tes courses et tes nages
L'application lit le fichier FIT que ta montre enregistre. Seules les nages en piscine sont lues.
- **Suunto** : dans l'application Suunto, ouvre l'activité, puis les trois points, et enregistre le fichier FIT sur le téléphone. Touche ensuite « Ajouter » ici et choisis-le.
- **Garmin** : sur le site Garmin Connect, ouvre l'activité, puis la roue dentée, et choisis l'export du fichier d'origine (« Export Original »). Décompresse le fichier, puis touche « Ajouter » ici et choisis le fichier `.fit`.
- **Autres montres** : tout fichier FIT devrait marcher. Dis-le-nous si ce n'est pas le cas.
- **Sans montre** : touche « Ajouter », puis « Entrer à la main ».

Pour les recevoir sans exporter chaque fichier, configure une fois l'import automatique : Réglages > Import automatique. Il passe par un compte gratuit sur [intervals.icu](https://intervals.icu), relié à l'application de ta montre, et la page te donne chaque étape.
Ta clé ouvre ce compte : ne la tape que dans cette application, et ne l'envoie à personne.

## Mettre à jour
Quand une nouvelle version sort, l'application le dit au-dessus des onglets. Touche Télécharger, ouvre le fichier, puis touche Installer : elle remplace l'ancienne, et tes données restent.
La croix cache le message pendant une semaine. Dans Réglages > À propos, tu vois ta version, et tu peux télécharger la dernière.

**Ne désinstalle jamais l'application pour la mettre à jour : cela efface tes données.**

## Tes données
Ce que tu notes reste sur ton téléphone, et personne d'autre ne peut le voir. Personne ne peut donc te rendre tes données si tu perds le téléphone.
De temps en temps, utilise Réglages > Sauvegarde > Exporter, et garde le fichier ailleurs. Sur un nouveau téléphone, installe l'application et utilise Restaurer.

L'application utilise internet pour la carte derrière une course, que tu peux désactiver dans les réglages, pour l'import automatique si tu le configures, et pour demander une fois par jour à GitHub s'il y a une nouvelle version.
Avec cet import, tes courses et tes nages sont aussi sur intervals.icu, dans ton compte.

## Dis-nous ce que tu en penses
C'est une première version, et tes remarques décident de la suite. Écris à la personne qui t'a envoyé ici, ou [ouvre une « issue »](https://github.com/ppgerard/fitness-app/issues) si tu as un compte GitHub.
Toutes les remarques aident : ce qui n'est pas clair, ce qui manque, ce que tu n'utilises jamais. Pour un problème, donne :
- ta version (Réglages > À propos) et ton téléphone ;
- ce que tu as fait, et ce qui s'est passé ;
- une capture d'écran, s'il y a quelque chose à voir. Ne publie pas ton fichier de sauvegarde : il contient toutes tes données.
