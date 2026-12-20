"use strict";

const crypto = require("crypto");
const { GoogleAuth } = require("google-auth-library");

const PLAY_PACKAGE_NAME = process.env.ANDROID_PACKAGE_NAME || "com.aistudio.velora.kqvzmp";
const BOOTSTRAP_SUPER_ADMIN_EMAIL = "bofferlyofficial@gmail.com";

function sha256(str) {
  return crypto.createHash("sha256").update(String(str)).digest("hex");
}

function monthPeriodKey(date = new Date()) {
  const y = date.getUTCFullYear();
  const m = String(date.getUTCMonth() + 1).padStart(2, "0");
  return `${y}-${m}`;
}

/**
 * Computes user level from XP using admin-configurable levelConfigs collection
 * or the default quadratic progression curve (floor(sqrt(xp / 250)) + 1).
 */
async function computeServerLevel(db, xp) {
  const safeXp = Math.max(0, Number(xp) || 0);
  const cfgSnap = await db.collection("levelConfigs").orderBy("level", "asc").get();
  if (!cfgSnap.empty) {
    let resolved = 1;
    for (const doc of cfgSnap.docs) {
      const data = doc.data();
      if (safeXp >= Number(data.requiredXp || 0)) {
        resolved = Number(data.level || resolved);
      }
    }
    return Math.min(500, Math.max(1, resolved));
  }
  return Math.min(500, Math.max(1, Math.floor(Math.sqrt(safeXp / 250)) + 1));
}

async function isAdminUser(db, decodedUser) {
  if (!decodedUser) return false;
  if (
    decodedUser.email &&
    decodedUser.email.toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL &&
    decodedUser.email_verified === true
  ) {
    return true;
  }
  const snap = await db.collection("admins").doc(decodedUser.uid).get();
  return snap.exists;
}

async function isSuperAdminUser(db, decodedUser) {
  if (!decodedUser) return false;
  if (
    decodedUser.email &&
    decodedUser.email.toLowerCase() === BOOTSTRAP_SUPER_ADMIN_EMAIL &&
    decodedUser.email_verified === true
  ) {
    return true;
  }
  const snap = await db.collection("admins").doc(decodedUser.uid).get();
  return snap.exists && snap.data().role === "SUPER_ADMIN";
}

/**
 * Verifies a Google Play one-time product or subscription token against the official
 * Google Play Developer API (`androidpublisher`). Never fabricates success when
 * service-account credentials are absent.
 */
async function verifyPlayTokenWithGoogle({ productType, productId, purchaseToken }) {
  const rawJson = process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON || "";
  if (!rawJson.trim()) {
    return {
      configured: false,
      verified: false,
      reason: "GOOGLE_PLAY_SERVICE_ACCOUNT_JSON secret is not configured in Cloud Functions."
    };
  }
  try {
    const credentials = JSON.parse(rawJson);
    const auth = new GoogleAuth({
      credentials,
      scopes: ["https://www.googleapis.com/auth/androidpublisher"]
    });
    const client = await auth.getClient();
    const accessToken = (await client.getAccessToken()).token;
    if (!accessToken) {
      return { configured: true, verified: false, reason: "Failed to obtain Play API access token." };
    }
    const encPkg = encodeURIComponent(PLAY_PACKAGE_NAME);
    const encProd = encodeURIComponent(productId);
    const encTok = encodeURIComponent(purchaseToken);
    const url =
      productType === "SUBS"
        ? `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encPkg}/purchases/subscriptionsv2/tokens/${encTok}`
        : `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encPkg}/purchases/products/${encProd}/tokens/${encTok}`;

    const resp = await fetch(url, {
      headers: { Authorization: `Bearer ${accessToken}` }
    });
    if (!resp.ok) {
      return { configured: true, verified: false, reason: `Google Play API rejected token (HTTP ${resp.status}).` };
    }
    const data = await resp.json();
    if (productType === "SUBS") {
      const state = data.subscriptionState || "";
      const active =
        state === "SUBSCRIPTION_STATE_ACTIVE" ||
        state === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";
      const expiryIso =
        (data.lineItems && data.lineItems[0] && data.lineItems[0].expiryTime) || null;
      return {
        configured: true,
        verified: active,
        orderId: data.latestOrderId || "",
        expiryEpochMs: expiryIso ? Date.parse(expiryIso) : null,
        reason: active ? "Subscription verified." : `Subscription state is ${state}.`
      };
    } else {
      // purchaseState: 0 = Purchased, 1 = Canceled, 2 = Pending
      const purchased = Number(data.purchaseState) === 0;
      return {
        configured: true,
        verified: purchased,
        orderId: data.orderId || "",
        reason: purchased ? "One-time purchase verified." : `Purchase state is ${data.purchaseState}.`
      };
    }
  } catch (err) {
    return { configured: true, verified: false, reason: `Play verification error: ${err.message}` };
  }
}

