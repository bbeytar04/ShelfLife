/**
 * Import function triggers from their respective submodules:
 *
 * import {onCall} from "firebase-functions/v2/https";
 * import {onDocumentWritten} from "firebase-functions/v2/firestore";
 *
 * See a full list of supported triggers at https://firebase.google.com/docs/functions
 */

import {setGlobalOptions} from "firebase-functions";
import {onCall, HttpsError} from "firebase-functions/v2/https";
import {initializeApp} from "firebase-admin/app";
import {randomInt} from "node:crypto";
import {getFirestore} from "firebase-admin/firestore";
// import {onRequest} from "firebase-functions/https";
// import * as logger from "firebase-functions/logger";

// Start writing functions
// https://firebase.google.com/docs/functions/typescript

// For cost control, you can set the maximum number of containers that can be
// running at the same time. This helps mitigate the impact of unexpected
// traffic spikes by instead downgrading performance. This limit is a
// per-function limit. You can override the limit for each function using the
// `maxInstances` option in the function's options, e.g.
// `onRequest({ maxInstances: 5 }, (req, res) => { ... })`.
// NOTE: setGlobalOptions does not apply to functions using the v1 API. V1
// functions should each use functions.runWith({ maxInstances: 10 }) instead.
// In the v1 API, each function can only serve one request per container, so
// this will be the maximum concurrent request count.
setGlobalOptions({maxInstances: 10});
initializeApp();
const db = getFirestore();


const INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

/**
 * Generates a secure six-character household invitation code.
 * @return {string} The generated invitation code.
 */
function generateInviteCode(): string {
  let code = "";

  for (let i = 0; i < 6; i++) {
    const index = randomInt(INVITE_CODE_CHARS.length);
    code += INVITE_CODE_CHARS[index];
  }

  return code;
}


export const createHousehold = onCall(
  {maxInstances: 10},
  async (request) => {
    const uid = request.auth?.uid;

    if (!uid) {
      throw new HttpsError(
        "unauthenticated",
        "Ev oluşturmak için giriş yapmalısınız."
      );
    }


    const name = request.data?.name;

    if (typeof name !== "string" ||
    name.trim().length < 2 ||
    name.trim().length > 50) {
      throw new HttpsError(
        "invalid-argument",
        "Ev adı 2 ile 50 karakter arasında olmalıdır."
      );
    }


    const inviteCode = generateInviteCode();


    const householdRef = db.collection("households").doc();


    let savedInviteCode = "";

    for (let attempt = 0; attempt < 10; attempt++) {
      const code = attempt === 0 ?
        inviteCode : generateInviteCode();

      const codeRef = db.collection("householdInviteCodes").doc(code);

      const created = await db.runTransaction(async (transaction) => {
        const codeSnapshot = await transaction.get(codeRef);

        if (codeSnapshot.exists) {
          return false;
        }

        const householdData = {
          name: name.trim(),
          ownerId: uid,
          memberIds: [uid],
          inviteCode: code,
          createdAt: Date.now(),
        };

        transaction.create(codeRef, {
          householdId: householdRef.id,
        });

        transaction.create(householdRef, householdData);

        return true;
      });

      if (created) {
        savedInviteCode = code;
        break;
      }
    }

    if (!savedInviteCode) {
      throw new HttpsError(
        "resource-exhausted",
        "Davet kodu oluşturulamadı. Lütfen tekrar deneyin."
      );
    }


    return {
      message: "Ev başarıyla oluşturuldu.",
      householdId: householdRef.id,
      inviteCode: savedInviteCode,
    };
  }
);


// export const helloWorld = onRequest((request, response) => {
//   logger.info("Hello logs!", {structuredData: true});
//   response.send("Hello from Firebase!");
// });
