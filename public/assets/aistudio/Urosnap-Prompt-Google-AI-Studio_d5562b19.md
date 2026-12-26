# Création d'une application de suivi mictionnel intelligent — Urosnap

## 1. Objectif du projet

Développe une application mobile Android moderne, intuitive et entièrement fonctionnelle, nommée **Urosnap**, destinée aux personnes souhaitant réaliser un suivi mictionnel et un suivi de leurs résidus post-mictionnels.

L'application doit intégrer l'intelligence artificielle Google Gemini pour automatiser la récupération et la transcription des données à partir de photographies.

L'application constitue un outil de suivi personnel et de partage d'informations avec les professionnels de santé. Elle ne doit pas établir de diagnostic médical.

## 2. Technologies

- Android natif.
- Kotlin.
- Jetpack Compose.
- Material Design 3.
- Architecture MVVM.
- Google Gemini multimodal pour l'analyse des photographies.
- CameraX pour la prise de photos.
- Room Database pour le stockage local.
- WorkManager pour les rappels.
- Génération de rapports PDF.
- Export CSV compatible avec Excel.
- Interface intégralement en français.
- Architecture permettant une future traduction multilingue.

## 3. Analyse intelligente des photographies

Créer une fonctionnalité permettant à l'utilisateur de photographier ou d'importer depuis sa galerie :

- Une fiche de suivi mictionnel.
- Un catalogue mictionnel manuscrit.
- Une poche de recueil urinaire graduée.
- Un récipient de mesure gradué.
- Un écran de bladder scanner.
- Un relevé de résidu post-mictionnel.
- Un document contenant plusieurs mesures.

Gemini doit identifier automatiquement les informations visibles :

- Date.
- Heure.
- Volume uriné en millilitres.
- Volume du résidu post-mictionnel en millilitres.
- Volume recueilli par sondage, le cas échéant.
- Quantité de boissons consommées.
- Observations manuscrites.
- Type de mesure.

Pour une photographie contenant plusieurs lignes, l'intelligence artificielle doit retranscrire l'ensemble des lignes dans un tableau structuré.

L'utilisateur doit pouvoir vérifier, modifier et valider les informations avant leur enregistrement.

Ne jamais inventer une valeur illisible ou manquante. Identifier clairement les données incertaines.

Pour une poche graduée, ne proposer une lecture du volume que si les graduations et le niveau du liquide sont suffisamment visibles. Demander systématiquement une confirmation manuelle.

Ne jamais confondre le volume uriné, le volume recueilli et le résidu post-mictionnel.

## 4. Catalogue mictionnel numérique

Créer un tableau interactif comprenant les colonnes suivantes :

- Date.
- Heure.
- Quantité de liquide consommée.
- Type de boisson.
- Volume uriné.
- Résidu post-mictionnel.
- Volume recueilli par sondage.
- Envie urgente d'uriner.
- Fuite urinaire.
- Douleur ou gêne.
- Observations personnelles.

Permettre :

- L'ajout manuel d'une mesure.
- L'ajout par photographie.
- La modification des données.
- La suppression.
- La recherche.
- Le filtrage par date.
- La détection des doublons.
- La consultation de l'historique.

Tous les champs non indispensables doivent être facultatifs.

## 5. Tableau de bord

Créer un écran d'accueil présentant :

- Nombre de mictions aujourd'hui.
- Nombre de mictions nocturnes.
- Volume total uriné.
- Volume moyen par miction.
- Volume de boissons consommées.
- Résidu post-mictionnel moyen mesuré.
- Résidu minimum et maximum mesurés.
- Heure de la dernière miction.
- Dernière mesure enregistrée.
- Nombre de fuites urinaires déclarées.

Distinguer clairement les valeurs manquantes des valeurs égales à zéro.

Ajouter un bouton central permettant de photographier rapidement une nouvelle mesure.

## 6. Graphiques et statistiques

Créer des graphiques interactifs permettant de visualiser :

- L'évolution des résidus post-mictionnels.
- L'évolution des volumes urinés.
- La fréquence des mictions.
- Les apports hydriques et les volumes urinés.
- La répartition des mictions diurnes et nocturnes.
- L'évolution des fuites urinaires.
- L'évolution des volumes recueillis par sondage.
- La comparaison entre plusieurs périodes.

