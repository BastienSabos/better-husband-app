---
name: release
description: Prépare une version Play Store (numéro de version, notes, vérifications vie privée, tag déclenchant le workflow de release). À lancer uniquement à la demande explicite de l'utilisateur.
disable-model-invocation: true
argument-hint: "[version, ex. 0.2.0]"
---

# Préparer une release

Procédure complète : `docs/release.md` (Release GitHub avec APK signé, reprise du budget planner). Publier est
irréversible côté utilisateurs : le lancement du workflow attend la demande explicite de l'utilisateur.

## Vérifications

1. `main` à jour, CI verte sur le dernier commit.
2. Agent `privacy-guardian` sur le diff depuis le dernier tag (`git diff <dernier-tag>..main`).
3. Politique de confidentialité toujours exacte (sinon, le signaler).
4. `applicationId` inchangé une fois une version installée chez quelqu'un (une autre valeur = une autre appli).

## Préparer

1. Une PR `chore(release): <version>` qui incrémente `VERSION` (le `versionCode` en découle) et ajoute en tête de
   `CHANGELOG.md` la section `## <version> (AAAA-MM-JJ)`, en français simple, tirée des commits `feat:` et `fix:`.
2. Merge après revue.

## Publier

L'utilisateur lance **Actions → Release → Run workflow** depuis `main` (le proxy des sessions cloud refuse
l'API Actions). Le workflow tague `<version>` et crée la Release avec l'APK signé. Il faut que les secrets de
l'Environment `release` existent (`scripts/create-signing-key.sh`).
