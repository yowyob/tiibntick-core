# Registre des traitements de données personnelles (D-376, loi 2024/017)

Rédigé le 2026-12-30 pour le délégué à la protection des données (DPO). Il décrit ce que **le Core** traite. Les données
du compte (nom, e-mail, téléphone, mot de passe) sont conservées par le **Kernel Yowyob**, hors de ce dépôt. Les durées sont
celles décidées en D-359 ; leur application automatique (purges) est suivie dans le journal de correction de l'audit.

| Traitement | Finalité | Données | Base | Qui y accède | Durée prévue (D-359) | Où |
|---|---|---|---|---|---|---|
| Registre des personnes | état du compte, sanctions, vérification d'identité, conditions acceptées | identifiant, état, version des conditions, historique des décisions | exécution du contrat, obligation légale | la personne (sa vue), l'administrateur (`user:read`) | tant que le compte existe ; journal des décisions 5 ans | `tnt_actor.tnt_user`, `tnt_user_history` |
| Vérification d'identité (KYC) | confirmer l'identité des livreurs et clients | pièces d'identité (fichiers), type, décision | obligation légale, consentement | agent KYC (`kyc:validate`), **chaque lecture est journalisée** (`READ_KYC_SUBMISSIONS`) | actif puis 5 ans après la clôture | `tnt_actor.tnt_actor_kyc_submission` + fichiers Kernel |
| Livraison et suivi | exécuter la livraison | adresses de retrait et de remise, nom et téléphone du destinataire, position du livreur | exécution du contrat | expéditeur, livreur, destinataire (selon rôle), personnel | selon la nature (voir preuves) | `tnt_deliveries` |
| Preuves de livraison | établir la remise du colis | photo, signature, empreintes, position | intérêt légitime, litige | parties de la livraison, personnel litiges ; **lecture du personnel journalisée** (`READ_DELIVERY_PROOF`) | 7 ans | `tnt_delivery_proofs`, fichiers |
| Liens de fichiers de preuve | afficher une pièce | lien signé temporaire | idem | personnel litiges ; **journalisé** (`READ_EVIDENCE_LINK`) | durée de vie du lien (15 minutes au plus) | Kernel (fichiers) |
| Facturation et règlements | facturer, comptabiliser, payer | identifiants des parties, montants, pays, numéro de facture | obligation légale comptable | comptabilité, administrateur (`report:export`) | 10 ans (factures et pièces comptables) | `tnt_invoices`, `tnt_credit_notes`, `billing.wallet_*` |
| Messages au support | joindre le support, même sanctionné | texte libre | exécution du contrat | administrateur | jusqu'à l'effacement | `tnt_actor.tnt_user_support_message` |
| Langue et appareils | afficher dans la bonne langue, synchroniser hors ligne | langue, identifiant d'appareil | intérêt légitime | la personne | jusqu'à l'effacement | `i18n.user_language_preference`, `agency_sync.device_registrations` |
| Journal d'administration | rendre des comptes sur les actes sensibles | acteur, action, objet, motif | intérêt légitime, obligation de contrôle | administrateur de la plateforme (`audit-admin:read`) | 5 ans, **immuable** (déclencheur de base de données) | `tnt_admin_actions` |
| Demandes de droits | exercer les droits d'accès et d'effacement | identifiant, type, décision, motif | obligation légale | administrateur | 5 ans après la décision | `tnt_actor.tnt_data_subject_requests` |

## Droits des personnes

- Accès / portabilité : `POST /api/v1/users/me/data-requests {kind: EXPORT}`, décision de l'administrateur sous 30 jours.
- Effacement : même route avec `ERASURE`. Le Core supprime les messages au support, la langue et les appareils, et marque les
  fichiers pour retrait ; il **garde** le journal des décisions, les écritures comptables et le journal d'administration (obligations
  de conservation). L'effacement du compte lui-même relève du Kernel.
- Une demande en retard (plus de 30 jours) est signalée dans l'écran de l'administration et dans les indicateurs.

## Lectures sensibles du personnel

Journalisées dans le journal d'administration (immuable, consultable via `GET /api/v1/admin/audit?action=…`) : `READ_KYC_SUBMISSIONS`,
`READ_DELIVERY_PROOF`, `READ_EVIDENCE_LINK`. **Pas encore couverts** : la lecture du téléphone d'un destinataire par le personnel dans le détail
d'une livraison, la lecture des profils métier (Go, Agency, Point relais) ; à ajouter avec leur écran d'administration.

## Points à confirmer par le DPO

Les durées de D-359 (factures 10 ans, preuves 7 ans, KYC 5 ans, journal 5 ans) sont celles choisies par le mainteneur, à valider
juridiquement ; les bases légales ci-dessus sont une proposition de rédaction, pas un avis juridique.
