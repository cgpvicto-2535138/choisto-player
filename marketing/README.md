# Assets marketing — Choisto Player

Logo « en anneau » (mark C + play entouré du double anneau dégradé rose→cyan, sur fond
transparent). Réservé aux emplacements **sans masque** : fiche Play Store, captures, visuels
promo, écran « À propos » dans l'app.

| Fichier | Taille | Usage |
|---|---|---|
| `logo-ring-1024.png` | 1024×1024, transparent | Master haute résolution |
| `logo-ring-512.png` | 512×512, transparent | Icône hi-res fiche Play Store |

La version 512 in-app vit dans `app/src/main/res/drawable-nodpi/logo_ring.png` (section
« À propos » des réglages).

## ⚠️ Icône de la fiche Play Store
Le Play Store applique son propre masque arrondi (squircle) à l'icône hi-res et le fond
transparent peut s'afficher en transparent dans ce masque. Si le rendu ne convient pas,
fournir une variante 512 **opaque** (logo posé sur un fond plein). L'icône du **launcher**,
elle, reste le mark épuré (cf. `res/mipmap-*`), pas ce logo en anneau.
