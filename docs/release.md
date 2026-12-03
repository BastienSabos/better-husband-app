# Publier une version

Repris du budget planner (socle commun). Pour l'instant, une version est une **Release GitHub avec un APK signé**,
à installer à la main sur les téléphones d'essai. Le Play Store viendra quand le compte Play Console, le nom
définitif et l'`applicationId` seront prêts (voir `docs/play-store.md`).

## Une seule fois : la clé de signature

Android n'installe une mise à jour par-dessus l'ancienne version que si les deux sont signées par la même clé. Elle
se crée **une seule fois**, sur ta machine, et se garde précieusement (gestionnaire de mots de passe, deux copies) :

```bash
scripts/create-signing-key.sh          # écrit ~/appli-couple-signature/appli-couple.jks
```

Le script écrit la clé et un fichier des quatre secrets (rien de secret n'est affiché à l'écran). Sur GitHub :

1. **Settings → Environments → New environment**, nommé `release` ; **Deployment branches : Selected branches →
   `main`** seulement.
2. Dans cet environnement, **Environment secrets** : `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
   `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Pas dans les secrets du dépôt : seul le job de publication, lancé
   depuis `main`, y accède.
3. Supprimer ensuite `secrets-github.txt` et `keystore.base64` du disque.

Cette même clé pourra servir de clé d'upload au Play Store.

## À chaque version

1. Une PR incrémente `VERSION` (semver : correctif → dernier chiffre, fonctionnalité → chiffre du milieu) et ajoute
   en tête de `CHANGELOG.md` sa section `## X.Y.Z (AAAA-MM-JJ)`, une ligne `- ` par changement, en français simple.
2. Une fois la PR fusionnée et la CI de `main` verte : **Actions → Release → Run workflow** (branche `main`).
3. Le workflow pose le tag `X.Y.Z` et crée la Release (marquée pré-version tant qu'on est en `0.x`) avec l'APK et
   la table R8. Relancer est sans risque : une version déjà taguée n'est pas republiée.
