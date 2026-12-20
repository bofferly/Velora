# Velora — Development Status

Brand: **Velora** (`com.aistudio.velora.kqvzmp`)
Firebase Project: `gen-lang-client-0417302330`
Named Firestore Database: `ai-studio-android-velora-992f40f2-1fcd-4995-8793-f36b8b780b1a`

## Phase 1 & Luxury Home (Implemented)
- **Luxury 3D Glassmorphism Design System**: Custom obsidian/midnight-purple/champagne-gold/rose theme, light Velvet Pearl mode, bundled local Google Fonts (`Outfit`, `Plus Jakarta Sans`, `Space Grotesk`), adaptive launcher icon, hero/room/rewards artwork.
- **Authentication & Privacy Isolation**: Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` + silent `GetGoogleIdOption`), Profile Setup gate (`ProfileSetupScreen`), isolated `/users/{uid}` (PII) vs `/userProfiles/{uid}` (public profile).
- **Home Screen**: Greeting header, numeric ID, formatted coin balance pill + vault telemetry strip, bespoke Daily Rewards banner backed by Firestore `dailyTasks`, featured live voice rooms carousel with animated soundwave indicators, ranked Popular Hosts carousel, and category chips.
- **Discover, Messages, Profile, Economy & Business Workspaces**: Search/filter discovery, DMs/friend requests/alerts, Host/Agency/BD/Admin workspaces, read-only Wallet/Gift Store/VIP/Daily Tasks/Leaderboards.

## Phase 2 — Complete Live Voice Room System (Implemented)
- **Live Room Discovery (`LiveListScreen`)**: Real-time Firestore active rooms list, search by title/host/room code/ID, `All` / `Trending` / `Recommended` tabs, category chips, Language & Country filter dialog, Join by Room ID/Code dialog, privacy lock & room code badges.
- **Room Creation (`CreateRoomScreen`)**: Cover selector, title, description, announcement, category, 8 or 16 mic seats, language, country, private toggle with optional password (salted SHA-256 hash stored privately in `/liveRooms/{roomId}/secrets/access`), duplicate-submit guard.
- **LiveKit Android SDK Integration (`LiveAudioEngine`)**: Official `io.livekit:livekit-android:2.31.0` SDK integrated (`LiveKit.create`, `room.connect`, `room.events`, `setMicrophoneEnabled`, `ActiveSpeakersChanged`, reconnection, `AudioOutputRoute` Speaker/Earpiece management), plus honest local `AudioRecord` RMS amplitude monitoring fallback when the LiveKit token server isn't configured yet. **No synthetic/fake voice connections or client-side secrets.**
- **Live Voice Room Interface (`LiveRoomScreen` + `LiveRoomComponents`)**:
  - Header with room name, copyable unique Room Code (`VLxxxxx`), host info, participant count, Share Room dialog (`velora://room/{roomId}` deep link + `ACTION_SEND`), and More/Exit controls.
  - 8-seat and 16-seat grid with atomic Firestore `runTransaction` seat claiming (race-condition safe), lock/unlock seats, host/mod badges, loading spinners, pending mic request & cancel support.
  - **Host & Moderator Control Sheet**: Participants list, pending mic requests (approve/reject), assign/remove moderators, ban/unban users, announcement update (posts `SYSTEM` banner), close room, append-only `RoomModerationAction` audit log.
  - **Real-Time Chat & Moderation**: Sender avatars, timestamps, auto-scroll, quick emoji bar, host announcements, client rate-limiting (1.2s cooldown), blocked-user filtering, tap-to-report/block message dialog.
  - **Live Gift Integration**: In-room Gift Store bottom sheet connected to existing Firestore `gifts` catalog & `Wallet`, recipient selector, atomic server-side submission boundary (`POST /gifts/send`), and animated floating `GiftAnimationOverlay` for `GIFT` events.
  - **Lifecycle & Deep Links**: `joinRoom` / `leaveRoom` / 60s heartbeat updates, automatic seat release on exit, `BackHandler` cleanup, and `velora://room/{roomId}` intent filter registered in `AndroidManifest.xml`.
- **Database & Security Rules (`firestore.rules`, `firebase-blueprint.json`)**:
  - Added `RoomParticipant`, `RoomModerationAction`, `RoomBan`, and private `secrets/access` password hash subcollections; extended `LiveRoom` (`roomCode`, `passwordProtected`, `lastHeartbeatAt`), `RoomSeat` (`locked`), `RoomSeatRequest` (`CANCELLED`), and `RoomMessage` (gift metadata).
  - Rules enforce ban checks, staff-only lock/ban/moderation/announcement actions, `CANCELLED` self-cancellation, locked seat protection, and server-only `GIFT` writes.
