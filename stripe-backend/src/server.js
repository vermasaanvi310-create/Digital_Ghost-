import express from "express";
import cors from "cors";
import Stripe from "stripe";
import { FieldValue, Timestamp } from "firebase-admin/firestore";
import {
  config,
  PLAN_CATALOG,
  priceIdForPlanKey,
  planTierForPriceId,
  validateStartupConfig,
} from "./config.js";
import { adminAuth, adminDb } from "./firebase.js";

const app = express();
app.disable("x-powered-by");

const stripe = config.stripeSecretKey
  ? new Stripe(config.stripeSecretKey, { apiVersion: "2024-12-18.acacia" })
  : null;

const ACTIVE_SUB_STATUSES = new Set(["active", "trialing"]);

function ensureStripeConfigured(res) {
  if (!stripe) {
    res.status(503).json({
      error: "Stripe is not configured on this server. Set STRIPE_SECRET_KEY in environment.",
    });
    return false;
  }
  return true;
}

function escapeHtml(input) {
  return String(input || "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function mapStripeEntitlement(
  userId,
  subscription,
  fallbackPlan = "FREE",
  lastEventId = null,
  lastEventCreated = null
) {
  const status = subscription?.status || "none";
  const priceId = subscription?.items?.data?.[0]?.price?.id || null;
  const resolvedTier = ACTIVE_SUB_STATUSES.has(status)
    ? (planTierForPriceId(priceId) !== "FREE" ? planTierForPriceId(priceId) : fallbackPlan)
    : "FREE";

  const periodEnd = subscription?.current_period_end
    ? Timestamp.fromMillis(subscription.current_period_end * 1000)
    : null;

  const doc = {
    userId,
    plan: resolvedTier,
    subscriptionStatus: status,
    stripeCustomerId: typeof subscription?.customer === "string" ? subscription.customer : subscription?.customer?.id || null,
    stripeSubscriptionId: subscription?.id || null,
    stripePriceId: priceId,
    cancelAtPeriodEnd: Boolean(subscription?.cancel_at_period_end),
    currentPeriodEnd: periodEnd,
    lastEventId,
    updatedAt: FieldValue.serverTimestamp(),
  };
  if (Number.isFinite(lastEventCreated)) {
    doc.lastEventCreated = lastEventCreated;
  }
  return doc;
}

async function isStaleSubscriptionEvent(uid, eventCreated) {
  if (!uid || !Number.isFinite(eventCreated)) return false;
  const snap = await adminDb.collection("entitlements").doc(uid).get();
  if (!snap.exists) return false;
  const prevCreated = snap.data()?.lastEventCreated;
  return Number.isFinite(prevCreated) && eventCreated < prevCreated;
}

async function resolveUidByCustomerId(customerId) {
  if (!customerId) return null;
  const snap = await adminDb
    .collection("entitlements")
    .where("stripeCustomerId", "==", customerId)
    .limit(1)
    .get();
  if (snap.empty) return null;
  return snap.docs[0].id;
}

async function recordPaymentMetadata(userId, payload) {
  if (!userId) return;
  const docId = payload.stripeEventId || adminDb.collection("users").doc(userId).collection("payments").doc().id;
  await adminDb
    .collection("users")
    .doc(userId)
    .collection("payments")
    .doc(docId)
    .set({
      eventType: payload.eventType,
      plan: payload.plan || "FREE",
      amountTotal: Number.isFinite(payload.amountTotal) ? payload.amountTotal : 0,
      currency: payload.currency || "usd",
      status: payload.status || "unknown",
      stripeSessionId: payload.stripeSessionId || null,
      stripeSubscriptionId: payload.stripeSubscriptionId || null,
      createdAt: FieldValue.serverTimestamp(),
    });
}

// ---------------------------------------------------------------------------
// 1. STRIPE WEBHOOK (MUST BE REGISTERED BEFORE express.json() FOR RAW BODY!)
// ---------------------------------------------------------------------------
app.post(
  "/api/stripe/webhook",
  express.raw({ type: "application/json", limit: "1mb" }),
  async (req, res) => {
    if (!ensureStripeConfigured(res)) return;
    if (!config.stripeWebhookSecret) {
      return res.status(503).json({ error: "STRIPE_WEBHOOK_SECRET is not configured." });
    }

    const signature = req.headers["stripe-signature"];
    if (!signature || typeof signature !== "string") {
      return res.status(400).json({ error: "Missing Stripe-Signature header." });
    }

    let event;
    try {
      event = stripe.webhooks.constructEvent(req.body, signature, config.stripeWebhookSecret);
    } catch (err) {
      console.error("Stripe webhook signature verification failed:", err.message);
      return res.status(400).json({ error: "Invalid webhook signature." });
    }

    // Idempotency guard: skip already-processed event IDs safely
    const eventRef = adminDb.collection("stripeEvents").doc(event.id);
    const alreadyProcessed = await adminDb.runTransaction(async (tx) => {
      const existing = await tx.get(eventRef);
      if (existing.exists) return true;
      tx.set(eventRef, {
        eventType: event.type,
        processedAt: FieldValue.serverTimestamp(),
      });
      return false;
    });

    if (alreadyProcessed) {
      return res.status(200).json({ received: true, duplicate: true });
    }

    try {
      switch (event.type) {
        case "checkout.session.completed": {
          const session = event.data.object;
          const uid = session.metadata?.firebaseUid || session.client_reference_id;
          const requestedPlan = session.metadata?.plan === "premium" ? "PREMIUM" : session.metadata?.plan === "pro" ? "PRO" : "FREE";
          if (!uid) break;

          let subscription = null;
          if (session.subscription && typeof session.subscription === "string") {
            subscription = await stripe.subscriptions.retrieve(session.subscription);
          }

          if (session.payment_status === "paid" || ACTIVE_SUB_STATUSES.has(subscription?.status)) {
            if (!(await isStaleSubscriptionEvent(uid, event.created))) {
              const authoritativeFallback = subscription ? "FREE" : requestedPlan;
              const entitlement = mapStripeEntitlement(
                uid,
                subscription,
                authoritativeFallback,
                event.id,
                event.created
              );
              entitlement.stripeCustomerId =
                typeof session.customer === "string" ? session.customer : entitlement.stripeCustomerId;
              await adminDb.collection("entitlements").doc(uid).set(entitlement, { merge: true });
            }
          }

          await recordPaymentMetadata(uid, {
            stripeEventId: event.id,
            eventType: event.type,
            plan: subscription ? planTierForPriceId(subscription.items?.data?.[0]?.price?.id) : requestedPlan,
            amountTotal: session.amount_total ?? 0,
            currency: session.currency ?? "usd",
            status: session.payment_status ?? "complete",
            stripeSessionId: session.id,
            stripeSubscriptionId: typeof session.subscription === "string" ? session.subscription : null,
          });
          break;
        }

        case "customer.subscription.created":
        case "customer.subscription.updated":
        case "customer.subscription.deleted": {
          const subscription = event.data.object;
          const customerId = typeof subscription.customer === "string" ? subscription.customer : subscription.customer?.id;
          const uid = subscription.metadata?.firebaseUid || (await resolveUidByCustomerId(customerId));
          if (!uid) break;

          if (!(await isStaleSubscriptionEvent(uid, event.created))) {
            const entitlement = mapStripeEntitlement(uid, subscription, "FREE", event.id, event.created);
            await adminDb.collection("entitlements").doc(uid).set(entitlement, { merge: true });
          }

          const mappedPlan = ACTIVE_SUB_STATUSES.has(subscription.status)
            ? planTierForPriceId(subscription.items?.data?.[0]?.price?.id)
            : "FREE";
          await recordPaymentMetadata(uid, {
            stripeEventId: event.id,
            eventType: event.type,
            plan: mappedPlan,
            amountTotal: subscription.items?.data?.[0]?.price?.unit_amount ?? 0,
            currency: subscription.currency ?? "usd",
            status: subscription.status,
            stripeSubscriptionId: subscription.id,
          });
          break;
        }

        case "invoice.payment_succeeded": {
          const invoice = event.data.object;
          if (!invoice.subscription) break;
          const customerId = typeof invoice.customer === "string" ? invoice.customer : invoice.customer?.id;
          const uid = await resolveUidByCustomerId(customerId);
          if (!uid) break;

          const subId = typeof invoice.subscription === "string" ? invoice.subscription : invoice.subscription?.id;
          const subscription = subId ? await stripe.subscriptions.retrieve(subId) : null;
          let resolvedPlan = "FREE";
          if (subscription && !(await isStaleSubscriptionEvent(uid, event.created))) {
            const entitlement = mapStripeEntitlement(uid, subscription, "FREE", event.id, event.created);
            resolvedPlan = entitlement.plan;
            await adminDb.collection("entitlements").doc(uid).set(entitlement, { merge: true });
          }

          await recordPaymentMetadata(uid, {
            stripeEventId: event.id,
            eventType: event.type,
            plan: resolvedPlan,
            amountTotal: invoice.amount_paid ?? 0,
            currency: invoice.currency ?? "usd",
            status: "paid",
            stripeSubscriptionId: subId || null,
          });
          break;
        }

        case "invoice.payment_failed": {
          const invoice = event.data.object;
          if (!invoice.subscription) break;
          const customerId = typeof invoice.customer === "string" ? invoice.customer : invoice.customer?.id;
          const uid = await resolveUidByCustomerId(customerId);
          if (!uid) break;

          if (!(await isStaleSubscriptionEvent(uid, event.created))) {
            await adminDb.collection("entitlements").doc(uid).set(
              {
                userId: uid,
                subscriptionStatus: "past_due",
                plan: "FREE",
                lastEventId: event.id,
                lastEventCreated: Number.isFinite(event.created) ? event.created : null,
                updatedAt: FieldValue.serverTimestamp(),
              },
              { merge: true }
            );
          }

          await recordPaymentMetadata(uid, {
            stripeEventId: event.id,
            eventType: event.type,
            plan: "FREE",
            amountTotal: invoice.amount_due ?? 0,
            currency: invoice.currency ?? "usd",
            status: "payment_failed",
            stripeSubscriptionId: typeof invoice.subscription === "string" ? invoice.subscription : null,
          });
          break;
        }

        default:
          break;
      }

      return res.status(200).json({ received: true });
    } catch (err) {
      // Remove idempotency marker so Stripe retry can recover transient failures
      await eventRef.delete().catch(() => {});
      console.error(`Error handling Stripe event ${event.id} (${event.type}):`, err);
      return res.status(500).json({ error: "Webhook processing error." });
    }
  }
);

// Standard JSON parsing & strict CORS AFTER webhook raw-body route
app.use(express.json({ limit: "64kb" }));
app.use(
  cors({
    origin(origin, callback) {
      if (!origin) return callback(null, true); // Native mobile clients send no Origin
      if (config.allowedOrigins.includes(origin)) return callback(null, true);
      return callback(null, false);
    },
    credentials: false,
  })
);

// ---------------------------------------------------------------------------
// AUTH MIDDLEWARE (Firebase ID Token verification)
// ---------------------------------------------------------------------------
async function requireFirebaseUser(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Missing Bearer Firebase ID token." });
  }
  const idToken = header.slice("Bearer ".length).trim();
  if (!idToken) {
    return res.status(401).json({ error: "Empty Bearer token." });
  }
  try {
    const decoded = await adminAuth.verifyIdToken(idToken, true);
    req.user = decoded;
    return next();
  } catch (err) {
    console.warn("ID token verification failed:", err.message);
    return res.status(401).json({ error: "Invalid or expired Firebase ID token." });
  }
}

