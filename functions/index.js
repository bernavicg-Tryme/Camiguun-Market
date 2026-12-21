const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

/**
 * Sends a push notification to the other person when a new chat message is created.
 * The app saves each phone's push token in users/{uid}.fcmToken.
 */
exports.onNewChatMessage = onDocumentCreated(
  "chats/{chatId}/messages/{messageId}",
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const msg = snap.data() || {};
    const chatId = event.params.chatId;
    const db = getFirestore();

    const chatSnap = await db.doc(`chats/${chatId}`).get();
    if (!chatSnap.exists) return;

    const chat = chatSnap.data() || {};
    const participants = Array.isArray(chat.participants) ? chat.participants : [];
    const recipientId = participants.find((id) => id !== msg.senderId);
    if (!recipientId) return;

    const recipientSnap = await db.doc(`users/${recipientId}`).get();
    if (!recipientSnap.exists) return;
    const token = recipientSnap.get("fcmToken");
    if (!token) return;

    const senderSnap = await db.doc(`users/${msg.senderId}`).get();
    const senderName =
      (senderSnap.exists && senderSnap.get("name")) || "Bag-ong mensahe";

    try {
      await getMessaging().send({
        token,
        // Data-only message. The app builds the notification, so a tap opens the chat room.
        data: {
          chatId: String(chatId),
          senderName: String(senderName),
          text: String(msg.text || "")
        },
        android: {
          priority: "high"
        }
      });
    } catch (err) {
      const code = err && err.code;
      if (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-argument"
      ) {
        // The phone no longer has the app or the token is bad. Remove it.
        await recipientSnap.ref.update({ fcmToken: FieldValue.delete() });
      } else {
        console.error("Failed to send chat notification", err);
      }
    }
  }
);
