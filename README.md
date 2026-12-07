# Eco Survie (mod Fabric 1.21.11)

Economie simple pour une survie entre amis. **100 % cote serveur** : seul l'hote installe le mod,
tes amis n'ont RIEN a installer (les menus sont de simples coffres vanilla).

## Installation
1. Sur le serveur Fabric 1.21.11, mets dans `mods/` : **Fabric API** + `ecosurvie-1.0.0.jar`.
2. Lance le serveur : les fichiers sont crees dans `config/ecosurvie/`.

## Commandes
| Commande | Effet |
|---|---|
| `/balance [joueur]` (`/bal`, `/money`) | Voir un solde |
| `/pay <joueur> <montant>` | Payer un joueur (meme hors-ligne) |
| `/baltop` | Top 10 des plus riches |
| `/eco give\|take\|set <joueur> <montant>` | Admin (OP) |
| `/sell` | Menu de depot : ferme-le et tout est vendu, le reste t'est rendu |
| `/sell hand` / `/sell all` | Vendre l'item en main / tout l'inventaire (hors hotbar par defaut) |
| `/worth` | Valeur de l'item en main |
| `/shop` | Boutique (Blocs, Nourriture, PvP, Outils & Ressources, Agriculture, Redstone, Misc). Clic gauche x1, clic droit x16, shift+clic x64 |
| `/shop reload` | Recharge shop.json et sellprices.json (OP) |
| `/ah` | Hotel des ventes (tri, pagination) |
| `/ah sell <prix> [quantite]` | Mettre l'item en main en vente |
| `/ah mylistings` / `/ah expired` / `/ah search <mot>` | Mes annonces / recuperer les expires / chercher |
| `/daily` | Recompense quotidienne avec serie (100$ + 25$ par jour, max 7 jours) |
| `/bounty <joueur> <montant>` / `/bounty list` | Primes entre potes |
| `/transactions` | Tes 10 dernieres operations |

Les mobs hostiles rapportent aussi de l'argent (message `+5$` dans la barre d'action).
Les items enchantes, renommes, abimes ou avec lore ne sont jamais vendables au serveur (securite) :
utilise `/ah` pour eux. Dans l'/ah, les items sont conserves a l'identique (enchantements, nom, contenu des shulkers...).

## Fichiers (config/ecosurvie/)
- `config.json` : argent de depart, symbole, limites de l'/ah (`ahMaxListings`, `ahDurationHours`, `ahMaxPrice`),
  `sellAllSkipHotbar`, parametres du /daily, et `mobRewards` (nom du mob -> argent).
- `shop.json` : categories (`id`, `name`, `icon`, `color`) et articles (`{"id": "minecraft:stone", "price": 8}`).
  Un identifiant inconnu est ignore avec un avertissement dans la console (pas de crash).
- `sellprices.json` : prix de vente (`"minecraft:stone": 3.2`). Generes a ~40 % du prix d'achat.
  Si tu ajoutes un article dans shop.json, ajoute aussi son prix de vente ici pour qu'il soit vendable.
- `economy.json`, `auction.json`, `extras.json` : donnees (ne pas modifier serveur allume).
  Sauvegarde automatique toutes les 5 min et a l'arret. Un fichier corrompu est mis de cote
  (`.corrompu-...`) et recree.
- Journal des transactions : `logs/ecosurvie-transactions.log`.

Apres une modification des fichiers, tape `/shop reload` (shop + prix) ou redemarre le serveur.

## Compiler
`./gradlew build` -> le jar est dans `build/libs/` (prendre celui **sans** `-sources`).
Un workflow GitHub Actions (`.github/workflows/build.yml`) le fait automatiquement a chaque push.
