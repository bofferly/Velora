"use strict";

const crypto = require("crypto");
const express = require("express");
const admin = require("firebase-admin");
const { onRequest } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { AccessToken } = require("livekit-server-sdk");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { registerEconomyRoutes, computeServerLevel, writeImmutableLedger } = require("./economy");
const { registerBusinessRoutes } = require("./business");
const { registerSuperAdminRoutes } = require("./superAdmin");

admin.initializeApp();

const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-velora-992f40f2-1fcd-4995-8793-f36b8b780b1a";
const LIVEKIT_URL = process.env.LIVEKIT_URL || "";
const LIVEKIT_API_KEY = process.env.LIVEKIT_API_KEY || "";
const LIVEKIT_API_SECRET = process.env.LIVEKIT_API_SECRET || "";

const db = getFirestore(DATABASE_ID);
const app = express();
app.use(express.json({ limit: "64kb" }));

async function verifyAuth(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Missing Firebase ID bearer token." });
  }
  try {
    const idToken = header.slice("Bearer ".length).trim();
    req.user = await admin.auth().verifyIdToken(idToken);
    return next();
  } catch (err) {
    return res.status(401).json({ error: "Invalid or expired Firebase ID token." });
  }
}

function hashPasswordWithSalt(password, salt) {
  return crypto.createHash("sha256").update(`${salt}:${password}`).digest("hex");
}

function verifyPasswordConstantTime(candidate, expectedHash, salt) {
  const actual = Buffer.from(hashPasswordWithSalt(candidate, salt), "hex");
  const expected = Buffer.from(expectedHash, "hex");
  if (actual.length !== expected.length) return false;
  return crypto.timingSafeEqual(actual, expected);
}

/**
 * POST /rooms/verify-access
 * Verifies user is not banned and validates room password hash server-side.
 */
app.post("/rooms/verify-access", verifyAuth, async (req, res) => {
  try {
    const { roomId, password = "" } = req.body || {};
    if (!roomId || typeof roomId !== "string") {
      return res.status(400).json({ allowed: false, message: "Valid roomId is required." });
    }
    const uid = req.user.uid;
    const roomRef = db.collection("liveRooms").doc(roomId);
    const roomSnap = await roomRef.get();
    if (!roomSnap.exists) {
      return res.status(404).json({ allowed: false, message: "Room not found." });
    }
    const room = roomSnap.data();
    if (room.status !== "LIVE") {
      return res.status(410).json({ allowed: false, message: "Room has closed." });
    }
    const banSnap = await roomRef.collection("bans").doc(uid).get();
    if (banSnap.exists) {
      return res.status(403).json({ allowed: false, message: "You are banned from this room." });
    }
    const isStaff = room.hostId === uid || (Array.isArray(room.moderatorIds) && room.moderatorIds.includes(uid));
    if (room.passwordProtected && !isStaff) {
      const secretSnap = await roomRef.collection("secrets").doc("access").get();
      if (secretSnap.exists) {
        const { passwordHash, salt } = secretSnap.data();
        if (!password || !verifyPasswordConstantTime(String(password), passwordHash, salt)) {
          return res.status(403).json({ allowed: false, message: "Incorrect room password." });
        }
      }
    }
    return res.json({ allowed: true, message: "Access granted." });
  } catch (err) {
    console.error("verify-access error:", err);
    return res.status(500).json({ allowed: false, message: "Server verification failed." });
  }
});

/**
 * POST /livekit/token
 * Issues short-lived LiveKit WebRTC access tokens strictly server-side.
 * Verifies auth, room status, ban status, private password, and speaker seat permissions.
 */
