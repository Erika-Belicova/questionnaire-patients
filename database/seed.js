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

const MARTIN_ID = ObjectId("670000000000000000000001");
const BERNARD_ID = ObjectId("670000000000000000000002");
const PETIT_ID = ObjectId("670000000000000000000003");
const DURAND_ID = ObjectId("670000000000000000000004");
const MOREAU_ID = ObjectId("670000000000000000000005");
const LEROY_ID = ObjectId("670000000000000000000006");
const ROUX_ID = ObjectId("670000000000000000000007");
const MARCHAND_ID = ObjectId("670000000000000000000008");
const FOURNIER_ID = ObjectId("670000000000000000000009");
const GIRARD_ID = ObjectId("670000000000000000000010");
const LAMBERT_ID = ObjectId("670000000000000000000011");
const MARTINEZ_ID = ObjectId("670000000000000000000012");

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
// Patients fictifs
// ---------------------------------------------------------------------------

function patient(_id, firstName, lastName, service, establishmentId) {
  // Date fixe, antérieure à toutes les participations
  const createdAt = new Date("2026-01-05T08:00:00Z");
  return {
    _id,
    firstName,
    lastName,
    service,
    establishmentId,
    createdAt,
    updatedAt: createdAt,
  };
}

db.patients.insertMany([
  patient(MARTIN_ID, "Camille", "Martin", "Cardiologie", TOULOUSE_ID),
  patient(BERNARD_ID, "Louis", "Bernard", "Chirurgie", TOULOUSE_ID),
  patient(PETIT_ID, "Inès", "Petit", "Maternité", TOULOUSE_ID),
  patient(DURAND_ID, "Hugo", "Durand", "Cardiologie", MONTAUBAN_ID),
  patient(MOREAU_ID, "Sarah", "Moreau", "Pneumologie", MONTAUBAN_ID), // aucune participation
  patient(LEROY_ID, "Nathan", "Leroy", "Chirurgie", TOULOUSE_ID),
  patient(ROUX_ID, "Emma", "Roux", "Pneumologie", TOULOUSE_ID),
  patient(MARCHAND_ID, "Julien", "Marchand", "Cardiologie", TOULOUSE_ID),
  patient(FOURNIER_ID, "Chloé", "Fournier", "Maternité", MONTAUBAN_ID),
  patient(GIRARD_ID, "Thomas", "Girard", "Chirurgie", MONTAUBAN_ID),
  patient(LAMBERT_ID, "Manon", "Lambert", "Cardiologie", MONTAUBAN_ID),
  patient(MARTINEZ_ID, "Lucas", "Martinez", "Pneumologie", TOULOUSE_ID), // aucune participation
]);

// ---------------------------------------------------------------------------
// Participations fictives (réponses imbriquées)
// ---------------------------------------------------------------------------

function participation(patientId, date, rating, clearInformation, comment) {
  const answers = [
    { questionCode: "Q1", value: rating },
    { questionCode: "Q2", value: clearInformation },
  ];
  // Q3 est facultative : sans commentaire, aucune réponse n'est enregistrée
  if (comment) {
    answers.push({ questionCode: "Q3", value: comment });
  }
  const submittedAt = new Date(date);
  return {
    patientId,
    questionnaireId: QUESTIONNAIRE_ID,
    submittedAt,
    updatedAt: submittedAt,
    answers,
  };
}

db.participations.insertMany([
  // Un patient peut avoir plusieurs participations : une par séjour
  participation(MARTIN_ID, "2026-03-15T10:30:00Z", 4, "Oui", "Personnel très accueillant."),
  participation(MARTIN_ID, "2026-08-09T14:00:00Z", 3, "Partiellement"),
  participation(BERNARD_ID, "2026-09-02T09:15:00Z", 5, "Oui"),
  participation(PETIT_ID, "2026-10-11T16:45:00Z", 2, "Non", "Explications trop rapides à la sortie."),
  participation(DURAND_ID, "2026-11-04T11:00:00Z", 4, "Oui", "Séjour bien organisé."),
  participation(LEROY_ID, "2026-04-22T09:30:00Z", 1, "Non", "Attente très longue à l'accueil."),
  participation(ROUX_ID, "2026-05-18T15:10:00Z", 5, "Oui"),
  participation(MARCHAND_ID, "2026-06-07T10:00:00Z", 3, "Partiellement", "Quelques précisions manquaient sur le traitement."),
  participation(FOURNIER_ID, "2026-07-23T13:20:00Z", 5, "Oui", "Équipe très attentive."),
  participation(GIRARD_ID, "2026-10-29T08:45:00Z", 2, "Partiellement"),
  participation(LAMBERT_ID, "2026-11-19T17:05:00Z", 4, "Oui"),
]);

// ---------------------------------------------------------------------------
// Récapitulatif
// ---------------------------------------------------------------------------

["establishments", "questionnaires", "patients", "participations"].forEach((name) => {
  print(`${name}: ${db.getCollection(name).countDocuments()} document(s)`);
});