/*
 * Script d'initialisation (seed) de l'API « Questionnaire patients ».
 *
 * Exécuté automatiquement par l'image Docker de MongoDB au premier lancement,
 * uniquement si son répertoire de données est vide. Voir le README pour réinitialiser les données.
 */

// ---------------------------------------------------------------------------
// Identifiants fixes, pour que les exemples Postman restent valides après une réinitialisation
// ---------------------------------------------------------------------------

const TOULOUSE_ID = ObjectId("650000000000000000000001");
const MONTAUBAN_ID = ObjectId("650000000000000000000002");

const QUESTIONNAIRE_ID = ObjectId("660000000000000000000001");

// ---------------------------------------------------------------------------
// Collections
// ---------------------------------------------------------------------------

db.createCollection("establishments");
db.createCollection("questionnaires");
db.createCollection("patients");
db.createCollection("participations");

// ---------------------------------------------------------------------------
// Index (1 = croissant, -1 = décroissant)
// ---------------------------------------------------------------------------

// Le nom d'un établissement doit être unique
db.establishments.createIndex({ name: 1 }, { unique: true });

// GET /patients : filtre par établissement
db.patients.createIndex({ establishmentId: 1 });

// GET /patients : filtre par service
db.patients.createIndex({ service: 1 });

// GET /patients : tri par nom
// (aide limitée pour un filtre « contient » sur le nom)
db.patients.createIndex({ lastName: 1, firstName: 1 });

// GET /patients/{id}/reponses (les plus récentes en premier)
// et vérification des participations avant DELETE /patients/{id}
db.participations.createIndex({ patientId: 1, submittedAt: -1 });

// ---------------------------------------------------------------------------
// Établissements
// ---------------------------------------------------------------------------

db.establishments.insertMany([
  { _id: TOULOUSE_ID, name: "Clinique des Tilleuls", city: "Toulouse" },
  { _id: MONTAUBAN_ID, name: "Hôpital des Deux Rives", city: "Montauban" },
]);

// ---------------------------------------------------------------------------
// Questionnaire (questions imbriquées)
// ---------------------------------------------------------------------------

db.questionnaires.insertOne({
  _id: QUESTIONNAIRE_ID,
  title: "Sortie d'hospitalisation",
  version: 1,
  questions: [
    {
      code: "Q1",
      label: "Comment évaluez-vous la qualité de l’accueil dans le service ?",
      type: "INTEGER",
      required: true,
      min: 1,
      max: 5,
    },
    {
      code: "Q2",
      label: "Avez-vous reçu des informations claires sur votre traitement de sortie ?",
      type: "SINGLE_CHOICE",
      required: true,
      options: ["Oui", "Non", "Partiellement"],
    },
    {
      code: "Q3",
      label: "Avez-vous des remarques ou des suggestions ?",
      type: "TEXT",
      required: false,
      maxLength: 500,
    },
  ],
});

// ---------------------------------------------------------------------------
// Récapitulatif
// ---------------------------------------------------------------------------

["establishments", "questionnaires", "patients", "participations"].forEach((name) => {
  print(`${name}: ${db.getCollection(name).countDocuments()} document(s)`);
});