app.post("/livekit/token", verifyAuth, async (req, res) => {
  try {
    if (!LIVEKIT_URL || !LIVEKIT_API_KEY || !LIVEKIT_API_SECRET) {
      return res.status(503).json({
        error: "LiveKit server credentials are not configured in Cloud Functions secrets."
      });
    }
    const { roomId, roomName, password = "" } = req.body || {};
    if (!roomId || typeof roomId !== "string") {
      return res.status(400).json({ error: "roomId is required." });
    }
    const uid = req.user.uid;
    const roomRef = db.collection("liveRooms").doc(roomId);
    const roomSnap = await roomRef.get();
    if (!roomSnap.exists) {
      return res.status(404).json({ error: "Room does not exist." });
    }
    const room = roomSnap.data();
    if (room.status !== "LIVE") {
      return res.status(410).json({ error: "Room is no longer live." });
    }
    const banSnap = await roomRef.collection("bans").doc(uid).get();
    if (banSnap.exists) {
      return res.status(403).json({ error: "User is banned from this room." });
    }
    const isHost = room.hostId === uid;
    const isMod = Array.isArray(room.moderatorIds) && room.moderatorIds.includes(uid);
    if (room.passwordProtected && !isHost && !isMod) {
      const secretSnap = await roomRef.collection("secrets").doc("access").get();
      if (secretSnap.exists) {
        const { passwordHash, salt } = secretSnap.data();
        if (!password || !verifyPasswordConstantTime(String(password), passwordHash, salt)) {
          return res.status(403).json({ error: "Incorrect room password." });
        }
      }
    }

    // Check whether user currently occupies an unlocked seat for publish rights
    const seatedSnap = await roomRef.collection("seats")
      .where("userId", "==", uid)
      .where("occupied", "==", true)
      .limit(1)
      .get();
    const canPublish = isHost || isMod || !seatedSnap.empty;

    const profileSnap = await db.collection("userProfiles").doc(uid).get();
    const displayName = (profileSnap.exists && profileSnap.data().displayName) || req.user.name || "Member";
    const resolvedRoomName = room.liveKitRoomName || roomName || `velora_${roomId}`;

    const ttlSeconds = 3600;
    const at = new AccessToken(LIVEKIT_API_KEY, LIVEKIT_API_SECRET, {
      identity: uid,
      name: String(displayName).slice(0, 60),
      ttl: ttlSeconds
    });
    at.addGrant({
      roomJoin: true,
      room: resolvedRoomName,
      canPublish,
      canSubscribe: true,
      canPublishData: true,
      roomAdmin: isHost
    });
    const token = await at.toJwt();
    return res.json({
      serverUrl: LIVEKIT_URL,
      token,
      expiresAtEpochSec: Math.floor(Date.now() / 1000) + ttlSeconds,
      canPublish
    });
  } catch (err) {
    console.error("livekit/token error:", err);
    return res.status(500).json({ error: "Unable to generate LiveKit access token." });
  }
});

/**
 * POST /gifts/send
 * Atomically deducts coins from sender, credits recipient, logs transactions,
 * updates gift statistics, and broadcasts a GIFT message into the live room.
 */
