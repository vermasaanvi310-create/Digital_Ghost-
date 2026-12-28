# Digital Ghost — Stripe Backend Deployment & Testing Guide

Standalone **Node.js 22 + Express** billing service using the official **Stripe Node.js SDK** and **Firebase Admin SDK v14**. It creates Stripe-hosted Checkout Sessions, verifies webhook signatures on the raw request body, prevents duplicate active subscriptions and out-of-order event overwrites, and syncs verified entitlements into Firestore.

> **Why keep this separate from the Android app?**  
> Stripe secret keys (`sk_test_...`) and webhook signing secrets (`whsec_...`) must **never** be placed in an Android APK, `.env.example`, or client code. This service runs independently on Google Cloud Run (or any Node.js 22+ host).

---

## Environment Variables (Where Each One Goes)

| Variable | Secret? | Where to Configure | Notes |
|---|---|---|---|
| `STRIPE_SECRET_KEY` | **YES** | `stripe-backend/.env` (local) / **Cloud Run Secret Manager** (prod) | Start with **TEST** mode key (`sk_test_...`). Never commit or put in Android. |
| `STRIPE_WEBHOOK_SECRET` | **YES** | `stripe-backend/.env` (local) / **Cloud Run Secret Manager** (prod) | Starts with `whsec_...`. Comes from `stripe listen` locally or Stripe Dashboard → Webhooks after deploy. |
| `STRIPE_PRICE_PRO` | Server config | `stripe-backend/.env` / Cloud Run Secret Manager or env vars | Recurring monthly Stripe Price ID (`price_...`) for the **Pro** plan. |
| `STRIPE_PRICE_PREMIUM` | Server config | `stripe-backend/.env` / Cloud Run Secret Manager or env vars | Recurring monthly Stripe Price ID (`price_...`) for the **Premium** plan. |
| `APP_BASE_URL` | No (public) | `stripe-backend/.env` / Cloud Run env vars | Public HTTPS URL of this deployed backend (no trailing slash), e.g., `https://YOUR_SERVICE_URL`. |
| `ALLOWED_ORIGINS` | No (public) | `stripe-backend/.env` / Cloud Run env vars | Comma-separated browser origins allowed by CORS. Native Android clients send no `Origin` header and work when empty. |
| `FIREBASE_PROJECT_ID` | No (public) | `stripe-backend/.env` / Cloud Run env vars | Already set to `gen-lang-client-0254969019`. |
| `FIRESTORE_DATABASE_ID` | No (public) | `stripe-backend/.env` / Cloud Run env vars | Already set to `ai-studio-android-digitalg-00baf87a-168d-4d7d-b00a-d8da14f06960` (never `(default)`). |
| `PORT` | No | Automatic on Cloud Run (`8080` default) | Server listens on `process.env.PORT`. |
| `NODE_ENV` | No | `development` locally / `production` in Dockerfile | Enforces stricter HTTPS & prefix warnings in production. |
| `BILLING_BACKEND_URL` | No (public) | **Android build** (AI Studio Secrets, env var, or `-PBILLING_BACKEND_URL=...`) | Set to your deployed HTTPS backend URL (`https://YOUR_SERVICE_URL`). Never put Stripe secrets here. |

---