// ---------------------------------------------------------------------------
// PUBLIC ENDPOINTS
// ---------------------------------------------------------------------------
app.get("/healthz", (_req, res) => {
  const mode = !stripe
    ? "unconfigured"
    : config.stripeSecretKey.startsWith("sk_live_")
      ? "live"
      : "test";
  res.json({
    ok: true,
    service: "digital-ghost-stripe-backend",
    mode,
    stripeConfigured: Boolean(stripe),
  });
});

app.get("/api/plans", (_req, res) => {
  res.json({ plans: PLAN_CATALOG });
});

// Safe Stripe redirect return pages (NEVER unlock paid entitlements from visiting these URLs!)
app.get("/billing/success", (req, res) => {
  const sessionId = typeof req.query.session_id === "string" ? req.query.session_id : "";
  const deepLink = `${config.appReturnDeepLink}?status=returned`;
  res.status(200).type("html").send(`<!DOCTYPE html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Digital Ghost — Verifying Payment</title>
<style>
  body { margin:0; font-family:system-ui,sans-serif; background:#05070E; color:#F1F5F9; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
  .card { max-width:440px; background:#0F172A; border:1px solid #263557; border-radius:14px; padding:28px; text-align:center; }
  h1 { font-size:22px; margin:0 0 10px; color:#22D3EE; }
  p { font-size:14px; line-height:1.5; color:#94A3B8; }
  a.btn { display:inline-block; margin-top:18px; padding:12px 22px; border-radius:10px; background:linear-gradient(90deg,#22D3EE,#A78BFA); color:#04101C; font-weight:700; text-decoration:none; }
  .meta { margin-top:12px; font-family:monospace; font-size:11px; color:#64748B; word-break:break-all; }
</style></head>
<body><div class="card">
  <h1>Checkout Complete</h1>
  <p>Thank you. Digital Ghost unlocks paid plans only after our server verifies the signed Stripe webhook event. Return to the app to refresh your verified status.</p>
  <a class="btn" href="${escapeHtml(deepLink)}">Return to Digital Ghost</a>
  ${sessionId ? `<div class="meta">Ref: ${escapeHtml(sessionId.slice(0, 48))}</div>` : ""}
</div></body></html>`);
});