app.post("/gifts/send", verifyAuth, async (req, res) => {
  try {
    const { roomId, giftId, recipientId, quantity = 1, idempotencyKey } = req.body || {};
    const senderId = req.user.uid;
    const qty = Number(quantity);
    if (!roomId || !giftId || !recipientId || !idempotencyKey || !Number.isInteger(qty) || qty < 1 || qty > 99) {
      return res.status(400).json({ success: false, message: "Invalid gift request payload." });
    }
    if (senderId === recipientId) {
      return res.status(400).json({ success: false, message: "You cannot send a gift to yourself." });
    }

    const idempotencyRef = db.collection("giftTransactions").doc(String(idempotencyKey).slice(0, 128));
    const roomRef = db.collection("liveRooms").doc(roomId);
    const giftRef = db.collection("gifts").doc(giftId);
    const senderWalletRef = db.collection("wallets").doc(senderId);
    const recipientWalletRef = db.collection("wallets").doc(recipientId);
    const senderProfileRef = db.collection("userProfiles").doc(senderId);
    const recipientProfileRef = db.collection("userProfiles").doc(recipientId);

    const result = await db.runTransaction(async (tx) => {
      const existingTx = await tx.get(idempotencyRef);
      if (existingTx.exists) {
        return { duplicate: true, newBalance: existingTx.data().senderNewBalance || 0 };
      }
      const [roomSnap, giftSnap, senderWalletSnap, recipientWalletSnap, senderProfSnap, recipientProfSnap] =
        await Promise.all([
          tx.get(roomRef),
          tx.get(giftRef),
          tx.get(senderWalletRef),
          tx.get(recipientWalletRef),
          tx.get(senderProfileRef),
          tx.get(recipientProfileRef)
        ]);

      if (!roomSnap.exists || roomSnap.data().status !== "LIVE") {
        throw new Error("Room is not active.");
      }
      if (!giftSnap.exists || giftSnap.data().active !== true) {
        throw new Error("Gift is unavailable.");
      }
      const gift = giftSnap.data();
      const totalCost = Number(gift.coinPrice) * qty;
      if (totalCost <= 0) {
        throw new Error("Invalid gift price.");
      }
      const senderBalance = senderWalletSnap.exists ? Number(senderWalletSnap.data().coinBalance || 0) : 0;
      if (senderBalance < totalCost) {
        throw new Error("Insufficient coin balance.");
      }
      const recipientBalance = recipientWalletSnap.exists ? Number(recipientWalletSnap.data().coinBalance || 0) : 0;
      const newSenderBalance = senderBalance - totalCost;
      const newRecipientBalance = recipientBalance + totalCost;

      const senderName = (senderProfSnap.exists && senderProfSnap.data().displayName) || "Member";
      const senderAvatarUrl = (senderProfSnap.exists && senderProfSnap.data().avatarUrl) || "";
      const recipientName = (recipientProfSnap.exists && recipientProfSnap.data().displayName) || "Host";

      tx.update(senderWalletRef, {
        coinBalance: newSenderBalance,
        totalSpent: FieldValue.increment(totalCost),
        updatedAt: FieldValue.serverTimestamp()
      });
      tx.set(recipientWalletRef, {
        userId: recipientId,
        coinBalance: newRecipientBalance,
        bonusBalance: recipientWalletSnap.exists ? Number(recipientWalletSnap.data().bonusBalance || 0) : 0,
        totalSpent: recipientWalletSnap.exists ? Number(recipientWalletSnap.data().totalSpent || 0) : 0,
        totalReceived: FieldValue.increment(totalCost),
        updatedAt: FieldValue.serverTimestamp()
      }, { merge: true });

      tx.update(recipientProfileRef, {
        giftsReceivedCount: FieldValue.increment(qty),
        updatedAt: FieldValue.serverTimestamp()
      });

      tx.set(idempotencyRef, {
        roomId,
        giftId,
        giftName: gift.name,
        giftCategory: gift.category || "Basic",
        animationTier: gift.animationTier || "BASIC",
        senderId,
        senderName,
        receiverId: recipientId,
        receiverName: recipientName,
        quantity: qty,
        totalCoins: totalCost,
        senderNewBalance: newSenderBalance,
        createdAt: FieldValue.serverTimestamp()
      });

      writeImmutableLedger(tx, db, FieldValue, {
        userId: senderId,
        type: "GIFT_SENT",
        amount: -totalCost,
        previousBalance: senderBalance,
        newBalance: newSenderBalance,
        referenceId: idempotencyRef.id,
        description: `Sent ${qty}× ${gift.name} to ${recipientName}`,
        channel: "GIFTS"
      });
      writeImmutableLedger(tx, db, FieldValue, {
        userId: recipientId,
        type: "GIFT_RECEIVED",
        amount: totalCost,
        previousBalance: recipientBalance,
        newBalance: newRecipientBalance,
        referenceId: idempotencyRef.id,
        description: `Received ${qty}× ${gift.name} from ${senderName}`,
        channel: "GIFTS"
      });

      const senderNewXp = (senderProfSnap.exists ? Number(senderProfSnap.data().xp || 0) : 0) + Math.max(5, Math.floor(totalCost / 10));
      const receiverNewXp = (recipientProfSnap.exists ? Number(recipientProfSnap.data().xp || 0) : 0) + Math.max(5, Math.floor(totalCost / 8));
      tx.update(senderProfileRef, { xp: senderNewXp, updatedAt: FieldValue.serverTimestamp() });
      tx.update(recipientProfileRef, { xp: receiverNewXp, updatedAt: FieldValue.serverTimestamp() });

      const notifRef = db.collection("notifications").doc();
      tx.set(notifRef, {
        userId: recipientId,
        title: "New Gift Received!",
        body: `${senderName} sent you ${qty}× ${gift.name} (${totalCost} coins)`,
        type: "GIFT",
        readFlag: false,
        createdAt: FieldValue.serverTimestamp()
      });

      const giftMessageRef = roomRef.collection("messages").doc();
      tx.set(giftMessageRef, {
        roomId,
        senderId,
        senderName,
        senderAvatarUrl,
        text: `sent ${qty}× ${gift.name} to ${recipientName}`,
        messageType: "GIFT",
        giftId,
        giftName: gift.name,
        giftQuantity: qty,
        animationTier: gift.animationTier || "BASIC",
        soundEffectKey: gift.soundEffectKey || "chime_soft",
        recipientName,
        createdAt: FieldValue.serverTimestamp()
      });

      // Monthly leaderboard rollup for receiver
      const lbRef = db.collection("leaderboards").doc(`monthly_${recipientId}`);
      tx.set(lbRef, {
        targetId: recipientId,
        displayName: recipientName,
        avatarUrl: (recipientProfSnap.exists && recipientProfSnap.data().avatarUrl) || "",
        category: "GIFTS",
        period: "monthly",
        score: FieldValue.increment(totalCost),
        rank: 1
      }, { merge: true });

      return { duplicate: false, newBalance: newSenderBalance, giftName: gift.name, senderNewXp, receiverNewXp };
    });

    if (!result.duplicate) {
      const [senderLevel, receiverLevel] = await Promise.all([
        computeServerLevel(db, result.senderNewXp),
        computeServerLevel(db, result.receiverNewXp)
      ]);
      await Promise.all([
        senderProfileRef.update({ level: senderLevel }),
        recipientProfileRef.update({ level: receiverLevel })
      ]);
      if (qty >= 50) {
        await db.collection("suspiciousActivities").add({
          userId: senderId,
          category: "HIGH_VALUE_GIFT_BURST",
          severity: "MEDIUM",
          summary: `High quantity gift (${qty}× ${result.giftName}) in room ${roomId}`,
          referenceId: idempotencyRef.id,
          status: "OPEN",
          createdAt: FieldValue.serverTimestamp()
        });
      }
    }

    return res.json({
      success: true,
      message: result.duplicate ? "Gift already processed." : `Sent ${qty}× ${result.giftName}`,
      newBalance: result.newBalance
    });
  } catch (err) {
    console.error("gifts/send error:", err);
    return res.status(400).json({ success: false, message: err.message || "Gift transaction failed." });
  }
});

