# Confidentialité — Local Call Blocker

**Principe fondateur : rien ne quitte le téléphone.** Local Call Blocker n'a **aucune
permission réseau** (`INTERNET` est absente du manifest) et ne contient ni
analytics, ni crash reporting tiers, ni Firebase. L'app est auditable comme
totalement hors-ligne — un test de build (`NoInternetPermissionTest`) fait
échouer la compilation si `INTERNET` apparaît dans le manifest fusionné.

## Données stockées (localement uniquement)

| Donnée | Emplacement | Contenu |
|---|---|---|
| Règles, profils, plannings | Room `localcallblocker.db` | tes filtres |
| Journal des blocages | Room `localcallblocker.db` (table `block_events`) | horodatage, numéro normalisé + brut, verdict, règle déclenchée, durée d'éval, profil |
| Quarantaine SMS | Room `localcallblocker_sms.db` | SMS rejetés (jamais l'inbox système, jamais supprimés en silence) |
| Réglages | DataStore `settings` | niveau de filtrage, rétention, override, etc. |

Aucune de ces données n'est transmise où que ce soit. L'import/export passe par
le **sélecteur de fichiers du système** (SAF) : c'est toi qui choisis le fichier,
aucun chemin n'est codé en dur, aucun envoi automatique.

## Rétention

Le journal a une rétention configurable (30 / 90 jours / illimité), purgée par un
`WorkManager`. Les événements `REJECT` ne sont **pas** supprimés en silence : ils
restent consultables pour repérer un blocage abusif (`setSkipCallLog(false)` par
défaut côté journal système).

## Permissions et pourquoi

- **READ_CONTACTS** — liste blanche du répertoire (numéros préchargés en mémoire
  pour l'évaluation ; jamais exfiltrés).
- **Rôle CALL_SCREENING** — filtrer l'appel avant la sonnerie.
- **POST_NOTIFICATIONS** — te prévenir d'une perte de rôle ou d'une règle
  désactivée automatiquement.
- **RECEIVE_BOOT_COMPLETED / (USE|SCHEDULE)_EXACT_ALARM** — bascule de profil
  (mode nuit) à l'heure, reprogrammée au redémarrage.
- **REQUEST_IGNORE_BATTERY_OPTIMIZATIONS** — éviter que le système tue l'app.

### Permissions SMS

Les permissions SMS (`RECEIVE_SMS`, `RECEIVE_MMS`, `RECEIVE_WAP_PUSH`,
`READ_SMS`, `SEND_SMS`) sont **déclarées** dans le manifest car Android n'autorise
la suppression d'un SMS qu'à l'**application SMS par défaut**. Cependant :

- les composants SMS sont livrés **`android:enabled="false"`** ;
- tant que le module SMS est **désactivé** (cas par défaut), l'app **ne demande
  jamais** le rôle SMS ni ces permissions, et ne se comporte pas comme une app
  SMS ;
- activer le module (Réglages) active les composants et déclenche la demande de
  rôle — c'est **le fait de détenir le rôle** qui accorde les permissions SMS.

## Effacement complet

- Réglages ▸ « Effacer le journal » et ▸ « Tout effacer » (quarantaine SMS).
- Désactiver le module SMS retire le rôle SMS (redéfinis une autre app par
  défaut) et remet les composants SMS hors service.
- Effacement total : désinstaller l'application supprime toutes les bases Room et
  le DataStore. Aucune copie n'existe ailleurs, puisque rien n'est jamais envoyé.