- **Trusted Backend Scaffolding (`/functions/`)**:
  - Node.js 20 Cloud Functions (`index.js`, `package.json`, `README.md`) implementing `POST /rooms/verify-access`, `POST /livekit/token` (using `livekit-server-sdk` + server secrets), `POST /gifts/send` (atomic Firestore transaction), and scheduled `cleanupAbandonedRooms`.

## External Configuration Required Before Live Multi-Device Voice
Multi-device WebRTC voice and coin-deducting gifts **cannot** be claimed complete until deployed and tested on two separate physical Android devices:
1. Deploy `/functions/` (`cd functions && npm install && firebase deploy --only functions`) with server secrets `LIVEKIT_API_KEY`, `LIVEKIT_API_SECRET`, and env var `LIVEKIT_URL`.
2. Add the deployed HTTPS endpoint as `VELORA_BACKEND_BASE_URL` (and optionally `LIVEKIT_SERVER_URL`) in the AI Studio Secrets panel.
3. Verify live audio, muting, seat requests, gifts, leave, and close scenarios across two separate Android devices.
4. For JS rules tests: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` (`node` CLI is not installed in this container).

## Phase 3 — Complete Virtual Economy System (Implemented)
- **Central Wallet (`WalletScreen`)**: Bespoke coin vault hero banner (`img_wallet_vault_coins_1797803352417`), available balance + promo bonus, telemetry grid (Purchased, Received, Total Spent, Gift Spend Mo), live Google Play Billing status card, Restore Purchases action, 2-column configurable coin packages with live localized Play Store pricing, Play purchase records, and tabbed immutable ledger (`All`, `Top-ups`, `Gifts`).
- **Google Play Billing Library 9.2.1 (`VeloraBillingManager`)**: Real Play Billing client using `PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build()` and `QueryProductDetailsResult`. Every `PURCHASED` token is verified by the trusted backend **before** calling `consumeAsync` / `acknowledgePurchase`. No fake payments or client-side coin credits.
- **Virtual Gift Store & In-Room Gifting (`GiftStoreScreen`, `LiveRoomComponents`)**: 7 categories (`Popular`, `Basic`, `Premium`, `Luxury`, `Romantic`, `Celebration`, `Special Events`), Coil artwork previews, animation tier badges, preview modal, in-room quantity selector (`1×`/`5×`/`10×`/`25×`), total cost, insufficient balance Recharge CTA, and in-flight duplicate-submit guard.
- **3-Tier Gift Animation Engine (`GiftAnimationEngine`, `LiveRoomViewModel`)**: FIFO `ArrayDeque` playback queue driving non-blocking `BASIC` floating pill, `PREMIUM` glowing pulse card, and `LUXURY` full-screen radial burst + 24-particle canvas + optional `ToneGenerator` chime (never intercepts touches or LiveKit audio focus).
- **VIP Membership & Levels (`VipAndLevelsScreen`)**: Royal crown hero banner (`img_vip_crown_crest_1797803363453`), active start/expiry dates, Google Play subscriptions + server-verified coin redemption, membership history, XP progress bar driven by `EconomyMath.computeLevelProgress` (matching backend curve & admin `levelConfigs`), and achievements list.
- **Daily Tasks, Leaderboards & Personal Stats (`EconomyScreens`)**: Server-validated task claims (`onClaimTask`) and private personal gift statistics card (sent/received/spent/monthly) above public weekly/monthly leaderboards.
- **Admin Economy Console (`AdminEconomySection` in `AdminConsoleScreen`)**: 5th `Economy` tab with sub-tabs for `Packages`, `Gifts` (CRUD + delete + sort order), `VIP`, `Promos`, `Purchases`, `Ledger` (Super Admin), `Flags` (Super Admin), and `Controls` (Super Admin credit/debit/promo/reconcile).
- **Backend & Security (`functions/economy.js`, `functions/index.js`, `firestore.rules`, `firebase-blueprint.json`)**: Official Google Play Developer API verification via `google-auth-library` and `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` secret; atomic idempotent ledger endpoints; upgraded `POST /gifts/send` (recipient ledger, XP/level, notifications, monthly leaderboard rollup, suspicious-activity flagging); scheduled `expireVipMemberships`. All financial/ledger collections remain strictly read-only for clients (`allow write: if false`).
- **Unit Tests (`EconomyLogicTest.kt`)**: Pure JVM tests verifying `EconomyMath` gift bounds, negative-balance prevention, atomic credit/debit, ledger reconciliation, duplicate idempotency keys, XP curve + custom `levelConfigs`, VIP expiry, and economy statistics.

## External Verification Required Before Live Payments
Google Play payment processing, real-time coin-deducting gifts, and VIP subscriptions **are NOT yet live/operational** until verified in a real environment:
1. Deploy `/functions/` with secrets `LIVEKIT_API_KEY`, `LIVEKIT_API_SECRET`, `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` and env `ANDROID_PACKAGE_NAME=com.aistudio.velora.kqvzmp`.
2. Publish matching in-app coin SKUs and VIP subscription SKUs in Google Play Console and link the service account.
3. Add `VELORA_BACKEND_BASE_URL` in the AI Studio Secrets panel.
4. Test end-to-end with Google Play license-tester accounts on a physical Android device (pending, cancelled, successful, restore, duplicate token, and insufficient balance flows).

## Phase 4 — Complete Host, Agency & BD Business Ecosystem (Implemented)
- **Roles & RBAC (`UiState.kt`, `BusinessMath.kt`, `firestore.rules`, `functions/business.js`)**: Supports `USER`, `HOST`, `AGENCY_MEMBER`, `AGENCY_OWNER`, `AGENCY_MANAGER`, `BD`, `MODERATOR`, `ADMIN`, and `SUPER_ADMIN`. Clients cannot self-assign privileged roles or modify business profiles/assignments/metrics/audit logs.
- **Host Application & Portal (`HostPortalScreen.kt`)**: Full application form (full name, username, UID, country, language, 18+ confirmation checkbox, experience, intro, schedule, avatar URL, optional agency selection), duplicate `PENDING`/`UNDER_REVIEW` prevention, status history with rejection reasons, and Host Dashboard (Host ID `HSxxxxxx`, level, agency link, live hours/sessions/gifts/coins metrics, real `Canvas` activity chart, achievements, `Go Live` button reusing LiveKit flow, and `Agency` DM button).
- **Agency Registration, Owner & Manager Portal (`AgencyPortalScreen.kt`)**: Registration form with declaration checkbox and `AGxxxxxx` agency code, scoped Owner/Manager dashboard (`Overview`, `Hosts` with search/recruit/remove, `Apps` with review/approve/reject + reason, `Managers` owner-only assign/revoke enforcing forbidden permission filtering, `Announce`, `Analytics` real bar charts, and `Register`).
- **Business Developer Portal (`BdPortalScreen.kt`)**: BD profile with `BDxxxxxx` ID, strictly scoped assigned agencies list, total assigned hosts, agency lead recommendation form (`recommendedByBdId`), onboarding status tracker, hosts-per-agency chart, and BD-to-agency announcement composer.
- **Admin Business Console (`AdminBusinessSection.kt` in `AdminConsoleScreen`)**: 6th `Business` tab alongside existing `Economy` tab with sub-tabs for `Hosts`, `Agencies` (approve/review/reject + suspend/restore), `BDs` (appoint BD), `Assign BD`, `Control` (restore account/agency), `Announce`, and immutable `Audit Log`.
- **Database & Backend (`/functions/business.js`, `firebase-blueprint.json`, `firestore.rules`)**: Reused `userProfiles`, `hostApplications`, `agencies`, `agencyApplications`, `notifications`, and `adminAuditLogs`; added `hostProfiles`, `agencyMembers`, `agencyManagers`, `businessDevelopers`, `bdAgencyAssignments`, `recruitmentRecords`, `hostPerformance`, `agencyPerformance`, `businessAnnouncements`, and `businessAuditLogs`. Added 11 RBAC-guarded Cloud Functions endpoints under `/business/...`.
- **Real-Data Honesty**: All performance charts and KPIs compute strictly from Firestore `hostPerformance`, `agencyPerformance`, `agencyMembers`, and `agencies` records — showing honest empty states when no backend data exists yet.
- **Unit Tests (`BusinessEcosystemTest.kt`)**: Pure JVM tests covering duplicate host/agency pending guards, duplicate active member/manager/BD checks, forbidden manager permission stripping, RBAC permission matrix, agency access scoping, valid/invalid application status transitions, real-data analytics aggregation, and business ID formatting.

## External Configuration Required for Live Phase 4 Business Operations
Server-side role promotions, host/agency approvals, recruitment, manager grants/revokes, BD appointments/assignments, suspensions/restorations, and announcement fan-out **require deploying `/functions/`**:
1. Deploy `/functions/` (`cd functions && npm install && firebase deploy --only functions`).
2. Ensure `VELORA_BACKEND_BASE_URL` is set in the AI Studio Secrets panel.
3. Verify end-to-end flows with test accounts across User, Host, Agency Owner, Agency Manager, BD, and Admin roles on real devices/emulators.

## Phase 5 — Complete Super Admin Control System (Implemented)
- **Dedicated Admin Auth Gate (`AdminAuthGateScreen.kt`)**: Guards `AppRoutes.ADMIN_CONSOLE` with Firebase ID token refresh (`getIdToken(true)`), optional Email/Password admin sign-in (`signInWithEmailAndPassword`) & password recovery (`sendPasswordResetEmail`), MFA enrolled-factors readout, 30-minute inactivity session lock, and explicit Lock button. Public admin registration is strictly disabled; primary user `AuthScreen.kt` remains Google Sign-In via `CredentialManager` exclusively.
- **Responsive Executive Command Center (`SuperAdminCommandScreen.kt`)**: Adaptive sidebar navigation rail on wide screens (`maxWidth >= 720.dp`) and horizontal module chips on compact handhelds, scoped strictly by `AdminLogic.allowedModulesFor(role)` across `SUPER_ADMIN` (all 17 modules), `ADMIN` (13 modules), and `MODERATOR` (Dashboard, Rooms, Moderation, Matrix). Includes `img_admin_command_banner_1797806186448`, 12 real-data KPI tiles, and country distribution bar chart.
- **Operations & Governance Modules**:
  - `AdminUsersRolesSection.kt`: User search/filters/inspection, audited Suspend/Restore/Verify dialogs with required reason, guarded role assignment preventing self-escalation and restricting `ADMIN`/`SUPER_ADMIN` grants to Super Admin, plus `/admins` registry.
  - `AdminRoomsModerationSection.kt`: Active/Closed room monitoring, force close, honest `admin_no_private_audio` statement, and 8-category moderation queue (`OPEN`, `IN_REVIEW`, `ESCALATED`, `RESOLVED`, `CLOSED`) with investigation notes and resolution action.
  - `AdminBusinessOpsSection.kt`: Host review/reassignment/suspend/restore, Agency review/suspend/restore/assign BD/Super Admin transfer owner, BD appointment/suspend/restore/assign/unassign.
  - `AdminFinanceAnalyticsSection.kt`: Transaction search/filter, suspicious flags review, Super Admin compensating reversal (`rev_<txId>` — never overwrites original ledger entry), Analytics strictly separating verified purchases vs promo coins vs virtual coins spent (never calling virtual coins cash revenue), Notification broadcasts & logs, Remote `platformSettings` toggles (Super Admin), append-only structured `adminAuditLogs` viewer, PII-redacted CSV exports (`ACTION_SEND` share sheet + audited `logDataExport`), and Permissions Matrix table.
  - Reuses Phase 3 `AdminEconomySection` cleanly for `GIFTS` and `VIP` modules.
- **Backend & Security Hardening (`functions/superAdmin.js`, `firestore.rules`, `firebase-blueprint.json`)**:
  - Added 11 RBAC-guarded Cloud Functions endpoints under `/admin/...`.
  - **Fixed critical privilege escalation vector**: `firestore.rules` now enforces `incoming().role == existing().role` on `userProfiles/{uid}` admin updates so no client can mutate `role` directly.
  - Added `isModeratorOrAdmin()`, `/platformSettings/{settingId}`, `/adminNotifications/{notifId}`, `/dataExports/{exportId}`, `allow list` on `/admins` for Super Admin, extended `reports` fields, and locked `/adminAuditLogs/{logId}` to strictly append-only (`allow update, delete: if false;`).
- **Unit Tests (`SuperAdminLogicTest.kt`)**: Pure JVM tests covering role permissions matrix, console access guard, self-escalation & non-super-admin role checks, compensating reversal rules, 30-min timeout math, 12-KPI aggregation, separated economy breakdown, country grouping, and PII-redacted CSV escaping.

## External Configuration & Backups Required for Production
1. Deploy `/functions/` (`cd functions && npm install && firebase deploy --only functions`) and set `VELORA_BACKEND_BASE_URL` in the AI Studio Secrets panel.
2. Optionally enable **Email/Password** (and TOTP/SMS MFA) in Firebase Console → Authentication if using dedicated email/password administrator login alongside Google Sign-In.
3. Configure **scheduled Cloud Firestore backups/exports** in Google Cloud Console before production launch (automated backups are not configured in this environment).