registerEconomyRoutes(app, { db, admin, FieldValue, verifyAuth });
registerBusinessRoutes(app, { db, admin, FieldValue, verifyAuth });
registerSuperAdminRoutes(app, { db, admin, FieldValue, verifyAuth });

exports.api = onRequest(
  {
    region: "europe-west1",
    secrets: ["LIVEKIT_API_KEY", "LIVEKIT_API_SECRET", "GOOGLE_PLAY_SERVICE_ACCOUNT_JSON"]
  },
  app
);

/**
 * Scheduled cleanup marking abandoned live rooms CLOSED if no host heartbeat arrives for 15 minutes.
 */
exports.cleanupAbandonedRooms = onSchedule("every 10 minutes", async () => {
  const cutoff = new Date(Date.now() - 15 * 60 * 1000);
  const staleRooms = await db.collection("liveRooms")
    .where("status", "==", "LIVE")
    .where("lastHeartbeatAt", "<", admin.firestore.Timestamp.fromDate(cutoff))
    .limit(50)
    .get();

  const batch = db.batch();
  staleRooms.docs.forEach((doc) => {
    batch.update(doc.ref, {
      status: "CLOSED",
      participantCount: 0,
      updatedAt: FieldValue.serverTimestamp()
    });
  });
  if (!staleRooms.empty) {
    await batch.commit();
  }
});

/**
 * Scheduled job downgrading expired VIP memberships and logging history entries.
 */
exports.expireVipMemberships = onSchedule("every 60 minutes", async () => {
  const nowTs = admin.firestore.Timestamp.now();
  const expiredSnap = await db.collection("vipMemberships")
    .where("status", "==", "ACTIVE")
    .where("expiresAt", "<=", nowTs)
    .limit(100)
    .get();

  if (expiredSnap.empty) return;
  const batch = db.batch();
  expiredSnap.docs.forEach((doc) => {
    const data = doc.data();
    batch.update(doc.ref, { status: "EXPIRED", updatedAt: FieldValue.serverTimestamp() });
    batch.update(db.collection("userProfiles").doc(doc.id), {
      vipTier: "NONE",
      vipExpiresAt: null,
      updatedAt: FieldValue.serverTimestamp()
    });
    batch.set(db.collection("vipHistory").doc(), {
      userId: doc.id,
      tier: data.tier || "SILVER",
      action: "EXPIRED",
      source: data.source || "SYSTEM",
      durationDays: 0,
      coinCost: 0,
      referenceId: doc.id,
      createdAt: FieldValue.serverTimestamp()
    });
  });
  await batch.commit();
});