## Step 1: Create Stripe TEST Mode Products & Prices
1. Open the [Stripe Dashboard](https://dashboard.stripe.com/) and toggle **Test mode** ON.
2. Go to **Product catalog → Add product**:
   - Create **Digital Ghost Pro** with a **recurring monthly** price (e.g., `$12.00 / month`) → copy the **Price ID** (`price_...`).
   - Create **Digital Ghost Premium** with a **recurring monthly** price (e.g., `$29.00 / month`) → copy the **Price ID** (`price_...`).
3. Go to **Developers → API keys** (still in Test mode) and copy your **Secret key** (`sk_test_...`).

## Step 2: Enable Stripe Customer Billing Portal (Test Mode)
1. In Stripe Dashboard (Test mode), open **Settings → Billing → Customer portal**.
2. Save your portal settings (enable invoice history, payment method updates, plan switching between Pro & Premium, and cancellation).  
   *(Without this step, `POST /api/stripe/create-portal-session` returns a configuration error.)*

## Step 3: Local Testing (Optional, Before Cloud Run)
Requires **Node.js 22+**, **Google Cloud CLI**, and **Stripe CLI**:
```bash
cd stripe-backend
cp .env.example .env
npm ci
```
Fill in `STRIPE_SECRET_KEY`, `STRIPE_PRICE_PRO`, and `STRIPE_PRICE_PREMIUM` in `stripe-backend/.env`.

Authenticate Firebase Admin locally (do **not** store service-account JSON keys inside the repo):
```bash
gcloud auth application-default login
```
In a second terminal, forward Stripe test webhooks to your local server:
```bash
stripe listen --forward-to http://localhost:8080/api/stripe/webhook
```
Copy the printed `whsec_...` value into `STRIPE_WEBHOOK_SECRET` in `stripe-backend/.env`, then start the server:
```bash
npm run dev
```
Check `http://localhost:8080/healthz` — it should return `{"ok":true,"service":"digital-ghost-stripe-backend","mode":"test","stripeConfigured":true}`.

## Step 4: Store Secrets in Google Cloud Secret Manager
Replace `gen-lang-client-0254969019` only if you move to a different GCP project. Run from your terminal (values are piped from stdin so they stay out of source code):
```bash
gcloud config set project gen-lang-client-0254969019
gcloud services enable run.googleapis.com cloudbuild.googleapis.com secretmanager.googleapis.com

printf '%s' 'sk_test_YOUR_KEY' | gcloud secrets create STRIPE_SECRET_KEY --data-file=-
printf '%s' 'price_YOUR_PRO_ID' | gcloud secrets create STRIPE_PRICE_PRO --data-file=-
printf '%s' 'price_YOUR_PREMIUM_ID' | gcloud secrets create STRIPE_PRICE_PREMIUM --data-file=-
printf '%s' 'whsec_PLACEHOLDER_UPDATE_IN_STEP_6' | gcloud secrets create STRIPE_WEBHOOK_SECRET --data-file=-
```

## Step 5: Deploy `stripe-backend/` to Cloud Run
Run from inside `stripe-backend/` (the included `.dockerignore` blocks `.env`, `node_modules/`, and logs from uploading):
```bash
cd stripe-backend
gcloud run deploy digital-ghost-stripe-backend \
  --source . \
  --region us-central1 \
  --allow-unauthenticated \
  --set-env-vars "NODE_ENV=production,FIREBASE_PROJECT_ID=gen-lang-client-0254969019,FIRESTORE_DATABASE_ID=ai-studio-android-digitalg-00baf87a-168d-4d7d-b00a-d8da14f06960,APP_BASE_URL=https://YOUR_SERVICE_URL,ALLOWED_ORIGINS=" \
  --set-secrets "STRIPE_SECRET_KEY=STRIPE_SECRET_KEY:latest,STRIPE_WEBHOOK_SECRET=STRIPE_WEBHOOK_SECRET:latest,STRIPE_PRICE_PRO=STRIPE_PRICE_PRO:latest,STRIPE_PRICE_PREMIUM=STRIPE_PRICE_PREMIUM:latest"
```
Copy the printed `Service URL` (`https://digital-ghost-stripe-backend-...run.app`). Then update `APP_BASE_URL` to match that exact URL:
```bash
gcloud run services update digital-ghost-stripe-backend \
  --region us-central1 \
  --update-env-vars "APP_BASE_URL=https://YOUR_SERVICE_URL"
```

### Ensure Cloud Run Service Account Has Required Permissions
If Cloud Run logs show permission errors accessing secrets or Firestore, grant the runtime service account (found in Cloud Run → Security tab):
```bash
PROJECT_NUMBER=$(gcloud projects describe gen-lang-client-0254969019 --format='value(projectNumber)')
SA="${PROJECT_NUMBER}-compute@developer.gserviceaccount.com"

gcloud projects add-iam-policy-binding gen-lang-client-0254969019 \
  --member="serviceAccount:${SA}" \
  --role="roles/datastore.user"

gcloud projects add-iam-policy-binding gen-lang-client-0254969019 \
  --member="serviceAccount:${SA}" \
  --role="roles/secretmanager.secretAccessor"
```

## Step 6: Register the Stripe TEST Webhook & Save `whsec_...`
1. In Stripe Dashboard (Test mode), go to **Developers → Webhooks → Add endpoint**.
2. Endpoint URL: `https://YOUR_SERVICE_URL/api/stripe/webhook`
3. Subscribe to these **6 events**:
   - `checkout.session.completed`
   - `customer.subscription.created`
   - `customer.subscription.updated`
   - `customer.subscription.deleted`
   - `invoice.payment_succeeded`
   - `invoice.payment_failed`
4. Copy the endpoint **Signing secret** (`whsec_...`) and add a new Secret Manager version:
```bash
printf '%s' 'whsec_YOUR_REAL_WEBHOOK_SECRET' | gcloud secrets versions add STRIPE_WEBHOOK_SECRET --data-file=-
gcloud run services update digital-ghost-stripe-backend --region us-central1 \
  --update-secrets "STRIPE_WEBHOOK_SECRET=STRIPE_WEBHOOK_SECRET:latest"
```
*(Wait for revision rollout, then verify `GET https://YOUR_SERVICE_URL/healthz` returns `mode: "test"` and `stripeConfigured: true`.)*

## Step 7: Verify Firebase Production Configuration
1. **Authentication:** In Firebase Console → **Authentication → Sign-in method**, confirm **Google** is enabled.
2. **Release APK fingerprints:** For a signed release APK/AAB (not debug), add your release keystore's **SHA-1** and **SHA-256** fingerprints in Firebase Console → **Project Settings → Your Android app (`com.aistudio.digitalghost.krmxqv`)**, then re-download `app/google-services.json`.
3. **Firestore rules:** Rules are already deployed for database `ai-studio-android-digitalg-00baf87a-168d-4d7d-b00a-d8da14f06960`. If you ever edit `firestore.rules`, re-run:
   ```bash
   firebase deploy --only firestore:rules --project gen-lang-client-0254969019
   ```
4. **App Check:** Keep App Check enabled so Gemini AI (`Firebase.ai`) remains protected in release builds.

## Step 8: Connect the Android App
Set the **public** backend URL (never any Stripe key) in AI Studio **Secrets** or pass it during Gradle builds:
```bash
./gradlew :app:assembleDebug -PBILLING_BACKEND_URL=https://YOUR_SERVICE_URL
```
In the app, `digitalghost://billing/return` is already registered in `AndroidManifest.xml` (`singleTop`). On cold-start or warm return, the app waits for Firebase Auth hydration and calls `GET /api/billing/status?sync=true` — visiting `/billing/success` alone never unlocks access.

## Step 9: Run Live TEST Mode Verification
Use Stripe's official test cards inside Stripe-hosted Checkout:
- **Success:** `4242 4242 4242 4242` (any future expiry, any CVC)
- **Declined:** `4000 0000 0000 0002`

Verify each flow on a signed-in Android device/emulator:
1. Open **Plans & Billing** → Sign in with Google.
2. Tap **Upgrade to Pro (Stripe)** → complete Checkout with `4242...` → confirm webhook `checkout.session.completed` + `customer.subscription.created` appear as `200` in Stripe Dashboard → Webhooks.
3. Return to the app → confirm **VERIFIED ENTITLEMENT** reads **Pro · active** from Firestore.
4. Tap **Upgrade to Premium** while Pro is active → confirm backend returns `409 Conflict` guiding you to **Manage** (prevents duplicate charges).
5. Tap **Manage** → cancel at period end or switch to Premium in the Billing Portal → confirm Firestore updates via `customer.subscription.updated`.
6. Cancel immediately in Stripe Dashboard (Test mode) → confirm `customer.subscription.deleted` downgrades `/entitlements/{uid}` back to `FREE`.
7. Test a cancelled Checkout session (close/cancel on Stripe page) → confirm `/billing/cancel` leaves your plan unchanged.

## Before Switching to LIVE Mode (Checklist)
- Complete all TEST mode checks above first.
- Create separate **LIVE** mode Products/Prices, Billing Portal config, API key (`sk_live_...`), and Webhook endpoint (`whsec_...`) in Stripe.
- Add release keystore SHA-1 / SHA-256 to Firebase for Google Sign-In.
- Replace Secret Manager values with LIVE credentials only after verifying privacy policy, terms, and refund policy.
- Re-run `npm audit --omit=dev` inside `stripe-backend/` before every production deploy.
