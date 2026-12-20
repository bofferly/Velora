"use strict";

/**
 * Phase 5 — Centralised Super Admin Control System Routes.
 * Every endpoint independently verifies Firebase ID token, role registry,
 * prevents self-escalation, preserves immutable ledger records via compensating
 * entries, and records append-only structured audit logs.
 */
function registerSuperAdminRoutes(app, { db, admin, FieldValue, verifyAuth }) {
  const isBootstrapSuperAdmin = (user) =>
    user && user.email && user.email.toLowerCase() === "bofferlyofficial@gmail.com" && user.email_verified === true;

  async function resolveRole(user) {
    if (isBootstrapSuperAdmin(user)) return "SUPER_ADMIN";
    const adminDoc = await db.collection("admins").doc(user.uid).get();
    if (adminDoc.exists && adminDoc.data().status !== "SUSPENDED") {
      return adminDoc.data().role === "SUPER_ADMIN" ? "SUPER_ADMIN" :
        adminDoc.data().role === "MODERATOR" ? "MODERATOR" : "ADMIN";
    }
    const profDoc = await db.collection("userProfiles").doc(user.uid).get();
    return profDoc.exists ? String(profDoc.data().role || "USER") : "USER";
  }

  function writeStructuredAudit(batch, {
    actorId,
    actorRole,
    action,
    targetType,
    targetId,
    previousState = "",
    newState = "",
    reason = "",
    result = "SUCCESS",
    summary = ""
  }) {
    const cleanSummary = String(summary || `${action} on ${targetType}:${targetId}`).slice(0, 300);
    batch.set(db.collection("adminAuditLogs").doc(), {
      adminId: actorId,
      adminRole: actorRole,
      action: String(action).slice(0, 80),
      targetType: String(targetType).slice(0, 40),
      targetId: String(targetId).slice(0, 128),
      previousState: String(previousState).slice(0, 240),
      newState: String(newState).slice(0, 240),
      reason: String(reason).slice(0, 240),
      result: String(result).slice(0, 32),
      summary: cleanSummary,
      createdAt: FieldValue.serverTimestamp()
    });
  }

  const VALID_ROLES = new Set([
    "USER", "HOST", "AGENCY_MEMBER", "AGENCY_OWNER", "AGENCY_MANAGER",
    "BD", "MODERATOR", "ADMIN", "SUPER_ADMIN"
  ]);

  // 1. Secure Role Assignment (zero self-escalation; Super Admin only for ADMIN/SUPER_ADMIN)
  app.post("/admin/roles/assign", verifyAuth, async (req, res) => {
    try {
      const { targetUserId, newRole, reason = "" } = req.body || {};
      const nextRole = String(newRole || "").toUpperCase();
      if (!targetUserId || !VALID_ROLES.has(nextRole) || !String(reason).trim()) {
        return res.status(400).json({ success: false, message: "targetUserId, valid newRole, and reason are required." });
      }
      if (targetUserId === req.user.uid) {
        return res.status(403).json({ success: false, message: "Self-escalation or self-demotion is prohibited." });
      }
      const actorRole = await resolveRole(req.user);
      const isSuper = actorRole === "SUPER_ADMIN";
      const isAdmin = isSuper || actorRole === "ADMIN";
      if (!isAdmin) return res.status(403).json({ success: false, message: "Administrator access required." });

      const profRef = db.collection("userProfiles").doc(targetUserId);
      const profSnap = await profRef.get();
      if (!profSnap.exists) return res.status(404).json({ success: false, message: "Target user not found." });
      const prevRole = String(profSnap.data().role || "USER");

      const touchesHighest = ["ADMIN", "SUPER_ADMIN"].includes(prevRole) || ["ADMIN", "SUPER_ADMIN"].includes(nextRole);
      if (touchesHighest && !isSuper) {
        return res.status(403).json({ success: false, message: "Only Super Administrators can grant or revoke Admin/Super Admin roles." });
      }

      const batch = db.batch();
      batch.update(profRef, { role: nextRole, updatedAt: FieldValue.serverTimestamp() });
      const adminRegRef = db.collection("admins").doc(targetUserId);
      if (["MODERATOR", "ADMIN", "SUPER_ADMIN"].includes(nextRole)) {
        batch.set(adminRegRef, {
          userId: targetUserId,
          role: nextRole,
          displayName: profSnap.data().displayName || "Admin",
          status: "ACTIVE",
          grantedBy: req.user.uid,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });
      } else {
        batch.delete(adminRegRef);
      }

      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "ASSIGN_ROLE",
        targetType: "USER",
        targetId: targetUserId,
        previousState: prevRole,
        newState: nextRole,
        reason,
        summary: `Role changed ${prevRole} -> ${nextRole} for ${profSnap.data().displayName || targetUserId}`
      });
      batch.set(db.collection("notifications").doc(), {
        userId: targetUserId,
        title: "Account Role Updated",
        body: `Your Velora account role is now ${nextRole}.`,
        type: "SYSTEM",
        readFlag: false,
        createdAt: FieldValue.serverTimestamp()
      });
      await batch.commit();
      return res.json({ success: true, message: `Updated role from ${prevRole} to ${nextRole}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Role update failed." });
    }
  });

  // 2. User Account Status Actions (SUSPEND, RESTORE, RESTRICT, VERIFY)
  app.post("/admin/users/action", verifyAuth, async (req, res) => {
    try {
      const { targetUserId, action, reason = "" } = req.body || {};
      const act = String(action || "").toUpperCase();
      if (!targetUserId || !["SUSPEND", "RESTORE", "RESTRICT", "VERIFY"].includes(act) || !String(reason).trim()) {
        return res.status(400).json({ success: false, message: "Valid targetUserId, action, and reason required." });
      }
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN", "MODERATOR"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Staff privileges required." });
      }
      if (actorRole === "MODERATOR" && act === "VERIFY") {
        return res.status(403).json({ success: false, message: "Only Administrators can verify accounts." });
      }
      const profRef = db.collection("userProfiles").doc(targetUserId);
      const profSnap = await profRef.get();
      if (!profSnap.exists) return res.status(404).json({ success: false, message: "User not found." });
      const prev = profSnap.data();

      const updateFields = { updatedAt: FieldValue.serverTimestamp() };
      let prevState = `visible=${prev.profileVisible}`;
      let newState = prevState;
      if (act === "SUSPEND") {
        updateFields.profileVisible = false;
        updateFields.onlineStatus = "offline";
        newState = "SUSPENDED (hidden)";
      } else if (act === "RESTORE") {
        updateFields.profileVisible = true;
        newState = "ACTIVE (visible)";
      } else if (act === "RESTRICT") {
        updateFields.hostApproved = false;
        newState = "RESTRICTED (host disabled)";
      } else if (act === "VERIFY") {
        updateFields.hostApproved = true;
        newState = "VERIFIED";
      }

      const batch = db.batch();
      batch.update(profRef, updateFields);
      if (act === "SUSPEND") {
        try { await admin.auth().updateUser(targetUserId, { disabled: true }); } catch (_) {}
      } else if (act === "RESTORE") {
        try { await admin.auth().updateUser(targetUserId, { disabled: false }); } catch (_) {}
      }
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: `USER_${act}`,
        targetType: "USER",
        targetId: targetUserId,
        previousState: prevState,
        newState,
        reason,
        summary: `${act} account ${prev.displayName || targetUserId}: ${reason}`
      });
      await batch.commit();
      return res.json({ success: true, message: `User action ${act} applied.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "User action failed." });
    }
  });

  // 3. Financial Transaction Reversal (Super Admin ONLY — immutable compensating entry)
  app.post("/admin/finance/reverse", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (actorRole !== "SUPER_ADMIN") {
        return res.status(403).json({ success: false, message: "Only Super Administrators can reverse transactions." });
      }
      const { transactionId, reason = "" } = req.body || {};
      if (!transactionId || !String(reason).trim()) {
        return res.status(400).json({ success: false, message: "transactionId and reason are required." });
      }
      const txRef = db.collection("walletTransactions").doc(transactionId);
      const txSnap = await txRef.get();
      if (!txSnap.exists) return res.status(404).json({ success: false, message: "Original transaction not found." });
      const orig = txSnap.data();
      if (["REVERSAL", "COMPENSATING_CREDIT", "COMPENSATING_DEBIT"].includes(String(orig.type || "").toUpperCase())) {
        return res.status(400).json({ success: false, message: "Compensating transactions cannot be reversed again." });
      }

      const reverseRef = db.collection("walletTransactions").doc(`rev_${transactionId}`);
      const existingRev = await reverseRef.get();
      if (existingRev.exists) {
        return res.status(409).json({ success: false, message: "This transaction has already been reversed." });
      }

      const delta = -Number(orig.amount || 0);
      const walletRef = db.collection("wallets").doc(orig.userId);
      await db.runTransaction(async (tx) => {
        const wSnap = await tx.get(walletRef);
        const prevBal = wSnap.exists ? Number(wSnap.data().coinBalance || 0) : 0;
        const newBal = prevBal + delta;
        if (newBal < 0) throw new Error("Reversal would create a negative wallet balance.");

        tx.set(walletRef, {
          userId: orig.userId,
          coinBalance: newBal,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        // Never overwrite original transaction — append immutable compensating entry
        tx.set(reverseRef, {
          userId: orig.userId,
          type: delta >= 0 ? "COMPENSATING_CREDIT" : "COMPENSATING_DEBIT",
          amount: delta,
          previousBalance: prevBal,
          newBalance: newBal,
          status: "COMPLETED",
          referenceId: transactionId,
          description: `Reversal of ${transactionId}: ${String(reason).slice(0, 140)}`,
          currency: "COINS",
          channel: "SUPER_ADMIN_REVERSAL",
          createdAt: FieldValue.serverTimestamp()
        });

        tx.set(db.collection("adminAuditLogs").doc(), {
          adminId: req.user.uid,
          adminRole: actorRole,
          action: "REVERSE_TRANSACTION",
          targetType: "WALLET_TX",
          targetId: transactionId,
          previousState: `balance=${prevBal}`,
          newState: `balance=${newBal}`,
          reason: String(reason).slice(0, 240),
          result: "SUCCESS",
          summary: `Compensating entry ${delta} coins for ${transactionId}`,
          createdAt: FieldValue.serverTimestamp()
        });
      });

      return res.json({ success: true, message: "Compensating reversal transaction created." });
    } catch (err) {
      return res.status(400).json({ success: false, message: err.message || "Reversal failed." });
    }
  });

  // 4. Moderation Report Review / Investigation Notes / Escalation
  app.post("/admin/moderation/update-report", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN", "MODERATOR"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Moderator or Admin privileges required." });
      }
      const { reportId, status, investigationNotes = "", resolutionAction = "" } = req.body || {};
      const nextStatus = String(status || "").toUpperCase();
      if (!reportId || !["OPEN", "IN_REVIEW", "ESCALATED", "RESOLVED", "CLOSED"].includes(nextStatus)) {
        return res.status(400).json({ success: false, message: "Valid reportId and status required." });
      }
      const repRef = db.collection("reports").doc(reportId);
      const repSnap = await repRef.get();
      if (!repSnap.exists) return res.status(404).json({ success: false, message: "Report not found." });

      const batch = db.batch();
      batch.update(repRef, {
        status: nextStatus,
        investigationNotes: String(investigationNotes).slice(0, 600),
        assignedModeratorId: req.user.uid,
        resolutionAction: String(resolutionAction).slice(0, 240),
        updatedAt: FieldValue.serverTimestamp()
      });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: `REPORT_${nextStatus}`,
        targetType: "REPORT",
        targetId: reportId,
        previousState: repSnap.data().status || "OPEN",
        newState: nextStatus,
        reason: resolutionAction || investigationNotes,
        summary: `Report ${reportId} marked ${nextStatus}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Report updated to ${nextStatus}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Moderation update failed." });
    }
  });

  // 5. Agency Owner Transfer / BD Reassignment / Host Reassignment
  app.post("/admin/agencies/transfer-owner", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (actorRole !== "SUPER_ADMIN") {
        return res.status(403).json({ success: false, message: "Super Admin verification required to transfer agency ownership." });
      }
      const { agencyId, newOwnerId, reason = "" } = req.body || {};
      if (!agencyId || !newOwnerId || !String(reason).trim()) {
        return res.status(400).json({ success: false, message: "agencyId, newOwnerId, and reason required." });
      }
      const agRef = db.collection("agencies").doc(agencyId);
      const [agSnap, newOwnerSnap] = await Promise.all([agRef.get(), db.collection("userProfiles").doc(newOwnerId).get()]);
      if (!agSnap.exists || !newOwnerSnap.exists) return res.status(404).json({ success: false, message: "Agency or target owner not found." });
      const prevOwnerId = agSnap.data().ownerId;

      const batch = db.batch();
      batch.update(agRef, {
        ownerId: newOwnerId,
        ownerName: newOwnerSnap.data().displayName || "Agency Owner",
        updatedAt: FieldValue.serverTimestamp()
      });
      batch.update(db.collection("userProfiles").doc(newOwnerId), {
        role: ["ADMIN", "SUPER_ADMIN"].includes(newOwnerSnap.data().role) ? newOwnerSnap.data().role : "AGENCY_OWNER",
        agencyId,
        updatedAt: FieldValue.serverTimestamp()
      });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "TRANSFER_AGENCY_OWNER",
        targetType: "AGENCY",
        targetId: agencyId,
        previousState: prevOwnerId,
        newState: newOwnerId,
        reason,
        summary: `Transferred ${agSnap.data().name} ownership`
      });
      await batch.commit();
      return res.json({ success: true, message: "Agency ownership transferred." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Ownership transfer failed." });
    }
  });

  app.post("/admin/bd/status", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Admin privileges required." });
      }
      const { bdUserId, status, reason = "" } = req.body || {};
      const nextStatus = String(status || "").toUpperCase();
      if (!bdUserId || !["ACTIVE", "SUSPENDED"].includes(nextStatus)) {
        return res.status(400).json({ success: false, message: "bdUserId and ACTIVE/SUSPENDED required." });
      }
      const batch = db.batch();
      batch.update(db.collection("businessDevelopers").doc(bdUserId), { status: nextStatus, updatedAt: FieldValue.serverTimestamp() });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: `BD_${nextStatus}`,
        targetType: "BD",
        targetId: bdUserId,
        newState: nextStatus,
        reason,
        summary: `BD ${bdUserId} set to ${nextStatus}`
      });
      await batch.commit();
      return res.json({ success: true, message: `BD status updated to ${nextStatus}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "BD status update failed." });
    }
  });

  app.post("/admin/bd/unassign", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Admin privileges required." });
      }
      const { agencyId, bdUserId } = req.body || {};
      if (!agencyId || !bdUserId) return res.status(400).json({ success: false, message: "agencyId and bdUserId required." });
      const batch = db.batch();
      batch.update(db.collection("bdAgencyAssignments").doc(`${bdUserId}_${agencyId}`), {
        status: "REMOVED",
        updatedAt: FieldValue.serverTimestamp()
      });
      batch.update(db.collection("agencies").doc(agencyId), { bdId: "", updatedAt: FieldValue.serverTimestamp() });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "UNASSIGN_BD",
        targetType: "AGENCY",
        targetId: agencyId,
        previousState: bdUserId,
        newState: "NONE",
        summary: `Removed BD ${bdUserId} from agency ${agencyId}`
      });
      await batch.commit();
      return res.json({ success: true, message: "BD unassigned from agency." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Unassign BD failed." });
    }
  });

  app.post("/admin/hosts/reassign-agency", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Admin privileges required." });
      }
      const { hostUserId, agencyId = "", reason = "" } = req.body || {};
      if (!hostUserId) return res.status(400).json({ success: false, message: "hostUserId required." });
      let agencyName = "";
      if (agencyId) {
        const agSnap = await db.collection("agencies").doc(agencyId).get();
        if (!agSnap.exists) return res.status(404).json({ success: false, message: "Target agency not found." });
        agencyName = agSnap.data().name || "";
      }
      const batch = db.batch();
      batch.update(db.collection("hostProfiles").doc(hostUserId), { agencyId, agencyName, updatedAt: FieldValue.serverTimestamp() });
      batch.update(db.collection("userProfiles").doc(hostUserId), { agencyId, updatedAt: FieldValue.serverTimestamp() });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "REASSIGN_HOST_AGENCY",
        targetType: "HOST",
        targetId: hostUserId,
        newState: agencyId || "INDEPENDENT",
        reason,
        summary: `Reassigned host ${hostUserId} to ${agencyName || "Independent"}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Host reassigned to ${agencyName || "Independent"}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Host reassignment failed." });
    }
  });

  // 6. Platform Settings (Super Admin ONLY)
  app.post("/admin/settings/update", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (actorRole !== "SUPER_ADMIN") {
        return res.status(403).json({ success: false, message: "Only Super Administrators can modify global settings." });
      }
      const s = req.body || {};
      const payload = {
        platformName: String(s.platformName || "Velora").slice(0, 40),
        appLogoUrl: String(s.appLogoUrl || "").slice(0, 500),
        appDescription: String(s.appDescription || "").slice(0, 240),
        supportEmail: String(s.supportEmail || "").slice(0, 120),
        privacyPolicyUrl: String(s.privacyPolicyUrl || "").slice(0, 300),
        termsUrl: String(s.termsUrl || "").slice(0, 300),
        maintenanceMode: Boolean(s.maintenanceMode),
        registrationEnabled: s.registrationEnabled !== false,
        roomCreationEnabled: s.roomCreationEnabled !== false,
        giftsEnabled: s.giftsEnabled !== false,
        vipEnabled: s.vipEnabled !== false,
        coinPackagesEnabled: s.coinPackagesEnabled !== false,
        notificationsEnabled: s.notificationsEnabled !== false,
        updatedBy: req.user.uid,
        updatedAt: FieldValue.serverTimestamp()
      };
      const batch = db.batch();
      batch.set(db.collection("platformSettings").doc("global"), payload, { merge: true });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "UPDATE_PLATFORM_SETTINGS",
        targetType: "SETTINGS",
        targetId: "global",
        newState: `maintenance=${payload.maintenanceMode}, reg=${payload.registrationEnabled}`,
        summary: "Updated global platform configuration"
      });
      await batch.commit();
      return res.json({ success: true, message: "Platform settings saved." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Settings update failed." });
    }
  });

  // 7. Admin Notification Broadcast Centre
  app.post("/admin/notifications/broadcast", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (!["SUPER_ADMIN", "ADMIN"].includes(actorRole)) {
        return res.status(403).json({ success: false, message: "Admin privileges required." });
      }
      const { title = "", body = "", category = "PLATFORM", audienceType = "ALL_USERS", targetRole = "", targetUserIds = [] } = req.body || {};
      if (!String(title).trim() || !String(body).trim()) {
        return res.status(400).json({ success: false, message: "Title and message body are required." });
      }
      let recipients = [];
      if (audienceType === "SELECTED_USERS" && Array.isArray(targetUserIds)) {
        recipients = targetUserIds.slice(0, 100);
      } else if (audienceType === "ROLE" && targetRole) {
        const snap = await db.collection("userProfiles").where("role", "==", targetRole).limit(200).get();
        recipients = snap.docs.map((d) => d.id);
      } else {
        const snap = await db.collection("userProfiles").limit(200).get();
        recipients = snap.docs.map((d) => d.id);
      }

      const batch = db.batch();
      recipients.forEach((uid) => {
        batch.set(db.collection("notifications").doc(), {
          userId: uid,
          title: String(title).trim().slice(0, 100),
          body: String(body).trim().slice(0, 300),
          type: String(category).slice(0, 40),
          readFlag: false,
          createdAt: FieldValue.serverTimestamp()
        });
      });
      batch.set(db.collection("adminNotifications").doc(), {
        title: String(title).trim().slice(0, 100),
        body: String(body).trim().slice(0, 300),
        category: String(category).slice(0, 40),
        audienceType: String(audienceType).slice(0, 40),
        targetRole: String(targetRole).slice(0, 40),
        targetUserIds: Array.isArray(targetUserIds) ? targetUserIds.slice(0, 100) : [],
        status: "SENT",
        recipientCount: recipients.length,
        createdBy: req.user.uid,
        createdAt: FieldValue.serverTimestamp()
      });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "BROADCAST_NOTIFICATION",
        targetType: audienceType,
        targetId: targetRole || "ALL",
        summary: `Sent '${String(title).slice(0, 60)}' to ${recipients.length} users`
      });
      await batch.commit();
      return res.json({ success: true, message: `Broadcast delivered to ${recipients.length} users.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Broadcast failed." });
    }
  });

  // 8. Audit Data Export Operations (Super Admin ONLY)
  app.post("/admin/exports/log", verifyAuth, async (req, res) => {
    try {
      const actorRole = await resolveRole(req.user);
      if (actorRole !== "SUPER_ADMIN") {
        return res.status(403).json({ success: false, message: "Only Super Administrators can export platform datasets." });
      }
      const { exportType = "USERS", recordCount = 0 } = req.body || {};
      const batch = db.batch();
      batch.set(db.collection("dataExports").doc(), {
        requestedBy: req.user.uid,
        exportType: String(exportType).toUpperCase().slice(0, 40),
        recordCount: Number(recordCount) || 0,
        privacyLevel: "PII_REDACTED",
        status: "COMPLETED",
        createdAt: FieldValue.serverTimestamp()
      });
      writeStructuredAudit(batch, {
        actorId: req.user.uid,
        actorRole,
        action: "EXPORT_DATASET",
        targetType: "EXPORT",
        targetId: String(exportType).toUpperCase(),
        summary: `Exported ${recordCount} ${exportType} records (PII redacted)`
      });
      await batch.commit();
      return res.json({ success: true, message: "Export logged to audit trail." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Export log failed." });
    }
  });
}

module.exports = { registerSuperAdminRoutes };
