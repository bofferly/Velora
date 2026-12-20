# Velora Backend Cloud Functions

These Cloud Functions handle privileged operations that **must never** execute on Android clients:

1. `POST /rooms/verify-access` — checks room status, ban list, and salted SHA-256 room password hash.
2. `POST /livekit/token` — verifies Firebase ID token, room status, bans, password, and occupied seat grant, then mints a short-lived LiveKit WebRTC `AccessToken`.
3. `POST /gifts/send` — atomically deducts coins, credits the recipient wallet, updates `giftsReceivedCount`, XP/levels, monthly leaderboards, notifications, suspicious activity flags, writes immutable ledger entries, and broadcasts a `GIFT` message with `animationTier`/`soundEffectKey` into the live room.
4. `cleanupAbandonedRooms` — closes stale rooms whose `lastHeartbeatAt` is older than 15 minutes.
5. **Phase 3 Economy Endpoints (`economy.js`)**:
   - `GET /wallet/balance`, `GET /wallet/transactions` — read-only wallet & ledger endpoints.
   - `POST /billing/purchase` — creates a `PENDING` purchase intent record.
   - `POST /billing/verify` — verifies a Google Play one-time coin purchase token via the **official Google Play Developer API**, guards against duplicate tokens, credits coins + bonus atomically, and writes immutable ledger entries.
   - `POST /billing/verify-vip` — verifies a Google Play VIP subscription token and activates/extends `vipMemberships` + `vipHistory`.
   - `POST /vip/redeem` — atomically redeems a VIP tier using coin balance.
   - `POST /wallet/credit`, `POST /wallet/debit`, `POST /admin/reconcile-wallet` — Super Admin–only audited adjustments & ledger reconciliation.
   - `POST /wallet/transfer-promo` — Admin promotional bonus credit tied to a `promoCampaigns` doc.
   - `POST /rewards/claim` — idempotent daily mission bonus claim.
   - `expireVipMemberships` — scheduled job resetting expired VIP memberships to `NONE`.
6. **Phase 4 Business Ecosystem Endpoints (`business.js`)**:
   - `POST /business/host-applications/review` — Admin or target agency owner/manager reviews host application (`UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SUSPENDED`), creates `hostProfiles`/`agencyMembers`, notifies applicant, logs `businessAuditLogs`.
   - `POST /business/agency-applications/review` — Admin-only agency registration review; provisions `agencies` doc with `AGxxxxxx`, promotes owner to `AGENCY_OWNER`, auto-assigns recommending BD if present.
   - `POST /business/agencies/recruit` / `remove-member` — Owner/manager/admin host recruitment & removal with duplicate guard and `recruitmentRecords`.
   - `POST /business/agencies/managers/assign` / `revoke` — Owner/admin only manager delegation (strips forbidden permissions: `TRANSFER_OWNERSHIP`, `SUPER_ADMIN_SETTINGS`, `ACCESS_OTHER_AGENCIES`, `MODIFY_PLATFORM_FINANCE`).
   - `POST /business/bd/register` / `POST /business/agencies/assign-bd` — Admin-only BD appointment (`BDxxxxxx`) and agency scoping.
   - `POST /business/agencies/suspend` / `POST /business/accounts/restore` — Admin-only suspension & restoration.
   - `POST /business/announcements/send` — Scoped announcements pushing `notifications` to active agency members.
7. **Phase 5 Super Admin Control Endpoints (`superAdmin.js`)**:
   - `POST /admin/roles/assign` — Guarded role assignment (blocks self-escalation, restricts `ADMIN`/`SUPER_ADMIN` to Super Admin, updates `/admins` registry, logs before/after state).
   - `POST /admin/users/action` — Audited `SUSPEND`, `RESTORE`, `RESTRICT`, or `VERIFY` user actions.
   - `POST /admin/finance/reverse` — Super Admin–only compensating ledger reversal (`rev_<txId>`); never overwrites original transaction history.
   - `POST /admin/moderation/update-report` — Moderator/Admin/Super Admin report triage (`OPEN`, `IN_REVIEW`, `ESCALATED`, `RESOLVED`, `CLOSED`) with notes and resolution action.
   - `POST /admin/agencies/transfer-owner` — Super Admin–only ownership transfer with role sync and audit trail.
   - `POST /admin/bd/status` & `POST /admin/bd/unassign` — BD status toggles and agency unassignment.
   - `POST /admin/hosts/reassign-agency` — Audited host agency transfer.
   - `POST /admin/settings/update` — Super Admin–only global `platformSettings` configuration & feature toggles.
   - `POST /admin/notifications/broadcast` — Categorized broadcast announcements (`ALL_USERS`, `ROLE`, `SELECTED_USERS`).
   - `POST /admin/exports/log` — Super Admin–only audit log entry for PII-redacted CSV exports.


## Configuration & Deployment

1. Install dependencies:
   ```bash
   cd functions && npm install
   ```
2. Configure server-side secrets (never commit these or place them in Android source code):
   ```bash
   firebase functions:secrets:set LIVEKIT_API_KEY
   firebase functions:secrets:set LIVEKIT_API_SECRET
   firebase functions:secrets:set GOOGLE_PLAY_SERVICE_ACCOUNT_JSON
   ```
3. Set environment variables (`LIVEKIT_URL`, `FIRESTORE_DATABASE_ID`, `ANDROID_PACKAGE_NAME=com.aistudio.velora.kqvzmp`) in Cloud Functions config / `.env.<projectId>`.
4. Deploy:
   ```bash
   firebase deploy --only functions
   ```
5. Copy the deployed HTTPS base URL (`https://europe-west1-gen-lang-client-0417302330.cloudfunctions.net/api/`) into `VELORA_BACKEND_BASE_URL` in the AI Studio Secrets panel (and optionally `LIVEKIT_SERVER_URL=wss://your-project.livekit.cloud`).
6. In Google Play Console, publish your in-app coin SKUs and VIP subscription SKUs matching the `playProductId` values configured in Admin → Economy, link your Play Developer API service account with `View financial data` / `Manage orders` permissions, and test with license-tester accounts before production launch.
