import { initializeApp, getApps, applicationDefault } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { config } from "./config.js";

const app =
  getApps().length > 0
    ? getApps()[0]
    : initializeApp({
        credential: applicationDefault(),
        projectId: config.firebaseProjectId,
      });

export const adminAuth = getAuth(app);
// Always target the provisioned named Firestore database (never (default))
export const adminDb = getFirestore(app, config.firestoreDatabaseId);