function writeImmutableLedger(tx, db, FieldValue, {
  userId,
  type,
  amount,
  previousBalance,
  newBalance,
  referenceId,
  description,
  currency = "COINS",
  channel = "SYSTEM",
  status = "COMPLETED"
}) {
  if (newBalance < 0) {
    throw new Error("Negative wallet balance is prohibited.");
  }
  const ref = db.collection("walletTransactions").doc();
  tx.set(ref, {
    userId,
    type,
    amount,
    previousBalance,
    newBalance,
    status,
    referenceId: String(referenceId || "").slice(0, 128),
    description: String(description || "").slice(0, 200),
    currency,
    channel,
    createdAt: FieldValue.serverTimestamp()
  });
  return ref.id;
}

function registerEconomyRoutes(app, { db, admin, FieldValue, verifyAuth }) {
  const requireAdmin = async (req, res, next) => {
    const ok = await isAdminUser(db, req.user);
    if (!ok) return res.status(403).json({ success: false, message: "Administrator privileges required." });
    return next();
  };

  const requireSuperAdmin = async (req, res, next) => {
    const ok = await isSuperAdminUser(db, req.user);
    if (!ok) return res.status(403).json({ success: false, message: "Super administrator privileges required." });
    return next();
  };

  /**
   * GET /wallet/balance (getWalletBalance)
   * Returns user's authoritative wallet totals + live ledger consistency check.
   */
  app.get("/wallet/balance", verifyAuth, async (req, res) => {
    try {
      const uid = req.user.uid;
      const [walletSnap, txSnap] = await Promise.all([
        db.collection("wallets").doc(uid).get(),
        db.collection("walletTransactions").where("userId", "==", uid).get()
      ]);
      const wallet = walletSnap.exists ? walletSnap.data() : {
        userId: uid,
        coinBalance: 0,
        bonusBalance: 0,
        totalPurchased: 0,
        totalSpent: 0,
        totalReceived: 0
      };
      const ledgerComputed = txSnap.docs.reduce((sum, d) => {
        const txData = d.data();
        if (txData.status === "COMPLETED" && (txData.currency || "COINS") === "COINS") {
          return sum + Number(txData.amount || 0);
        }
        return sum;
      }, 0);
      return res.json({
        success: true,
        wallet: {
          coinBalance: Number(wallet.coinBalance || 0),
          bonusBalance: Number(wallet.bonusBalance || 0),
          totalPurchased: Number(wallet.totalPurchased || 0),
          totalSpent: Number(wallet.totalSpent || 0),
          totalReceived: Number(wallet.totalReceived || 0)
        },
        ledgerComputed,
        ledgerMatches: Number(wallet.coinBalance || 0) === ledgerComputed
      });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });

  /**
   * GET /wallet/transactions (getTransactionHistory)
   */
  app.get("/wallet/transactions", verifyAuth, async (req, res) => {
    try {
      const requestedUid = String(req.query.userId || req.user.uid);
      if (requestedUid !== req.user.uid) {
        const isSuper = await isSuperAdminUser(db, req.user);
        if (!isSuper) return res.status(403).json({ success: false, message: "Unauthorized wallet access." });
      }
      const limit = Math.min(100, Math.max(1, Number(req.query.limit || 50)));
      const snap = await db.collection("walletTransactions")
        .where("userId", "==", requestedUid)
        .limit(limit)
        .get();
      const items = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      return res.json({ success: true, transactions: items });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /billing/purchase (purchaseCoins)
   * Creates a server-tracked PENDING purchase intent before launching Google Play Billing.
   */
  app.post("/billing/purchase", verifyAuth, async (req, res) => {
    try {
      const { packageId } = req.body || {};
      if (!packageId || typeof packageId !== "string") {
        return res.status(400).json({ success: false, message: "packageId is required." });
      }
      const pkgSnap = await db.collection("coinPackages").doc(packageId).get();
      if (!pkgSnap.exists || pkgSnap.data().active !== true) {
        return res.status(404).json({ success: false, message: "Coin package unavailable." });
      }
      const pkg = pkgSnap.data();
      const recRef = db.collection("purchaseRecords").doc();
      await recRef.set({
        userId: req.user.uid,
        productType: "COINS",
        productId: pkg.playProductId || "",
        packageId: pkgSnap.id,
        orderId: "",
        purchaseTokenHash: "",
        coinsCredited: 0,
        bonusCredited: 0,
        amountLabel: pkg.priceLabel || "",
        currency: pkg.currency || "USD",
        status: "PENDING",
        verificationNote: "Awaiting Google Play Billing completion",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      return res.json({
        success: true,
        purchaseRecordId: recRef.id,
        playProductId: pkg.playProductId || "",
        coins: Number(pkg.coins || 0),
        bonusCoins: Number(pkg.bonusCoins || 0)
      });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /billing/verify (verifyPurchase)
   * Verifies a Google Play coin purchase token server-side, enforces duplicate prevention
   * via hashed purchaseToken doc ID, atomically credits coins/bonus, logs ledger & XP.
   */
  app.post("/billing/verify", verifyAuth, async (req, res) => {
    try {
      const { productId, purchaseToken, orderId = "" } = req.body || {};
      if (!productId || !purchaseToken) {
        return res.status(400).json({ success: false, message: "productId and purchaseToken are required." });
      }
      const verify = await verifyPlayTokenWithGoogle({
        productType: "INAPP",
        productId,
        purchaseToken
      });
      if (!verify.configured) {
        return res.status(503).json({ success: false, message: verify.reason });
      }
      if (!verify.verified) {
        await db.collection("suspiciousActivities").add({
          userId: req.user.uid,
          category: "INVALID_PURCHASE_TOKEN",
          severity: "HIGH",
          summary: `Play verification failed for ${productId}: ${verify.reason}`,
          referenceId: sha256(purchaseToken).slice(0, 24),
          status: "OPEN",
          createdAt: FieldValue.serverTimestamp()
        });
        return res.status(403).json({ success: false, message: verify.reason });
      }

      const pkgQuery = await db.collection("coinPackages")
        .where("playProductId", "==", productId)
        .limit(1)
        .get();
      if (pkgQuery.empty) {
        return res.status(404).json({ success: false, message: "Matching coin package not found." });
      }
      const pkg = pkgQuery.docs[0].data();
      const baseCoins = Number(pkg.coins || 0);
      const bonusCoins = Number(pkg.bonusCoins || 0);
      if (baseCoins <= 0) {
        return res.status(400).json({ success: false, message: "Invalid coin package amount." });
      }

      const tokenHash = sha256(purchaseToken);
      const recRef = db.collection("purchaseRecords").doc(`play_${tokenHash.slice(0, 48)}`);
      const walletRef = db.collection("wallets").doc(req.user.uid);
      const profileRef = db.collection("userProfiles").doc(req.user.uid);

      const txResult = await db.runTransaction(async (tx) => {
        const [recSnap, walletSnap, profSnap] = await Promise.all([
          tx.get(recRef),
          tx.get(walletRef),
          tx.get(profileRef)
        ]);
        if (recSnap.exists && recSnap.data().status === "VERIFIED") {
          return {
            duplicate: true,
            newBalance: walletSnap.exists ? Number(walletSnap.data().coinBalance || 0) : 0
          };
        }
        const prevBalance = walletSnap.exists ? Number(walletSnap.data().coinBalance || 0) : 0;
        const prevBonus = walletSnap.exists ? Number(walletSnap.data().bonusBalance || 0) : 0;
        const newBalance = prevBalance + baseCoins;
        const xpGain = Math.max(10, Math.floor(baseCoins / 10));
        const newXp = (profSnap.exists ? Number(profSnap.data().xp || 0) : 0) + xpGain;

        tx.set(walletRef, {
          userId: req.user.uid,
          coinBalance: newBalance,
          bonusBalance: prevBonus + bonusCoins,
          totalPurchased: FieldValue.increment(baseCoins),
          totalSpent: walletSnap.exists ? Number(walletSnap.data().totalSpent || 0) : 0,
          totalReceived: walletSnap.exists ? Number(walletSnap.data().totalReceived || 0) : 0,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        tx.set(recRef, {
          userId: req.user.uid,
          productType: "COINS",
          productId,
          packageId: pkgQuery.docs[0].id,
          orderId: verify.orderId || orderId,
          purchaseTokenHash: tokenHash,
          coinsCredited: baseCoins,
          bonusCredited: bonusCoins,
          amountLabel: pkg.priceLabel || "",
          currency: pkg.currency || "USD",
          status: "VERIFIED",
          verificationNote: "Verified with Google Play Developer API",
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp()
        });

        writeImmutableLedger(tx, db, FieldValue, {
          userId: req.user.uid,
          type: "COIN_PURCHASE",
          amount: baseCoins,
          previousBalance: prevBalance,
          newBalance,
          referenceId: recRef.id,
          description: `Purchased ${pkg.name || productId}`,
          currency: "COINS",
          channel: "PLAY_BILLING"
        });
        if (bonusCoins > 0) {
          writeImmutableLedger(tx, db, FieldValue, {
            userId: req.user.uid,
            type: "PROMO_BONUS",
            amount: bonusCoins,
            previousBalance: prevBonus,
            newBalance: prevBonus + bonusCoins,
            referenceId: recRef.id,
            description: `Bonus coins from ${pkg.name || productId}`,
            currency: "BONUS",
            channel: "PLAY_BILLING"
          });
        }
        return { duplicate: false, newBalance, newXp };
      });

      if (!txResult.duplicate) {
        const level = await computeServerLevel(db, txResult.newXp);
        await profileRef.update({ xp: txResult.newXp, level, updatedAt: FieldValue.serverTimestamp() });
      }
      return res.json({
        success: true,
        message: txResult.duplicate ? "Purchase already verified." : `Credited ${baseCoins} coins!`,
        newBalance: txResult.newBalance
      });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /billing/verify-vip
   * Verifies a Google Play VIP subscription and activates/extends vipMemberships.
   */
  app.post("/billing/verify-vip", verifyAuth, async (req, res) => {
    try {
      const { productId, purchaseToken, orderId = "" } = req.body || {};
      if (!productId || !purchaseToken) {
        return res.status(400).json({ success: false, message: "productId and purchaseToken are required." });
      }
      const verify = await verifyPlayTokenWithGoogle({
        productType: "SUBS",
        productId,
        purchaseToken
      });
      if (!verify.configured) {
        return res.status(503).json({ success: false, message: verify.reason });
      }
      if (!verify.verified) {
        return res.status(403).json({ success: false, message: verify.reason });
      }
      const vipSnap = await db.collection("vipPackages")
        .where("playProductId", "==", productId)
        .limit(1)
        .get();
      if (vipSnap.empty) {
        return res.status(404).json({ success: false, message: "Matching VIP package not found." });
      }
      const pkg = vipSnap.docs[0].data();
      const durationDays = Math.max(1, Number(pkg.durationDays || 30));
      const now = Date.now();
      const expiresMs = verify.expiryEpochMs || (now + durationDays * 86400_000);
      const expiresTs = admin.firestore.Timestamp.fromMillis(expiresMs);

      const tokenHash = sha256(purchaseToken);
      const recRef = db.collection("purchaseRecords").doc(`vip_${tokenHash.slice(0, 48)}`);
      const memRef = db.collection("vipMemberships").doc(req.user.uid);
      const profRef = db.collection("userProfiles").doc(req.user.uid);

      await db.runTransaction(async (tx) => {
        const recSnap = await tx.get(recRef);
        if (recSnap.exists && recSnap.data().status === "VERIFIED") return;
        tx.set(recRef, {
          userId: req.user.uid,
          productType: "VIP",
          productId,
          packageId: vipSnap.docs[0].id,
          orderId: verify.orderId || orderId,
          purchaseTokenHash: tokenHash,
          coinsCredited: 0,
          bonusCredited: 0,
          amountLabel: pkg.title || pkg.tier,
          currency: "USD",
          status: "VERIFIED",
          verificationNote: "Verified VIP subscription with Google Play",
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.set(memRef, {
          userId: req.user.uid,
          tier: pkg.tier,
          status: "ACTIVE",
          source: "PLAY_BILLING",
          playProductId: productId,
          startedAt: admin.firestore.Timestamp.fromMillis(now),
          expiresAt: expiresTs,
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.update(profRef, {
          vipTier: pkg.tier,
          vipExpiresAt: expiresTs,
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.set(db.collection("vipHistory").doc(), {
          userId: req.user.uid,
          tier: pkg.tier,
          action: "ACTIVATED",
          source: "PLAY_BILLING",
          durationDays,
          coinCost: 0,
          referenceId: recRef.id,
          createdAt: FieldValue.serverTimestamp()
        });
      });

      return res.json({ success: true, message: `${pkg.tier} VIP activated!` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /vip/redeem
   * Activates VIP using existing wallet coin balance in an atomic server transaction.
   */
  app.post("/vip/redeem", verifyAuth, async (req, res) => {
    try {
      const { packageId, idempotencyKey } = req.body || {};
      if (!packageId || !idempotencyKey) {
        return res.status(400).json({ success: false, message: "packageId and idempotencyKey required." });
      }
      const uid = req.user.uid;
      const pkgRef = db.collection("vipPackages").doc(packageId);
      const walletRef = db.collection("wallets").doc(uid);
      const memRef = db.collection("vipMemberships").doc(uid);
      const profRef = db.collection("userProfiles").doc(uid);
      const idemRef = db.collection("vipHistory").doc(`rdm_${sha256(idempotencyKey).slice(0, 40)}`);

      const out = await db.runTransaction(async (tx) => {
        const [idemSnap, pkgSnap, walletSnap, memSnap] = await Promise.all([
          tx.get(idemRef),
          tx.get(pkgRef),
          tx.get(walletRef),
          tx.get(memRef)
        ]);
        if (idemSnap.exists) {
          return { duplicate: true, newBalance: walletSnap.exists ? Number(walletSnap.data().coinBalance || 0) : 0 };
        }
        if (!pkgSnap.exists || pkgSnap.data().active !== true) throw new Error("VIP package unavailable.");
        const pkg = pkgSnap.data();
        const cost = Number(pkg.coinPrice || 0);
        if (cost <= 0) throw new Error("This VIP package requires Google Play Billing.");
        const prev = walletSnap.exists ? Number(walletSnap.data().coinBalance || 0) : 0;
        if (prev < cost) throw new Error("Insufficient coin balance for VIP.");
        const newBal = prev - cost;
        const durationDays = Math.max(1, Number(pkg.durationDays || 30));
        const baseMs = memSnap.exists && memSnap.data().expiresAt
          ? Math.max(Date.now(), memSnap.data().expiresAt.toMillis())
          : Date.now();
        const expiresTs = admin.firestore.Timestamp.fromMillis(baseMs + durationDays * 86400_000);

        tx.update(walletRef, {
          coinBalance: newBal,
          totalSpent: FieldValue.increment(cost),
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.set(memRef, {
          userId: uid,
          tier: pkg.tier,
          status: "ACTIVE",
          source: "COINS",
          playProductId: pkg.playProductId || "",
          startedAt: admin.firestore.Timestamp.fromMillis(Date.now()),
          expiresAt: expiresTs,
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.update(profRef, {
          vipTier: pkg.tier,
          vipExpiresAt: expiresTs,
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.set(idemRef, {
          userId: uid,
          tier: pkg.tier,
          action: "REDEEMED",
          source: "COINS",
          durationDays,
          coinCost: cost,
          referenceId: packageId,
          createdAt: FieldValue.serverTimestamp()
        });
        writeImmutableLedger(tx, db, FieldValue, {
          userId: uid,
          type: "VIP_PURCHASE",
          amount: -cost,
          previousBalance: prev,
          newBalance: newBal,
          referenceId: idemRef.id,
          description: `Activated ${pkg.title || pkg.tier} (${durationDays}d)`,
          channel: "VIP"
        });
        return { duplicate: false, newBalance: newBal, tier: pkg.tier };
      });
      return res.json({
        success: true,
        message: out.duplicate ? "VIP already redeemed." : `${out.tier} VIP activated!`,
        newBalance: out.newBalance
      });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /wallet/credit (creditCoins) — SUPER ADMIN ONLY
   */
  app.post("/wallet/credit", verifyAuth, requireSuperAdmin, async (req, res) => {
    try {
      const { targetUserId, amount, reason = "Admin credit", idempotencyKey } = req.body || {};
      const qty = Math.floor(Number(amount));
      if (!targetUserId || !idempotencyKey || qty <= 0 || qty > 10_000_000) {
        return res.status(400).json({ success: false, message: "Invalid credit parameters." });
      }
      const walletRef = db.collection("wallets").doc(targetUserId);
      const idemRef = db.collection("adminAuditLogs").doc(`crd_${sha256(idempotencyKey).slice(0, 40)}`);
      const result = await db.runTransaction(async (tx) => {
        const [idemSnap, wSnap] = await Promise.all([tx.get(idemRef), tx.get(walletRef)]);
        if (idemSnap.exists) return { duplicate: true, newBalance: wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0 };
        const prev = wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0;
        const newBal = prev + qty;
        tx.set(walletRef, {
          userId: targetUserId,
          coinBalance: newBal,
          bonusBalance: wSnap.exists ? Number(wSnap.data().bonusBalance || 0) : 0,
          totalPurchased: wSnap.exists ? Number(wSnap.data().totalPurchased || 0) : 0,
          totalSpent: wSnap.exists ? Number(wSnap.data().totalSpent || 0) : 0,
          totalReceived: wSnap.exists ? Number(wSnap.data().totalReceived || 0) : 0,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });
        writeImmutableLedger(tx, db, FieldValue, {
          userId: targetUserId,
          type: "ADMIN_CREDIT",
          amount: qty,
          previousBalance: prev,
          newBalance: newBal,
          referenceId: idemRef.id,
          description: reason,
          channel: "ADMIN"
        });
        tx.set(idemRef, {
          adminId: req.user.uid,
          action: "CREDIT_COINS",
          targetType: "WALLET",
          targetId: targetUserId,
          summary: `Credited ${qty} coins: ${String(reason).slice(0, 120)}`,
          createdAt: FieldValue.serverTimestamp()
        });
        return { duplicate: false, newBalance: newBal };
      });
      return res.json({ success: true, message: result.duplicate ? "Already processed." : `Credited ${qty} coins.`, newBalance: result.newBalance });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /wallet/debit (debitCoins) — SUPER ADMIN ONLY
   */
  app.post("/wallet/debit", verifyAuth, requireSuperAdmin, async (req, res) => {
    try {
      const { targetUserId, amount, reason = "Admin debit", idempotencyKey } = req.body || {};
      const qty = Math.floor(Number(amount));
      if (!targetUserId || !idempotencyKey || qty <= 0 || qty > 10_000_000) {
        return res.status(400).json({ success: false, message: "Invalid debit parameters." });
      }
      const walletRef = db.collection("wallets").doc(targetUserId);
      const idemRef = db.collection("adminAuditLogs").doc(`dbt_${sha256(idempotencyKey).slice(0, 40)}`);
      const result = await db.runTransaction(async (tx) => {
        const [idemSnap, wSnap] = await Promise.all([tx.get(idemRef), tx.get(walletRef)]);
        if (idemSnap.exists) return { duplicate: true, newBalance: wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0 };
        const prev = wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0;
        if (prev < qty) throw new Error("Insufficient balance for debit.");
        const newBal = prev - qty;
        tx.update(walletRef, {
          coinBalance: newBal,
          updatedAt: FieldValue.serverTimestamp()
        });
        writeImmutableLedger(tx, db, FieldValue, {
          userId: targetUserId,
          type: "ADMIN_DEBIT",
          amount: -qty,
          previousBalance: prev,
          newBalance: newBal,
          referenceId: idemRef.id,
          description: reason,
          channel: "ADMIN"
        });
        tx.set(idemRef, {
          adminId: req.user.uid,
          action: "DEBIT_COINS",
          targetType: "WALLET",
          targetId: targetUserId,
          summary: `Debited ${qty} coins: ${String(reason).slice(0, 120)}`,
          createdAt: FieldValue.serverTimestamp()
        });
        return { duplicate: false, newBalance: newBal };
      });
      return res.json({ success: true, message: result.duplicate ? "Already processed." : `Debited ${qty} coins.`, newBalance: result.newBalance });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /wallet/transfer-promo (transferPromotionalCoins) — ADMIN ONLY
   */
  app.post("/wallet/transfer-promo", verifyAuth, requireAdmin, async (req, res) => {
    try {
      const { targetUserId, campaignId, amount, reason = "Promo grant" } = req.body || {};
      const qty = Math.floor(Number(amount));
      if (!targetUserId || qty <= 0 || qty > 500_000) {
        return res.status(400).json({ success: false, message: "Invalid promotional coin parameters." });
      }
      const walletRef = db.collection("wallets").doc(targetUserId);
      const out = await db.runTransaction(async (tx) => {
        const wSnap = await tx.get(walletRef);
        let campRef = null;
        if (campaignId) {
          campRef = db.collection("promoCampaigns").doc(campaignId);
          const campSnap = await tx.get(campRef);
          if (!campSnap.exists || campSnap.data().active !== true) throw new Error("Campaign inactive.");
          const maxClaims = Number(campSnap.data().maxClaims || 0);
          const claimed = Number(campSnap.data().claimedCount || 0);
          if (maxClaims > 0 && claimed >= maxClaims) throw new Error("Campaign cap reached.");
        }
        const prevBonus = wSnap.exists ? Number(wSnap.data().bonusBalance || 0) : 0;
        const newBonus = prevBonus + qty;
        tx.set(walletRef, {
          userId: targetUserId,
          coinBalance: wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0,
          bonusBalance: newBonus,
          totalPurchased: wSnap.exists ? Number(wSnap.data().totalPurchased || 0) : 0,
          totalSpent: wSnap.exists ? Number(wSnap.data().totalSpent || 0) : 0,
          totalReceived: wSnap.exists ? Number(wSnap.data().totalReceived || 0) : 0,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });
        if (campRef) {
          tx.update(campRef, { claimedCount: FieldValue.increment(1) });
        }
        writeImmutableLedger(tx, db, FieldValue, {
          userId: targetUserId,
          type: "PROMO_TRANSFER",
          amount: qty,
          previousBalance: prevBonus,
          newBalance: newBonus,
          referenceId: campaignId || "admin_promo",
          description: reason,
          currency: "BONUS",
          channel: "PROMO"
        });
        return { newBonus };
      });
      return res.json({ success: true, message: `Transferred ${qty} promo coins.`, newBalance: out.newBonus });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /rewards/claim
   * Server-verified idempotent daily reward claim granting bonus coins + XP.
   */
  app.post("/rewards/claim", verifyAuth, async (req, res) => {
    try {
      const { taskId } = req.body || {};
      if (!taskId) return res.status(400).json({ success: false, message: "taskId is required." });
      const uid = req.user.uid;
      const dayKey = new Date().toISOString().slice(0, 10);
      const claimRef = db.collection("rewardClaims").doc(`${uid}_${taskId}_${dayKey}`);
      const taskRef = db.collection("dailyTasks").doc(taskId);
      const walletRef = db.collection("wallets").doc(uid);
      const profRef = db.collection("userProfiles").doc(uid);

      const resTx = await db.runTransaction(async (tx) => {
        const [claimSnap, taskSnap, wSnap, pSnap] = await Promise.all([
          tx.get(claimRef),
          tx.get(taskRef),
          tx.get(walletRef),
          tx.get(profRef)
        ]);
        if (claimSnap.exists) return { duplicate: true, reward: 0 };
        if (!taskSnap.exists || taskSnap.data().active !== true) throw new Error("Mission unavailable.");
        const reward = Math.max(0, Number(taskSnap.data().rewardCoins || 0));
        const prevBonus = wSnap.exists ? Number(wSnap.data().bonusBalance || 0) : 0;
        const newBonus = prevBonus + reward;
        const newXp = (pSnap.exists ? Number(pSnap.data().xp || 0) : 0) + 50;
        tx.set(claimRef, {
          userId: uid,
          taskId,
          dayKey,
          rewardCoins: reward,
          createdAt: FieldValue.serverTimestamp()
        });
        tx.set(walletRef, {
          userId: uid,
          coinBalance: wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0,
          bonusBalance: newBonus,
          totalPurchased: wSnap.exists ? Number(wSnap.data().totalPurchased || 0) : 0,
          totalSpent: wSnap.exists ? Number(wSnap.data().totalSpent || 0) : 0,
          totalReceived: wSnap.exists ? Number(wSnap.data().totalReceived || 0) : 0,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });
        writeImmutableLedger(tx, db, FieldValue, {
          userId: uid,
          type: "DAILY_REWARD",
          amount: reward,
          previousBalance: prevBonus,
          newBalance: newBonus,
          referenceId: claimRef.id,
          description: `Claimed ${taskSnap.data().title || taskId}`,
          currency: "BONUS",
          channel: "MISSIONS"
        });
        return { duplicate: false, reward, newXp };
      });
      if (!resTx.duplicate) {
        const level = await computeServerLevel(db, resTx.newXp);
        await profRef.update({ xp: resTx.newXp, level, updatedAt: FieldValue.serverTimestamp() });
      }
      return res.json({
        success: !resTx.duplicate,
        message: resTx.duplicate ? "Already claimed today." : `Claimed +${resTx.reward} bonus coins!`
      });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message });
    }
  });

  /**
   * POST /admin/reconcile-wallet — SUPER ADMIN ONLY
   * Verifies stored wallet balance against immutable walletTransactions ledger and logs mismatches.
   */
  app.post("/admin/reconcile-wallet", verifyAuth, requireSuperAdmin, async (req, res) => {
    try {
      const { targetUserId } = req.body || {};
      if (!targetUserId) return res.status(400).json({ success: false, message: "targetUserId required." });
      const [wSnap, txSnap] = await Promise.all([
        db.collection("wallets").doc(targetUserId).get(),
        db.collection("walletTransactions").where("userId", "==", targetUserId).get()
      ]);
      const stored = wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0;
      const computed = txSnap.docs.reduce((acc, d) => {
        const x = d.data();
        if (x.status === "COMPLETED" && (x.currency || "COINS") === "COINS") {
          return acc + Number(x.amount || 0);
        }
        return acc;
      }, 0);
      const matches = stored === computed;
      if (!matches) {
        await db.collection("suspiciousActivities").add({
          userId: targetUserId,
          category: "LEDGER_MISMATCH",
          severity: "CRITICAL",
          summary: `Stored balance (${stored}) != Ledger sum (${computed})`,
          referenceId: targetUserId,
          status: "OPEN",
          createdAt: FieldValue.serverTimestamp()
        });
      }
      return res.json({
        success: true,
        matches,
        storedBalance: stored,
        computedBalance: computed,
        message: matches ? "Ledger matches stored balance." : `Mismatch detected: delta=${stored - computed}`
      });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message });
    }
  });
}

module.exports = {
  registerEconomyRoutes,
  computeServerLevel,
  writeImmutableLedger,
  monthPeriodKey
};
