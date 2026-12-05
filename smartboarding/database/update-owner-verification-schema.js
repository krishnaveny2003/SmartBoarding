const DB_NAME = "boarding_house_db";
const database = db.getSiblingDB(DB_NAME);

if (!database.getCollectionNames().includes("verification_requests")) {
  throw new Error(`Missing ${DB_NAME}.verification_requests; initialize the database first.`);
}

const verificationSchema = {
  $jsonSchema: {
    bsonType: "object",
    required: [
      "ownerId",
      "electricityBillNumber",
      "electricityBillImageUrl",
      "submittedAddress",
      "status",
      "submittedAt",
    ],
    properties: {
      _id: { bsonType: "objectId" },
      _class: { bsonType: "string" },
      __v: { bsonType: "number" },
      ownerId: { bsonType: "objectId" },
      propertyId: { bsonType: "objectId" },
      electricityBillNumber: { bsonType: "string" },
      electricityBillImageUrl: { bsonType: "string" },
      nicImageUrl: { bsonType: "string" },
      houseDeedImageUrl: { bsonType: "string" },
      submittedAddress: { bsonType: "string" },
      status: {
        bsonType: "string",
        enum: ["PENDING", "APPROVED", "CORRECTION_REQUESTED", "REJECTED"],
      },
      adminRemarks: { bsonType: "string" },
      reviewedBy: { bsonType: "objectId" },
      submittedAt: { bsonType: "date" },
      reviewedAt: { bsonType: "date" },
      city: { bsonType: "string" },
      houseDeedUrl: { bsonType: "string" },
      reviewerName: { bsonType: "string" },
    },
    additionalProperties: false,
  },
};

database.runCommand({
  collMod: "verification_requests",
  validator: verificationSchema,
  validationLevel: "strict",
  validationAction: "error",
});
database.verification_requests.createIndex(
  { ownerId: 1, submittedAt: -1 },
  { name: "owner_submission_desc" }
);

print(`Updated owner-level verification schema for "${DB_NAME}.verification_requests".`);
