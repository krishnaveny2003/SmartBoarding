const DB_NAME = "boarding_house_db";
const database = db.getSiblingDB(DB_NAME);

if (!database.getCollectionNames().includes("owners")) {
  throw new Error(`Missing ${DB_NAME}.owners; initialize the database first.`);
}

const ownerSchema = {
  $jsonSchema: {
    bsonType: "object",
    required: ["userId", "nicNumber", "verificationStatus", "createdAt"],
    properties: {
      _id: { bsonType: "objectId" },
      userId: { bsonType: "objectId" },
      propertyId: { bsonType: ["objectId", "null"] },
      nicNumber: { bsonType: "string" },
      address: { bsonType: ["string", "null"] },
      registrationPropertyName: { bsonType: ["string", "null"] },
      registrationPropertyType: { bsonType: ["string", "null"] },
      registrationPropertyGender: { bsonType: ["string", "null"] },
      registrationPropertyAddress: { bsonType: ["string", "null"] },
      registrationPropertyLatitude: { bsonType: ["double", "null"] },
      registrationPropertyLongitude: { bsonType: ["double", "null"] },
      verificationStatus: {
        bsonType: "string",
        enum: ["PENDING", "APPROVED", "REJECTED"],
      },
      verifiedBy: { bsonType: ["objectId", "null"] },
      verifiedAt: { bsonType: ["date", "null"] },
      createdAt: { bsonType: "date" },
      updatedAt: { bsonType: ["date", "null"] },
    },
  },
};

database.runCommand({
  collMod: "owners",
  validator: ownerSchema,
  validationLevel: "strict",
  validationAction: "warn",
});

print(`Updated owner registration property schema for "${DB_NAME}.owners".`);
