const DB_NAME = "boarding_house_db";
const database = db.getSiblingDB(DB_NAME);

const userSchema = {
  $jsonSchema: {
    bsonType: "object",
    required: [
      "fullName",
      "email",
      "password",
      "phone",
      "role",
      "status",
      "emailVerified",
      "createdAt",
    ],
    properties: {
      _id: { bsonType: "objectId" },
      _class: { bsonType: "string" },
      __v: { bsonType: "number" },
      fullName: { bsonType: "string" },
      email: { bsonType: "string", pattern: "^\\S+@\\S+\\.\\S+$" },
      password: { bsonType: "string" },
      phone: { bsonType: "string" },
      role: { bsonType: "string", enum: ["ADMIN", "OWNER", "STUDENT"] },
      gender: { bsonType: ["string", "null"], enum: ["MALE", "FEMALE", null] },
      username: { bsonType: ["string", "null"] },
      dateOfBirth: { bsonType: ["date", "null"] },
      studentId: { bsonType: ["string", "null"] },
      universityName: { bsonType: ["string", "null"] },
      faculty: { bsonType: ["string", "null"] },
      degreeProgram: { bsonType: ["string", "null"] },
      academicYear: { bsonType: ["string", "null"] },
      semester: { bsonType: ["string", "null"] },
      district: { bsonType: ["string", "null"] },
      city: { bsonType: ["string", "null"] },
      currentAddress: { bsonType: ["string", "null"] },
      emergencyContactName: { bsonType: ["string", "null"] },
      emergencyContactPhone: { bsonType: ["string", "null"] },
      profileImageUrl: { bsonType: ["string", "null"] },
      status: {
        bsonType: "string",
        enum: ["ACTIVE", "INACTIVE", "SUSPENDED", "PENDING_VERIFICATION", "PENDING_PAYMENT"],
      },
      emailVerified: { bsonType: "bool" },
      emailVerifiedAt: { bsonType: ["date", "null"] },
      paymentStatus: {
        bsonType: ["string", "null"],
        enum: ["PENDING", "PAID", "FAILED", "CANCELLED", "REFUNDED", null],
      },
      paymentHistory: { bsonType: "array", items: { bsonType: "string" } },
      subscriptionExpiresAt: { bsonType: ["date", "null"] },
      createdAt: { bsonType: "date" },
      updatedAt: { bsonType: ["date", "null"] },
    },
    additionalProperties: false,
  },
};

const exists = database.getCollectionNames().includes("users");
if (exists) {
  database.runCommand({
    collMod: "users",
    validator: userSchema,
    validationLevel: "moderate",
    validationAction: "warn",
  });
} else {
  database.createCollection("users", {
    validator: userSchema,
    validationLevel: "strict",
    validationAction: "error",
  });
}

database.users.updateMany(
  { status: "BLOCKED", emailVerified: { $exists: false } },
  { $set: { status: "SUSPENDED", emailVerified: true } }
);
database.users.updateMany(
  { status: "PENDING", emailVerified: { $exists: false } },
  { $set: { status: "PENDING_VERIFICATION", emailVerified: false } }
);
database.users.updateMany(
  { status: "ACTIVE", emailVerified: { $exists: false } },
  { $set: { emailVerified: true } }
);
database.users.updateMany(
  { emailVerified: { $exists: false } },
  [{ $set: { emailVerified: { $ne: ["$status", "PENDING_VERIFICATION"] } } }]
);

database.runCommand({
  collMod: "users",
  validator: userSchema,
  validationLevel: "strict",
  validationAction: "error",
});
database.users.createIndex({ email: 1 }, { unique: true, name: "uq_users_email" });
database.users.createIndex({ role: 1, status: 1 });

print(`Updated authentication schema for "${DB_NAME}.users".`);
