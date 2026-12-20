"use strict";

/**
 * Phase 4 — Complete Host, Agency, Manager & Business Developer Backend Routes.
 * All role assignments, agency approvals, manager grants/revokes, BD assignments,
 * suspensions, restorations, and announcements execute strictly server-side with
 * Firebase ID token verification, RBAC checks, duplicate guards, and immutable audit logs.
 */
function registerBusinessRoutes(app, { db, admin, FieldValue, verifyAuth }) {
  const isBootstrapSuperAdmin = (user) =>
    user && user.email && user.email.toLowerCase() === "bofferlyofficial@gmail.com" && user.email_verified === true;

  async function getCallerRole(user) {
    if (isBootstrapSuperAdmin(user)) return "SUPER_ADMIN";
    const adminDoc = await db.collection("admins").doc(user.uid).get();
    if (adminDoc.exists) {
      return adminDoc.data().role === "SUPER_ADMIN" ? "SUPER_ADMIN" : "ADMIN";
    }
    const profDoc = await db.collection("userProfiles").doc(user.uid).get();
    return profDoc.exists ? String(profDoc.data().role || "USER") : "USER";
  }

  async function isAdminCaller(user) {
    const r = await getCallerRole(user);
    return r === "ADMIN" || r === "SUPER_ADMIN";
  }

  async function isAgencyOwnerOrManager(uid, agencyId) {
    if (!agencyId) return { ok: false, isOwner: false, isManager: false, agency: null };
    const agencySnap = await db.collection("agencies").doc(agencyId).get();
    if (!agencySnap.exists) return { ok: false, isOwner: false, isManager: false, agency: null };
    const agency = agencySnap.data();
    if (agency.ownerId === uid) return { ok: true, isOwner: true, isManager: false, agency };
    const mgrSnap = await db.collection("agencyManagers").doc(`${agencyId}_${uid}`).get();
    if (mgrSnap.exists && mgrSnap.data().status === "ACTIVE") {
      return { ok: true, isOwner: false, isManager: true, agency, manager: mgrSnap.data() };
    }
    return { ok: false, isOwner: false, isManager: false, agency };
  }

  function makeCode(prefix, seed) {
    const clean = String(seed || "").replace(/[^a-zA-Z0-9]/g, "").toUpperCase();
    const suffix = clean.length >= 6 ? clean.slice(0, 6) : Math.abs(String(seed).split("").reduce((a, c) => (a * 31 + c.charCodeAt(0)) | 0, 7)).toString().padStart(6, "0").slice(0, 6);
    return `${prefix}${suffix}`;
  }

  function logBusinessAudit(batch, { actorId, actorRole, agencyId = "", action, targetType, targetId, summary }) {
    batch.set(db.collection("businessAuditLogs").doc(), {
      actorId,
      actorRole,
      agencyId,
      action,
      targetType,
      targetId,
      summary: String(summary || "").slice(0, 300),
      createdAt: FieldValue.serverTimestamp()
    });
  }

  function pushNotification(batch, userId, title, body, type = "BUSINESS") {
    batch.set(db.collection("notifications").doc(), {
      userId,
      title: String(title).slice(0, 100),
      body: String(body).slice(0, 300),
      type,
      readFlag: false,
      createdAt: FieldValue.serverTimestamp()
    });
  }

  const FORBIDDEN_MGR_PERMS = new Set([
    "TRANSFER_OWNERSHIP",
    "SUPER_ADMIN_SETTINGS",
    "ACCESS_OTHER_AGENCIES",
    "MODIFY_PLATFORM_FINANCE"
  ]);

  // 1. Review Host Application (Admin OR target agency owner/manager)
  app.post("/business/host-applications/review", verifyAuth, async (req, res) => {
    try {
      const { applicationId, decision, rejectionReason = "" } = req.body || {};
      const nextStatus = String(decision || "").toUpperCase();
      if (!applicationId || !["UNDER_REVIEW", "APPROVED", "REJECTED", "SUSPENDED"].includes(nextStatus)) {
        return res.status(400).json({ success: false, message: "Valid applicationId and decision required." });
      }
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";

      const appRef = db.collection("hostApplications").doc(applicationId);
      const appSnap = await appRef.get();
      if (!appSnap.exists) return res.status(404).json({ success: false, message: "Application not found." });
      const appData = appSnap.data();

      let agencyOk = false;
      if (appData.agencyId) {
        const staff = await isAgencyOwnerOrManager(req.user.uid, appData.agencyId);
        agencyOk = staff.ok;
      }
      if (!isAdmin && !agencyOk) {
        return res.status(403).json({ success: false, message: "You are not authorized to review this application." });
      }
      if (nextStatus === "SUSPENDED" && !isAdmin) {
        return res.status(403).json({ success: false, message: "Only administrators can suspend hosts." });
      }

      const batch = db.batch();
      batch.update(appRef, {
        status: nextStatus,
        rejectionReason: nextStatus === "REJECTED" ? String(rejectionReason).slice(0, 240) : "",
        reviewedBy: req.user.uid,
        updatedAt: FieldValue.serverTimestamp()
      });

      const profRef = db.collection("userProfiles").doc(appData.userId);
      const profSnap = await profRef.get();
      const profData = profSnap.exists ? profSnap.data() : {};

      if (nextStatus === "APPROVED") {
        const hostCode = makeCode("HS", appData.userId);
        if (profSnap.exists && !["ADMIN", "SUPER_ADMIN", "MODERATOR", "AGENCY_OWNER", "BD"].includes(profData.role)) {
          batch.update(profRef, {
            role: "HOST",
            hostApproved: true,
            ...(appData.agencyId ? { agencyId: appData.agencyId } : {}),
            updatedAt: FieldValue.serverTimestamp()
          });
        } else if (profSnap.exists) {
          batch.update(profRef, { hostApproved: true, updatedAt: FieldValue.serverTimestamp() });
        }
        batch.set(db.collection("hostProfiles").doc(appData.userId), {
          userId: appData.userId,
          hostCode,
          displayName: appData.displayName || profData.displayName || "Host",
          username: appData.username || profData.username || "",
          avatarUrl: appData.avatarUrl || profData.avatarUrl || "",
          country: appData.country || profData.country || "Global",
          language: appData.language || profData.language || "English",
          agencyId: appData.agencyId || "",
          agencyName: appData.agencyName || "",
          status: "ACTIVE",
          hostLevel: Number(profData.level || 1),
          approvedAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        if (appData.agencyId) {
          const memberId = `${appData.agencyId}_${appData.userId}`;
          const memberRef = db.collection("agencyMembers").doc(memberId);
          const existingMem = await memberRef.get();
          if (!existingMem.exists || existingMem.data().status !== "ACTIVE") {
            batch.set(memberRef, {
              agencyId: appData.agencyId,
              agencyName: appData.agencyName || "",
              userId: appData.userId,
              displayName: appData.displayName || "Host",
              username: appData.username || "",
              avatarUrl: appData.avatarUrl || "",
              hostCode,
              memberRole: "HOST",
              status: "ACTIVE",
              activeThisMonth: false,
              recruitedById: req.user.uid,
              joinedAt: FieldValue.serverTimestamp(),
              updatedAt: FieldValue.serverTimestamp()
            }, { merge: true });
            batch.update(db.collection("agencies").doc(appData.agencyId), {
              memberCount: FieldValue.increment(1),
              updatedAt: FieldValue.serverTimestamp()
            });
          }
        }
      } else if (nextStatus === "SUSPENDED") {
        batch.update(db.collection("hostProfiles").doc(appData.userId), { status: "SUSPENDED", updatedAt: FieldValue.serverTimestamp() });
        if (profSnap.exists) batch.update(profRef, { hostApproved: false, updatedAt: FieldValue.serverTimestamp() });
      }

      pushNotification(
        batch,
        appData.userId,
        `Host Application ${nextStatus.replace("_", " ")}`,
        nextStatus === "REJECTED" && rejectionReason
          ? `Reason: ${rejectionReason}`
          : `Your Velora host application status is now ${nextStatus}.`,
        "HOST_APPLICATION"
      );
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId: appData.agencyId || "",
        action: `HOST_APP_${nextStatus}`,
        targetType: "HOST_APPLICATION",
        targetId: applicationId,
        summary: `${appData.displayName} marked ${nextStatus}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Host application marked ${nextStatus}.` });
    } catch (err) {
      console.error("host-app review error:", err);
      return res.status(500).json({ success: false, message: err.message || "Review failed." });
    }
  });

  // 2. Review Agency Application (Admin only)
  app.post("/business/agency-applications/review", verifyAuth, async (req, res) => {
    try {
      if (!(await isAdminCaller(req.user))) {
        return res.status(403).json({ success: false, message: "Only administrators can review agency applications." });
      }
      const callerRole = await getCallerRole(req.user);
      const { applicationId, decision, rejectionReason = "" } = req.body || {};
      const nextStatus = String(decision || "").toUpperCase();
      if (!applicationId || !["UNDER_REVIEW", "APPROVED", "REJECTED", "SUSPENDED"].includes(nextStatus)) {
        return res.status(400).json({ success: false, message: "Valid applicationId and decision required." });
      }
      const appRef = db.collection("agencyApplications").doc(applicationId);
      const appSnap = await appRef.get();
      if (!appSnap.exists) return res.status(404).json({ success: false, message: "Agency application not found." });
      const data = appSnap.data();

      const batch = db.batch();
      const agencyCode = data.agencyCode || makeCode("AG", applicationId);
      batch.update(appRef, {
        status: nextStatus,
        agencyCode,
        rejectionReason: nextStatus === "REJECTED" ? String(rejectionReason).slice(0, 240) : "",
        reviewedBy: req.user.uid,
        updatedAt: FieldValue.serverTimestamp()
      });

      if (nextStatus === "APPROVED") {
        const agencyRef = db.collection("agencies").doc();
        batch.set(agencyRef, {
          agencyCode,
          ownerId: data.ownerId,
          ownerName: data.ownerName || "Agency Owner",
          name: data.agencyName,
          description: data.description,
          logoUrl: data.logoUrl || "",
          region: data.region || "Global",
          country: data.country || "Global",
          contactDetails: data.contactDetails || data.contactNote || "",
          businessInfo: data.businessInfo || "",
          bdId: data.recommendedByBdId || "",
          status: "ACTIVE",
          memberCount: 0,
          activeHostCount: 0,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp()
        });
        const ownerRef = db.collection("userProfiles").doc(data.ownerId);
        const ownerSnap = await ownerRef.get();
        if (ownerSnap.exists && !["ADMIN", "SUPER_ADMIN"].includes(ownerSnap.data().role)) {
          batch.update(ownerRef, { role: "AGENCY_OWNER", agencyId: agencyRef.id, updatedAt: FieldValue.serverTimestamp() });
        }
        if (data.recommendedByBdId) {
          batch.set(db.collection("bdAgencyAssignments").doc(`${data.recommendedByBdId}_${agencyRef.id}`), {
            bdId: data.recommendedByBdId,
            bdName: "",
            agencyId: agencyRef.id,
            agencyName: data.agencyName,
            assignedByAdminId: req.user.uid,
            status: "ACTIVE",
            assignedAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp()
          });
        }
      }

      pushNotification(
        batch,
        data.ownerId,
        `Agency Application ${nextStatus}`,
        nextStatus === "REJECTED" && rejectionReason
          ? `Reason: ${rejectionReason}`
          : `${data.agencyName} status is now ${nextStatus}.`,
        "AGENCY_APPLICATION"
      );
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        action: `AGENCY_APP_${nextStatus}`,
        targetType: "AGENCY_APPLICATION",
        targetId: applicationId,
        summary: `${data.agencyName} (${agencyCode}) marked ${nextStatus}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Agency application marked ${nextStatus}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Agency review failed." });
    }
  });

  // 3. Recruit Host into Agency (Agency Owner, Manager, or Admin)
  app.post("/business/agencies/recruit", verifyAuth, async (req, res) => {
    try {
      const { agencyId, targetUserId, note = "" } = req.body || {};
      if (!agencyId || !targetUserId) {
        return res.status(400).json({ success: false, message: "agencyId and targetUserId required." });
      }
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";
      const staff = await isAgencyOwnerOrManager(req.user.uid, agencyId);
      if (!isAdmin && !staff.ok) {
        return res.status(403).json({ success: false, message: "Not authorized to recruit for this agency." });
      }
      const memberId = `${agencyId}_${targetUserId}`;
      const memberRef = db.collection("agencyMembers").doc(memberId);
      const [existingMem, targetSnap] = await Promise.all([memberRef.get(), db.collection("userProfiles").doc(targetUserId).get()]);
      if (!targetSnap.exists) return res.status(404).json({ success: false, message: "Target user not found." });
      if (existingMem.exists && existingMem.data().status === "ACTIVE") {
        return res.status(409).json({ success: false, message: "User is already an active member of this agency." });
      }
      const target = targetSnap.data();
      const batch = db.batch();
      const hostCode = makeCode("HS", targetUserId);
      batch.set(memberRef, {
        agencyId,
        agencyName: staff.agency?.name || "",
        userId: targetUserId,
        displayName: target.displayName || "Member",
        username: target.username || "",
        avatarUrl: target.avatarUrl || "",
        hostCode,
        memberRole: target.hostApproved ? "HOST" : "AGENCY_MEMBER",
        status: "ACTIVE",
        activeThisMonth: false,
        recruitedById: req.user.uid,
        joinedAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      batch.update(db.collection("agencies").doc(agencyId), {
        memberCount: FieldValue.increment(1),
        updatedAt: FieldValue.serverTimestamp()
      });
      batch.set(db.collection("recruitmentRecords").doc(), {
        agencyId,
        recruiterId: req.user.uid,
        recruiterRole: isAdmin ? callerRole : staff.isOwner ? "AGENCY_OWNER" : "AGENCY_MANAGER",
        targetUserId,
        targetName: target.displayName || "Member",
        recruitType: "HOST",
        status: "JOINED",
        note: String(note).slice(0, 200),
        createdAt: FieldValue.serverTimestamp()
      });
      if (!["ADMIN", "SUPER_ADMIN", "MODERATOR", "AGENCY_OWNER", "AGENCY_MANAGER", "BD", "HOST"].includes(target.role)) {
        batch.update(db.collection("userProfiles").doc(targetUserId), {
          role: "AGENCY_MEMBER",
          agencyId,
          updatedAt: FieldValue.serverTimestamp()
        });
      }
      pushNotification(batch, targetUserId, "Joined Agency", `You were added to ${staff.agency?.name || "an agency"}.`, "AGENCY");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "RECRUIT_HOST",
        targetType: "USER",
        targetId: targetUserId,
        summary: `Added ${target.displayName} to ${staff.agency?.name || agencyId}`
      });
      await batch.commit();
      return res.json({ success: true, message: `${target.displayName} recruited into agency.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Recruitment failed." });
    }
  });

  // 4. Remove Agency Member (Owner, Manager, or Admin)
  app.post("/business/agencies/remove-member", verifyAuth, async (req, res) => {
    try {
      const { agencyId, targetUserId, reason = "" } = req.body || {};
      if (!agencyId || !targetUserId) {
        return res.status(400).json({ success: false, message: "agencyId and targetUserId required." });
      }
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";
      const staff = await isAgencyOwnerOrManager(req.user.uid, agencyId);
      if (!isAdmin && !staff.ok) {
        return res.status(403).json({ success: false, message: "Not authorized to remove members from this agency." });
      }
      const memberRef = db.collection("agencyMembers").doc(`${agencyId}_${targetUserId}`);
      const memSnap = await memberRef.get();
      if (!memSnap.exists || memSnap.data().status !== "ACTIVE") {
        return res.status(404).json({ success: false, message: "Active agency membership not found." });
      }
      const batch = db.batch();
      batch.update(memberRef, { status: "REMOVED", updatedAt: FieldValue.serverTimestamp() });
      batch.update(db.collection("agencies").doc(agencyId), {
        memberCount: FieldValue.increment(-1),
        updatedAt: FieldValue.serverTimestamp()
      });
      pushNotification(batch, targetUserId, "Agency Membership Ended", reason || `Removed from ${staff.agency?.name || "agency"}.`, "AGENCY");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "REMOVE_MEMBER",
        targetType: "USER",
        targetId: targetUserId,
        summary: reason || `Removed ${targetUserId} from agency`
      });
      await batch.commit();
      return res.json({ success: true, message: "Member removed from agency." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Removal failed." });
    }
  });

  // 5. Assign Agency Manager (Strictly Agency Owner or Admin — never another manager!)
  app.post("/business/agencies/managers/assign", verifyAuth, async (req, res) => {
    try {
      const { agencyId, targetUserId, permissions = [] } = req.body || {};
      if (!agencyId || !targetUserId) {
        return res.status(400).json({ success: false, message: "agencyId and targetUserId required." });
      }
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";
      const agencySnap = await db.collection("agencies").doc(agencyId).get();
      if (!agencySnap.exists) return res.status(404).json({ success: false, message: "Agency not found." });
      const agency = agencySnap.data();
      if (!isAdmin && agency.ownerId !== req.user.uid) {
        return res.status(403).json({ success: false, message: "Only the agency owner or an admin can assign managers." });
      }
      const targetSnap = await db.collection("userProfiles").doc(targetUserId).get();
      if (!targetSnap.exists) return res.status(404).json({ success: false, message: "Target user not found." });
      const safePerms = (Array.isArray(permissions) && permissions.length ? permissions : ["VIEW_HOSTS", "REVIEW_APPS", "RECRUIT", "VIEW_REPORTS", "MANAGE_TASKS"])
        .map((p) => String(p).toUpperCase())
        .filter((p) => !FORBIDDEN_MGR_PERMS.has(p));

      const batch = db.batch();
      batch.set(db.collection("agencyManagers").doc(`${agencyId}_${targetUserId}`), {
        agencyId,
        agencyName: agency.name,
        userId: targetUserId,
        displayName: targetSnap.data().displayName || "Manager",
        avatarUrl: targetSnap.data().avatarUrl || "",
        assignedByOwnerId: agency.ownerId,
        permissions: safePerms,
        status: "ACTIVE",
        assignedAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      if (!["ADMIN", "SUPER_ADMIN", "AGENCY_OWNER", "BD"].includes(targetSnap.data().role)) {
        batch.update(db.collection("userProfiles").doc(targetUserId), {
          role: "AGENCY_MANAGER",
          agencyId,
          updatedAt: FieldValue.serverTimestamp()
        });
      }
      pushNotification(batch, targetUserId, "Agency Manager Appointed", `You are now a manager for ${agency.name}.`, "AGENCY");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "ASSIGN_MANAGER",
        targetType: "USER",
        targetId: targetUserId,
        summary: `Assigned manager ${targetSnap.data().displayName} to ${agency.name}`
      });
      await batch.commit();
      return res.json({ success: true, message: "Manager assigned successfully." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Assign manager failed." });
    }
  });

  // 6. Revoke Agency Manager (Owner or Admin only)
  app.post("/business/agencies/managers/revoke", verifyAuth, async (req, res) => {
    try {
      const { agencyId, targetUserId } = req.body || {};
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";
      const agencySnap = await db.collection("agencies").doc(agencyId).get();
      if (!agencySnap.exists) return res.status(404).json({ success: false, message: "Agency not found." });
      if (!isAdmin && agencySnap.data().ownerId !== req.user.uid) {
        return res.status(403).json({ success: false, message: "Only the agency owner or an admin can revoke managers." });
      }
      const batch = db.batch();
      batch.update(db.collection("agencyManagers").doc(`${agencyId}_${targetUserId}`), {
        status: "REVOKED",
        updatedAt: FieldValue.serverTimestamp()
      });
      pushNotification(batch, targetUserId, "Manager Access Revoked", `Your manager permissions for ${agencySnap.data().name} were revoked.`, "AGENCY");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "REVOKE_MANAGER",
        targetType: "USER",
        targetId: targetUserId,
        summary: `Revoked manager ${targetUserId}`
      });
      await batch.commit();
      return res.json({ success: true, message: "Manager permissions revoked." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Revoke failed." });
    }
  });

  // 7. Register / Promote Business Developer (Admin only)
  app.post("/business/bd/register", verifyAuth, async (req, res) => {
    try {
      if (!(await isAdminCaller(req.user))) {
        return res.status(403).json({ success: false, message: "Only administrators can appoint Business Developers." });
      }
      const callerRole = await getCallerRole(req.user);
      const { targetUserId, country = "Global", contactInfo = "" } = req.body || {};
      const profSnap = await db.collection("userProfiles").doc(targetUserId).get();
      if (!profSnap.exists) return res.status(404).json({ success: false, message: "User profile not found." });
      const p = profSnap.data();
      const bdCode = makeCode("BD", targetUserId);
      const batch = db.batch();
      batch.set(db.collection("businessDevelopers").doc(targetUserId), {
        userId: targetUserId,
        bdCode,
        displayName: p.displayName || "BD",
        avatarUrl: p.avatarUrl || "",
        country,
        contactInfo: String(contactInfo).slice(0, 160),
        status: "ACTIVE",
        assignedAgenciesCount: 0,
        totalRecruitedAgencies: 0,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      }, { merge: true });
      if (!["ADMIN", "SUPER_ADMIN"].includes(p.role)) {
        batch.update(db.collection("userProfiles").doc(targetUserId), { role: "BD", updatedAt: FieldValue.serverTimestamp() });
      }
      pushNotification(batch, targetUserId, "BD Role Activated", `Your Business Developer ID is ${bdCode}.`, "BUSINESS");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        action: "APPOINT_BD",
        targetType: "BD",
        targetId: targetUserId,
        summary: `Appointed ${p.displayName} as BD (${bdCode})`
      });
      await batch.commit();
      return res.json({ success: true, message: `Promoted ${p.displayName} to BD (${bdCode}).` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "BD registration failed." });
    }
  });

  // 8. Assign BD to Agency (Admin only)
  app.post("/business/agencies/assign-bd", verifyAuth, async (req, res) => {
    try {
      if (!(await isAdminCaller(req.user))) {
        return res.status(403).json({ success: false, message: "Only administrators can assign BDs." });
      }
      const callerRole = await getCallerRole(req.user);
      const { agencyId, bdUserId } = req.body || {};
      if (!agencyId || !bdUserId) return res.status(400).json({ success: false, message: "agencyId and bdUserId required." });
      const [agencySnap, bdSnap] = await Promise.all([
        db.collection("agencies").doc(agencyId).get(),
        db.collection("businessDevelopers").doc(bdUserId).get()
      ]);
      if (!agencySnap.exists) return res.status(404).json({ success: false, message: "Agency not found." });
      const bdName = bdSnap.exists ? bdSnap.data().displayName || "BD" : "BD";
      const agency = agencySnap.data();
      const assignRef = db.collection("bdAgencyAssignments").doc(`${bdUserId}_${agencyId}`);
      const batch = db.batch();
      batch.set(assignRef, {
        bdId: bdUserId,
        bdName,
        agencyId,
        agencyName: agency.name,
        assignedByAdminId: req.user.uid,
        status: "ACTIVE",
        assignedAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      batch.update(db.collection("agencies").doc(agencyId), { bdId: bdUserId, updatedAt: FieldValue.serverTimestamp() });
      if (bdSnap.exists) {
        batch.update(db.collection("businessDevelopers").doc(bdUserId), {
          assignedAgenciesCount: FieldValue.increment(1),
          updatedAt: FieldValue.serverTimestamp()
        });
      }
      pushNotification(batch, bdUserId, "New Agency Assigned", `You are now assigned to ${agency.name}.`, "BUSINESS");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "ASSIGN_BD",
        targetType: "AGENCY",
        targetId: agencyId,
        summary: `Assigned BD ${bdUserId} to ${agency.name}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Assigned BD to ${agency.name}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Assign BD failed." });
    }
  });

  // 9. Suspend / Restore Agency or Account (Admin only)
  app.post("/business/agencies/suspend", verifyAuth, async (req, res) => {
    try {
      if (!(await isAdminCaller(req.user))) {
        return res.status(403).json({ success: false, message: "Admin required." });
      }
      const callerRole = await getCallerRole(req.user);
      const { agencyId, suspend = true, reason = "" } = req.body || {};
      const newStatus = suspend ? "SUSPENDED" : "ACTIVE";
      const batch = db.batch();
      batch.update(db.collection("agencies").doc(agencyId), { status: newStatus, updatedAt: FieldValue.serverTimestamp() });
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: suspend ? "SUSPEND_AGENCY" : "RESTORE_AGENCY",
        targetType: "AGENCY",
        targetId: agencyId,
        summary: reason || `Agency set to ${newStatus}`
      });
      await batch.commit();
      return res.json({ success: true, message: `Agency status updated to ${newStatus}.` });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Status change failed." });
    }
  });

  app.post("/business/accounts/restore", verifyAuth, async (req, res) => {
    try {
      if (!(await isAdminCaller(req.user))) {
        return res.status(403).json({ success: false, message: "Admin required." });
      }
      const callerRole = await getCallerRole(req.user);
      const { targetUserId, agencyId = "" } = req.body || {};
      const batch = db.batch();
      batch.update(db.collection("userProfiles").doc(targetUserId), {
        profileVisible: true,
        updatedAt: FieldValue.serverTimestamp()
      });
      const hostRef = db.collection("hostProfiles").doc(targetUserId);
      if ((await hostRef.get()).exists) {
        batch.update(hostRef, { status: "ACTIVE", updatedAt: FieldValue.serverTimestamp() });
      }
      if (agencyId) {
        batch.update(db.collection("agencies").doc(agencyId), { status: "ACTIVE", updatedAt: FieldValue.serverTimestamp() });
      }
      pushNotification(batch, targetUserId, "Account Restored", "Your Velora business access has been restored.", "BUSINESS");
      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId,
        action: "RESTORE_ACCOUNT",
        targetType: "USER",
        targetId: targetUserId,
        summary: `Restored account ${targetUserId}`
      });
      await batch.commit();
      return res.json({ success: true, message: "Account restored." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Restore failed." });
    }
  });

  // 10. Business Announcements (Admin, Agency Owner/Manager, or BD)
  app.post("/business/announcements/send", verifyAuth, async (req, res) => {
    try {
      const { audienceType = "AGENCY_HOSTS", targetAgencyId = "", title = "", body = "" } = req.body || {};
      if (!title.trim() || !body.trim()) {
        return res.status(400).json({ success: false, message: "Title and message body are required." });
      }
      const callerRole = await getCallerRole(req.user);
      const isAdmin = callerRole === "ADMIN" || callerRole === "SUPER_ADMIN";
      const staff = targetAgencyId ? await isAgencyOwnerOrManager(req.user.uid, targetAgencyId) : { ok: false };
      if (!isAdmin && !staff.ok && callerRole !== "BD") {
        return res.status(403).json({ success: false, message: "Not authorized to send this business announcement." });
      }
      const profSnap = await db.collection("userProfiles").doc(req.user.uid).get();
      const senderName = profSnap.exists ? profSnap.data().displayName || "Team" : "Team";
      const batch = db.batch();
      batch.set(db.collection("businessAnnouncements").doc(), {
        senderId: req.user.uid,
        senderName,
        senderRole: callerRole,
        audienceType,
        targetAgencyId,
        title: title.trim().slice(0, 100),
        body: body.trim().slice(0, 500),
        createdAt: FieldValue.serverTimestamp()
      });

      if (targetAgencyId) {
        const membersSnap = await db.collection("agencyMembers")
          .where("agencyId", "==", targetAgencyId)
          .where("status", "==", "ACTIVE")
          .limit(50)
          .get();
        membersSnap.docs.forEach((doc) => {
          pushNotification(batch, doc.data().userId, title.trim(), body.trim(), "ANNOUNCEMENT");
        });
      }

      logBusinessAudit(batch, {
        actorId: req.user.uid,
        actorRole: callerRole,
        agencyId: targetAgencyId,
        action: "SEND_ANNOUNCEMENT",
        targetType: audienceType,
        targetId: targetAgencyId || "ALL",
        summary: title.trim()
      });
      await batch.commit();
      return res.json({ success: true, message: "Announcement delivered." });
    } catch (err) {
      return res.status(500).json({ success: false, message: err.message || "Announcement failed." });
    }
  });
}

module.exports = { registerBusinessRoutes };