app.get("/billing/cancel", (_req, res) => {
  const deepLink = `${config.appReturnDeepLink}?status=cancelled`;
  res.status(200).type("html").send(`<!DOCTYPE html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Digital Ghost — Checkout Cancelled</title>
<style>
  body { margin:0; font-family:system-ui,sans-serif; background:#05070E; color:#F1F5F9; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
  .card { max-width:440px; background:#0F172A; border:1px solid #263557; border-radius:14px; padding:28px; text-align:center; }
  h1 { font-size:22px; margin:0 0 10px; color:#A78BFA; }
  p { font-size:14px; line-height:1.5; color:#94A3B8; }
  a.btn { display:inline-block; margin-top:18px; padding:12px 22px; border-radius:10px; background:#1E293B; color:#F1F5F9; border:1px solid #334C7A; font-weight:600; text-decoration:none; }
</style></head>
<body><div class="card">
  <h1>Checkout Cancelled</h1>
  <p>No payment was charged and your current plan remains unchanged.</p>
  <a class="btn" href="${escapeHtml(deepLink)}">Return to Digital Ghost</a>
</div></body></html>`);
});

// ---------------------------------------------------------------------------
// AUTHENTICATED BILLING ENDPOINTS
// ---------------------------------------------------------------------------
app.post("/api/stripe/create-checkout-session", requireFirebaseUser, async (req, res) => {
  if (!ensureStripeConfigured(res)) return;

  const planKey = String(req.body?.plan || "").toLowerCase().trim();
  if (planKey !== "pro" && planKey !== "premium") {
    return res.status(400).json({ error: "Invalid plan. Allowed values: 'pro' or 'premium'." });
  }

  const priceId = priceIdForPlanKey(planKey);
  if (!priceId) {
    return res.status(503).json({
      error: `Stripe Price ID for '${planKey}' is not configured on the server.`,
    });
  }

  const uid = req.user.uid;
  const email = req.user.email || undefined;

  try {
    const entRef = adminDb.collection("entitlements").doc(uid);
    const entSnap = await entRef.get();
    const existingData = entSnap.exists ? entSnap.data() : null;
    if (
      existingData?.stripeSubscriptionId &&
      ACTIVE_SUB_STATUSES.has(existingData?.subscriptionStatus)
    ) {
      return res.status(409).json({
        error: "You already have an active subscription. Use Manage Billing to switch or cancel your plan without double-billing.",
      });
    }
    let customerId = existingData?.stripeCustomerId || null;

    if (!customerId) {
      const customer = await stripe.customers.create({
        email,
        metadata: { firebaseUid: uid },
      });
      customerId = customer.id;
      await entRef.set(
        {
          userId: uid,
          plan: entSnap.exists ? entSnap.data()?.plan || "FREE" : "FREE",
          subscriptionStatus: entSnap.exists ? entSnap.data()?.subscriptionStatus || "none" : "none",
          cancelAtPeriodEnd: entSnap.exists ? Boolean(entSnap.data()?.cancelAtPeriodEnd) : false,
          stripeCustomerId: customerId,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    }

    const session = await stripe.checkout.sessions.create({
      mode: "subscription",
      customer: customerId,
      client_reference_id: uid,
      line_items: [{ price: priceId, quantity: 1 }],
      allow_promotion_codes: true,
      metadata: {
        firebaseUid: uid,
        plan: planKey,
      },
      subscription_data: {
        metadata: {
          firebaseUid: uid,
          plan: planKey,
        },
      },
      success_url: `${config.appBaseUrl}/billing/success?session_id={CHECKOUT_SESSION_ID}`,
      cancel_url: `${config.appBaseUrl}/billing/cancel`,
    });

    return res.status(200).json({
      checkoutUrl: session.url,
      sessionId: session.id,
    });
  } catch (err) {
    console.error("Failed to create Stripe Checkout Session:", err);
    return res.status(500).json({ error: "Could not create Checkout Session." });
  }
});

app.post("/api/stripe/create-portal-session", requireFirebaseUser, async (req, res) => {
  if (!ensureStripeConfigured(res)) return;
  const uid = req.user.uid;

  try {
    const entSnap = await adminDb.collection("entitlements").doc(uid).get();
    const customerId = entSnap.exists ? entSnap.data()?.stripeCustomerId : null;
    if (!customerId) {
      return res.status(404).json({ error: "No billing account found for this user yet." });
    }

    const portalSession = await stripe.billingPortal.sessions.create({
      customer: customerId,
      return_url: `${config.appBaseUrl}/billing/success`,
    });

    return res.status(200).json({ portalUrl: portalSession.url });
  } catch (err) {
    console.error("Failed to create Stripe Billing Portal session:", err);
    return res.status(500).json({ error: "Could not open billing portal." });
  }
});

app.get("/api/billing/status", requireFirebaseUser, async (req, res) => {
  const uid = req.user.uid;
  const shouldSync = req.query.sync === "true";

  try {
    const entRef = adminDb.collection("entitlements").doc(uid);
    const snap = await entRef.get();
    let data = snap.exists ? snap.data() : null;

    // Optional live server-side verification against Stripe API (uses server-stored subscription ID only!)
    if (shouldSync && stripe && data?.stripeSubscriptionId) {
      const subscription = await stripe.subscriptions.retrieve(data.stripeSubscriptionId);
      const updated = mapStripeEntitlement(uid, subscription, "FREE", data.lastEventId || null);
      await entRef.set(updated, { merge: true });
      data = { ...data, ...updated };
    }

    return res.status(200).json({
      userId: uid,
      plan: data?.plan || "FREE",
      subscriptionStatus: data?.subscriptionStatus || "none",
      cancelAtPeriodEnd: Boolean(data?.cancelAtPeriodEnd),
      currentPeriodEndMillis: data?.currentPeriodEnd?.toMillis ? data.currentPeriodEnd.toMillis() : null,
      verifiedByServer: true,
    });
  } catch (err) {
    console.error("Failed to fetch verified billing status:", err);
    return res.status(500).json({ error: "Could not retrieve verified billing status." });
  }
});

// Server-side entitlement gate example for paid features
app.post("/api/billing/verify-feature", requireFirebaseUser, async (req, res) => {
  const uid = req.user.uid;
  const requiredTier = String(req.body?.requiredTier || "PRO").toUpperCase();
  const rank = { FREE: 0, PRO: 1, PREMIUM: 2 };
  if (!(requiredTier in rank)) {
    return res.status(400).json({ error: "Invalid requiredTier." });
  }

  try {
    const snap = await adminDb.collection("entitlements").doc(uid).get();
    const currentPlan = snap.exists ? snap.data()?.plan || "FREE" : "FREE";
    const status = snap.exists ? snap.data()?.subscriptionStatus || "none" : "none";
    const hasAccess =
      (currentPlan === "FREE" && requiredTier === "FREE") ||
      (ACTIVE_SUB_STATUSES.has(status) && (rank[currentPlan] ?? 0) >= rank[requiredTier]);

    return res.status(hasAccess ? 200 : 403).json({
      allowed: hasAccess,
      currentPlan,
      subscriptionStatus: status,
      requiredTier,
    });
  } catch (err) {
    console.error("Feature verification failed:", err);
    return res.status(500).json({ error: "Verification error." });
  }
});

// Never leak HTML stack traces on unexpected errors
app.use((err, _req, res, _next) => {
  console.error("Unhandled server error:", err?.message || err);
  res.status(500).json({ error: "Internal server error." });
});

app.listen(config.port, () => {
  const warnings = validateStartupConfig();
  warnings.forEach((w) => console.warn(`[CONFIG WARNING] ${w}`));
  console.log(`Digital Ghost Stripe backend listening on port ${config.port}`);
});
