# H00K Photos Cloud v0.3
APK autonome pour Android 13 ou ultérieur. Conçu pour le S21 Ultra Android 14.
Le fournisseur système CloudMediaProvider présente des images sélectionnées
via une autorisation de lecture persistante, obtenue par le sélecteur de dossiers
Android (SAF). Nextcloud reste responsable de sa connexion au serveur.

## Essai
1. Installer l'APK sur le S21. Ouvrir H00K Photos Cloud.
2. Choisir un petit dossier contenant deux à cinq photos de test via Nextcloud
   dans le sélecteur de dossiers Android. Si Nextcloud n'apparaît pas ou si
   le bouton de choix de dossier est indisponible : ne pas choisir toute la
   mémoire du téléphone. Un essai avec un dossier local valide le fournisseur,
   pas l'accès distant. Une connexion directe WebDAV serait alors une V0.2.
3. Vérifier le nombre de photos indexées. L'index contient uniquement les
   identifiants, types, tailles et dates de modification ; pas les originaux.
4. Dans l’onglet Albums, ouvre Nextcloud (tout le dossier sélectionné) ou un sous-dossier nommé Nextcloud / chemin. L’interface d’Android ne permet pas de déplier une arborescence. Les chemins restent visibles dans les noms.
5. Si le fournisseur ne figure pas dans les paramètres de l'application de
   médias cloud du système, utiliser l'activation ADB de test ci-dessous.
5. Sélectionner H00K Photos Cloud dans les réglages du sélecteur Android
   (Paramètres > rechercher « application de médias cloud », ou ouvrir
   le sélecteur photo > menu > paramètres). Une seule source cloud est
   active à la fois. Ne supprime pas Google Photos ni Nextcloud.
6. Appuyer sur « Tester le sélecteur de photos », puis essayer la même
   sélection depuis ChatGPT. Le bouton de test ne copie pas le fichier.
7. Actualiser le catalogue manuellement pour voir les nouveaux fichiers.
8. Pour retirer l'accès, utiliser le bouton dédié puis désactiver la
   source cloud dans Android. Ne touche à aucun fichier du serveur.

## ADB (facultatif, seulement si le fournisseur n'est pas proposé)
Le système Google maintient une liste d'applications éligibles. Sur le S21, l’activation ciblée par device_config override a été vérifiée. Après une mise à jour, resélectionner le fournisseur si nécessaire. Cet APK
personnel n'est pas agréé par Google : une configuration ADB de test est donc
généralement nécessaire. Sans root. Peut être bloquée ou réinitialisée par
Samsung / Google selon la version. Ne pas désactiver globalement DeviceConfig.

Après avoir associé ADB à ton téléphone, exécuter `adb shell sh` puis
coller les commandes du fichier `adb-enable.txt`. Elles ajoutent uniquement
le package H00K à la liste existante. Elles n'écrasent pas les autres sources.
Le fichier `adb-disable.txt` retire seulement ce package si nécessaire.
Vérifier ensuite le menu des médias cloud et, si nécessaire, rouvrir le
sélecteur de photos. Si l'écriture DeviceConfig échoue, arrêter le test.

## Périmètre
Version expérimentale, photos uniquement, pas de vidéos, albums virtuels par dossier,
indexation à la demande (15 000 photos / 50 000 entrées au maximum).
Date du fichier utilisée pour le classement lorsque la date de prise de vue
n'est pas disponible dans les métadonnées du fournisseur.
Images originales ouvertes uniquement à la sélection ou, lorsque Nextcloud
ne fournit pas de miniature, pour générer une miniature à la demande.
Pas de synchronisation complète, pas d'accès administrateur, pas d'accès
internet propre, aucune permission de stockage globale, aucune écriture
sur Nextcloud. Le descripteur transmis au système est en lecture seule.
La miniature temporaire est supprimée après ouverture du descripteur.
Des images peuvent être mises en cache par le client Nextcloud et Android.

Validation cloud : compilation Android 34, DEX, signature vérifiée, manifeste
vérifié. Pas d'émulateur ni téléphone connecté au cloud : l'intégration SAF,
l'éligibilité Android et l'ouverture depuis ChatGPT restent à valider sur S21.
Sources originales Java sans bibliothèque tierce. Clé de signature exclue.

## Correction 0.3
Le sélecteur Android attend une ArrayList<String> dans EXTRA_HONORED_ARGS. La v0.2 envoyait String[], ce qui fait rejeter les requêtes filtrées sur un album. Le code MediaProvider AOSP (PickerSyncController.validateCursor) confirme ce contrat. La v0.3 utilise putStringArrayList et renouvelle l’identifiant du catalogue de la version précédente pour permettre une nouvelle synchronisation. Les journaux H00KPhotos contiennent seulement des compteurs et des informations sur les filtres, aucun nom ni contenu de fichier.

## Auteur et licence
Projet créé par Mickael Morice (MikeTef), développé en collaboration avec Émilie H00K. Licence MIT : conserver la notice de copyright et la licence dans les copies ou parties substantielles. Projet indépendant de Nextcloud, Google et Samsung.
