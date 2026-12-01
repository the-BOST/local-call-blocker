# Tester Local Call Blocker

## Tests automatisés

```bash
export ANDROID_HOME="$HOME/android-sdk"   # adapter

# Moteur de règles (JVM pur, sans émulateur) — le cœur critique
./gradlew :core:rules:test

# Toute la suite
./gradlew :core:model:test :core:rules:test \
          :core:data:testDebugUnitTest \
          :feature:calls:testDebugUnitTest \
          :feature:sms:testDebugUnitTest \
          :app:testDebugUnitTest
```

Couverts notamment : priorité et premier-match-gagnant, chaque `MatchType`,
numéro masqué / court / international, regex invalide et catastrophique (watchdog),
snapshot vide, **500 règles / 100 regex sous 5 ms**, fallback ALLOW,
normalisation FR + internationale, round-trip import/export JSON/CSV + fichiers
malformés, mapping des verdicts en `CallResponse`, chevauchement de minuit et
passage à l'heure d'été (DST).

## Tester sur émulateur sans se faire spammer

Lancer un émulateur API 29+ (Google APIs), installer le debug, puis :

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Onboarding : accorder le rôle de filtrage quand l'app le propose.
# Vérifier que Local Call Blocker détient bien le rôle :
adb shell cmd role get-role-holders android.app.role.CALL_SCREENING
# → doit afficher com.localcallblocker.debug

# Simuler un appel entrant depuis un numéro de démarchage ARCEP (bloqué par le seed) :
adb emu gsm call +33162000000
# → aucun son : l'appel est rejeté avant la sonnerie. Vérifier le Journal.

# Un numéro inconnu quelconque (défaut Équilibré = SILENCE) :
adb emu gsm call +33612345678
# → passe mais sans sonnerie/vibration.

# Terminer un appel simulé :
adb emu gsm cancel +33162000000
```

### SMS (si le module est activé et l'app définie par défaut)

```bash
# Vérifier l'app SMS par défaut :
adb shell settings get secure sms_default_application

# Envoyer un SMS simulé :
adb emu sms send +33162000000 "Offre exceptionnelle, gagnez un iPhone !"
# → un REJECT part en quarantaine (Réglages ▸ Quarantaine SMS),
#   un ALLOW/SILENCE atteint le provider inbox.
```

## Lire les logs

```bash
# Filtrer sur le process de l'app :
adb logcat --pid=$(adb shell pidof -s com.localcallblocker.debug)

# Le rôle a-t-il été perdu après une MAJ système ?
adb shell cmd role get-role-holders android.app.role.CALL_SCREENING
# et vérifier « Dernier appel screené » dans l'écran Diagnostic.
```

## Vérifier l'absence de réseau

```bash
# La permission INTERNET ne doit jamais apparaître :
adb shell dumpsys package com.localcallblocker.debug | grep -i "android.permission.INTERNET"
# → aucune ligne "requested"/"granted". Un test unitaire
#   (NoInternetPermissionTest) échoue au build si elle apparaît.
```