Proposer les périodes suivantes :

- Aujourd'hui.
- 3 jours.
- 7 jours.
- 14 jours.
- 30 jours.
- 90 jours.
- 1 an.
- Période personnalisée.

Afficher les unités, les dates et le nombre de mesures utilisées pour chaque statistique.

## 7. Assistant Gemini

Intégrer un assistant conversationnel capable d'interroger les données enregistrées.

Exemples de questions :

- Quel est mon résidu post-mictionnel moyen cette semaine ?
- Combien de fois ai-je uriné cette nuit ?
- Comment mes mesures ont-elles évolué depuis un mois ?
- Quel jour ai-je enregistré le plus de mictions ?
- Peux-tu préparer un résumé pour mon prochain rendez-vous chez l'urologue ?

L'assistant doit se baser exclusivement sur les données enregistrées pour produire ses statistiques.

Il ne doit pas poser de diagnostic, prescrire de traitement ou recommander une modification de traitement.

## 8. Génération de rapports médicaux

Permettre la création de rapports PDF professionnels destinés aux urologues et autres professionnels de santé.

Le rapport doit contenir :

- Identité du patient, si renseignée.
- Période du suivi.
- Catalogue mictionnel complet.
- Statistiques détaillées.
- Graphiques.
- Moyennes, minimums et maximums.
- Observations du patient.
- Identification des données manquantes.
- Date de génération du rapport.

Permettre également l'export au format CSV et le partage du rapport à l'aide des fonctionnalités natives d'Android.

## 9. Rappels et notifications

Ajouter des rappels personnalisables pour :

- Enregistrer une miction.
- Saisir une mesure.
- Effectuer un sondage selon les horaires renseignés par l'utilisateur.
- Compléter son catalogue mictionnel.
- Préparer un rapport avant un rendez-vous médical.

Les rappels doivent pouvoir être désactivés et modifiés librement.

Aucun protocole médical ne doit être imposé automatiquement.

## 10. Design et expérience utilisateur

Créer une identité visuelle médicale, moderne et rassurante.

Palette de couleurs :

- Bleu principal : #2563EB.
- Turquoise : #0D9488.
- Arrière-plan clair : #F8FAFC.
- Texte : #1E293B.

Prévoir un mode sombre, une taille de texte adaptable et une interface accessible aux personnes âgées.

Créer une barre de navigation inférieure avec cinq entrées :

- Accueil.
- Catalogue.
- Scanner.
- Statistiques.
- Profil.

## 11. Confidentialité et sécurité

Les informations enregistrées constituent des données sensibles de santé.

Prévoir :

- Stockage local sécurisé.
- Chiffrement des données sensibles.
- Verrouillage par empreinte digitale ou code PIN.
- Consentement explicite avant transmission d'une photographie à Gemini.
- Suppression des métadonnées inutiles des photographies.
- Possibilité de ne pas conserver les photographies après analyse.
- Export et suppression complète des données personnelles.
- Politique de confidentialité.
- Absence de transmission des données de santé aux services publicitaires.
- Protection des identifiants API.
- Possibilité d'utiliser les fonctionnalités manuelles sans intelligence artificielle.

Concevoir l'architecture en tenant compte des exigences du RGPD.

## 12. Fonctionnement hors connexion

L'application doit permettre, même sans Internet :

- L'ajout manuel des mesures.
- La consultation du catalogue.
- La visualisation des statistiques.
- La génération de rapports PDF.
- La consultation de l'historique.

Seules les fonctionnalités nécessitant Gemini peuvent dépendre d'une connexion Internet.

## 13. Livrables attendus

Génère une véritable application fonctionnelle et non une simple maquette.

Fournis :

- L'intégralité du code source.
- L'arborescence du projet.
- Les écrans Android.
- Les composants graphiques.
- La base de données.
- Les services d'analyse Gemini.
- Le système de notifications.
- La génération PDF.
- Les tests unitaires.
- La gestion des erreurs.
- Les instructions de compilation.
- Les instructions de configuration de Gemini.
- Les instructions de préparation d'une publication sur Google Play Store.

Ne laisse aucun bouton sans fonctionnalité. Ne remplace pas les fonctionnalités réelles par des simulations non signalées.
