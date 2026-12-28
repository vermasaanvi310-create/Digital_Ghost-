import "dotenv/config";

export const config = {
  port: Number(process.env.PORT || 8080),
  nodeEnv: process.env.NODE_ENV || "development",
  appBaseUrl: (process.env.APP_BASE_URL || "http://localhost:8080").replace(/\/+$/, ""),
  allowedOrigins: (process.env.ALLOWED_ORIGINS || "")
    .split(",")
    .map((origin) => origin.trim())
    .filter(Boolean),
  stripeSecretKey: process.env.STRIPE_SECRET_KEY || "",
  stripeWebhookSecret: process.env.STRIPE_WEBHOOK_SECRET || "",
  stripePricePro: process.env.STRIPE_PRICE_PRO || "",
  stripePricePremium: process.env.STRIPE_PRICE_PREMIUM || "",
  firebaseProjectId: process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0254969019",
  firestoreDatabaseId:
    process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-digitalg-00baf87a-168d-4d7d-b00a-d8da14f06960",
  appReturnDeepLink: "digitalghost://billing/return",
};

export const PLAN_CATALOG = [
  {
    tier: "FREE",
    key: "free",
    displayName: "Free",
    monthlyPriceLabel: "$0 / mo",
    description: "Essential footprint scanning and fictional demo walkthrough.",
    features: [
      "Basic exposure score & category breakdown",
      "Fictional Maya Lin demo scenario",
      "Local ephemeral privacy mode",
    ],
  },
  {
    tier: "PRO",
    key: "pro",
    displayName: "Pro",
    monthlyPriceLabel: "$12 / mo",
    description: "Expanded threat modeling, saved scan summaries, and screenshot analysis.",
    features: [
      "Everything in Free",
      "Cloud-saved scan summary history",
      "Priority multimodal screenshot scanning",
      "Full Before & After comparison history",
    ],
  },
  {
    tier: "PREMIUM",
    key: "premium",
    displayName: "Premium",
    monthlyPriceLabel: "$29 / mo",
    description: "Full commercial intelligence suite with advanced risk combinations and exports.",
    features: [
      "Everything in Pro",
      "Unlimited deep cross-reference maps",
      "Executive risk-combination reports",
      "Early access to team & compliance tools",
    ],
  },
];

export function priceIdForPlanKey(planKey) {
  if (planKey === "pro") return config.stripePricePro;
  if (planKey === "premium") return config.stripePricePremium;
  return "";
}

export function planTierForPriceId(priceId) {
  if (!priceId) return "FREE";
  if (config.stripePricePremium && priceId === config.stripePricePremium) return "PREMIUM";
  if (config.stripePricePro && priceId === config.stripePricePro) return "PRO";
  return "FREE";
}

export function validateStartupConfig() {
  const warnings = [];
  if (!config.stripeSecretKey) {
    warnings.push("STRIPE_SECRET_KEY is missing. Checkout and webhook calls will return 503.");
  } else if (config.nodeEnv !== "production" && !config.stripeSecretKey.startsWith("sk_test_")) {
    warnings.push("STRIPE_SECRET_KEY does not look like a Stripe TEST mode key (expected sk_test_ prefix).");
  }
  if (!config.stripeWebhookSecret) {
    warnings.push("STRIPE_WEBHOOK_SECRET is missing. Webhook signature verification will reject requests.");
  } else if (!config.stripeWebhookSecret.startsWith("whsec_")) {
    warnings.push("STRIPE_WEBHOOK_SECRET does not look like a Stripe webhook secret (expected whsec_ prefix).");
  }
  if (!config.stripePricePro || !config.stripePricePremium) {
    warnings.push("STRIPE_PRICE_PRO / STRIPE_PRICE_PREMIUM are not fully configured.");
  } else {
    if (!config.stripePricePro.startsWith("price_")) {
      warnings.push("STRIPE_PRICE_PRO does not start with price_.");
    }
    if (!config.stripePricePremium.startsWith("price_")) {
      warnings.push("STRIPE_PRICE_PREMIUM does not start with price_.");
    }
    if (config.stripePricePro === config.stripePricePremium) {
      warnings.push("STRIPE_PRICE_PRO and STRIPE_PRICE_PREMIUM are identical; assign separate Price IDs.");
    }
  }
  if (config.nodeEnv === "production") {
    if (!config.appBaseUrl.startsWith("https://") || config.appBaseUrl.includes("localhost")) {
      warnings.push("APP_BASE_URL should be your public HTTPS Cloud Run URL in production.");
    }
    if (config.allowedOrigins.length === 0) {
      warnings.push("ALLOWED_ORIGINS is empty; browser clients will be blocked by CORS (native Android clients are unaffected).");
    }
  }
  return warnings;
}
