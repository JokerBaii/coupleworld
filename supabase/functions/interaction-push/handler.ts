import { createHash, createHmac, timingSafeEqual } from "node:crypto";

type Provider = "vivo" | "xiaomi";

type PushJob = {
  provider: Provider;
  id: string;
  event_id: string;
  lease_token: string;
  registration_token: string;
  kind: "mood" | "goodnight" | "miss_you" | "hug";
};

type Outcome = "sent" | "retry" | "invalid_registration";
type FailureStage =
  | "configuration"
  | "claim"
  | "vendor_auth"
  | "confirm_route"
  | "vendor_send"
  | "finish";

type DispatchFailure = {
  event: "interaction_push_failure";
  stage: FailureStage;
  provider?: Provider;
  reason:
    | "request_failed"
    | "request_timeout"
    | "missing_configuration"
    | "vendor_rejected"
    | "invalid_registration"
    | "invalid_job"
    | "route_unavailable"
    | "lease_revoked_after_send";
  http_status?: number;
  vendor_code?: number;
};

class PushHttpError extends Error {
  constructor(readonly status: number) {
    super("Push HTTP request failed");
  }
}

class VendorResponseError extends Error {
  constructor(readonly code: number | undefined) {
    super("Push vendor rejected request");
  }
}

const vivoOrigin = "https://api-push.vivo.com.cn";
const mipushEndpoint = "https://api.xmpush.xiaomi.com/v3/message/regid";
// Three RPCs and two vendor calls must fit within the 25-second pg_net request.
const databaseTimeoutMs = 3_000;
const vendorTimeoutMs = 6_000;
const wakeMaxAgeSeconds = 60;
const wakeClockSkewSeconds = 10;
const notifications = {
  mood: "TA 分享了心情",
  goodnight: "TA 向你说了晚安",
  miss_you: "TA 想你了",
  hug: "TA 送来了一个抱抱",
};

function getAdminKey(env: (name: string) => string | undefined) {
  const modernKeys = env("SUPABASE_SECRET_KEYS");
  if (modernKeys) {
    try {
      const key = JSON.parse(modernKeys)?.default;
      if (typeof key === "string" && key.startsWith("sb_secret_")) return key;
    } catch {
      // Local stacks may only inject a legacy key.
    }
  }
  return env("SUPABASE_SERVICE_ROLE_KEY");
}

function isAuthorizedWake(request: Request, secret: string): boolean {
  const timestamp = request.headers.get("x-push-dispatch-timestamp") ?? "";
  const signature = request.headers.get("x-push-dispatch-signature") ?? "";
  if (!/^\d{1,12}$/.test(timestamp) || !/^[a-f0-9]{64}$/.test(signature)) {
    return false;
  }
  const age = Math.floor(Date.now() / 1000) - Number(timestamp);
  if (age > wakeMaxAgeSeconds || age < -wakeClockSkewSeconds) return false;

  const expected = createHmac("sha256", secret)
    .update(`interaction-push:v1:${timestamp}`).digest("hex");
  return timingSafeEqual(
    new TextEncoder().encode(signature),
    new TextEncoder().encode(expected),
  );
}

export function createHandler(
  env: (name: string) => string | undefined,
  transport: typeof fetch = fetch,
  logFailure: (failure: DispatchFailure) => void = (failure) =>
    console.warn(JSON.stringify(failure)),
) {
  const dispatchSecret = env("INTERACTION_PUSH_SECRET");
  const supabaseUrl = env("SUPABASE_URL")?.replace(/\/$/, "");
  const serviceRole = getAdminKey(env);
  const vivoAppId = Number(env("VIVO_PUSH_APP_ID"));
  const vivoAppKey = env("VIVO_PUSH_APP_KEY");
  const vivoAppSecret = env("VIVO_PUSH_APP_SECRET");
  const testMode = env("VIVO_PUSH_TEST_MODE") === "1";
  const mipushSecret = env("MIPUSH_APP_SECRET");
  const mipushChannel = env("MIPUSH_CHANNEL_ID");
  const mipushTemplate = env("MIPUSH_TEMPLATE_ID");
  const mipushKindVariable = env("MIPUSH_TEMPLATE_KIND_VARIABLE");
  let token: { value: string; refreshAt: number } | undefined;
  let inFlightToken: Promise<string> | undefined;

  const providers: Provider[] = [];
  if (
    Number.isSafeInteger(vivoAppId) && vivoAppId > 0 && vivoAppKey &&
    vivoAppSecret
  ) {
    providers.push("vivo");
  }
  if (
    mipushSecret && mipushChannel && mipushTemplate &&
    (!mipushKindVariable || /^[A-Za-z0-9_]+$/.test(mipushKindVariable))
  ) {
    providers.push("xiaomi");
  }

  async function post<T>(
    url: string,
    body: unknown,
    headers: Record<string, string>,
    timeoutMs: number,
  ): Promise<T> {
    const response = await transport(url, {
      method: "POST",
      redirect: "error",
      headers: { "content-type": "application/json", ...headers },
      signal: AbortSignal.timeout(timeoutMs),
      body: JSON.stringify(body),
    });
    if (!response.ok) throw new PushHttpError(response.status);
    return await response.json() as T;
  }

  function reportFailure(
    stage: FailureStage,
    reason: DispatchFailure["reason"],
    provider?: Provider,
    error?: unknown,
  ) {
    logFailure({
      event: "interaction_push_failure",
      stage,
      reason: error instanceof DOMException && error.name === "TimeoutError"
        ? "request_timeout"
        : reason,
      ...(provider && { provider }),
      ...(error instanceof PushHttpError && { http_status: error.status }),
      ...(error instanceof VendorResponseError &&
        Number.isSafeInteger(error.code) && { vendor_code: error.code }),
    });
  }

  function rpc<T>(name: string, body: unknown): Promise<T> {
    const headers: Record<string, string> = { apikey: serviceRole! };
    if (!serviceRole!.startsWith("sb_secret_")) {
      headers.Authorization = `Bearer ${serviceRole}`;
    }
    return post<T>(
      `${supabaseUrl}/rest/v1/rpc/${name}`,
      body,
      headers,
      databaseTimeoutMs,
    );
  }

  async function authenticateVivo() {
    const timestamp = Date.now();
    const sign = createHash("md5")
      .update(`${vivoAppId}${vivoAppKey}${timestamp}${vivoAppSecret}`).digest(
        "hex",
      );
    const result = await post<{ result: number; authToken?: string }>(
      `${vivoOrigin}/message/auth`,
      {
        appId: vivoAppId,
        appKey: vivoAppKey,
        timestamp,
        sign,
      },
      {},
      vendorTimeoutMs,
    );
    if (result.result !== 0 || !result.authToken) {
      throw new VendorResponseError(result.result);
    }
    token = { value: result.authToken, refreshAt: timestamp + 60 * 60 * 1_000 };
    return token.value;
  }

  async function getVivoToken() {
    if (token && token.refreshAt > Date.now()) return token.value;
    inFlightToken ??= authenticateVivo().finally(() => {
      inFlightToken = undefined;
    });
    return await inFlightToken;
  }

  function confirmRoute(job: PushJob) {
    return rpc<number | null>("confirm_interaction_push_job", {
      p_id: job.id,
      p_lease: job.lease_token,
      p_registration_token: job.registration_token,
    });
  }

  async function sendVivo(
    job: PushJob,
    title: string,
    ttl: number,
    authToken: string,
  ): Promise<number> {
    const noticeId = Math.max(
      1,
      createHash("sha256").update(job.id).digest().readUInt32BE() & 0x7fffffff,
    );
    const response = await post<{ result: number }>(
      `${vivoOrigin}/message/send`,
      {
        appId: vivoAppId,
        regId: job.registration_token,
        title,
        content: "打开小世界查看互动",
        category: "IM",
        notifyType: 1,
        notifyId: noticeId,
        requestId: job.id,
        timeToLive: ttl,
        skipType: 4,
        skipContent:
          `intent://interaction/${job.event_id}#Intent;scheme=coupleworld;package=com.coupleworld.app;end`,
        pushMode: testMode ? 1 : 0,
        foregroundShow: false,
      },
      { authToken },
      vendorTimeoutMs,
    );
    return response.result;
  }

  async function sendXiaomi(
    job: PushJob,
    title: string,
    ttl: number,
  ): Promise<number | undefined> {
    const digest = createHash("sha256").update(job.id).digest("hex");
    const params = new URLSearchParams({
      restricted_package_name: "com.coupleworld.app",
      registration_id: job.registration_token,
      time_to_live: String(ttl * 1000),
      notify_id: String(parseInt(digest.slice(0, 8), 16) & 0x7fff_ffff),
      "extra.channel_id": mipushChannel!,
      "extra.template_id": mipushTemplate!,
      "extra.template_param": JSON.stringify(
        mipushKindVariable ? { [mipushKindVariable]: title } : {},
      ),
      "extra.jobkey": digest.slice(0, 20),
      "extra.notify_foreground": "0",
      "extra.notify_effect": "2",
      "extra.intent_uri":
        `intent://interaction/${job.event_id}#Intent;scheme=coupleworld;action=android.intent.action.VIEW;component=com.coupleworld.app/.MainActivity;end`,
    });
    const response = await transport(mipushEndpoint, {
      method: "POST",
      redirect: "error",
      headers: {
        "content-type": "application/x-www-form-urlencoded",
        Authorization: `key=${mipushSecret}`,
      },
      signal: AbortSignal.timeout(vendorTimeoutMs),
      body: params,
    });
    if (!response.ok) throw new PushHttpError(response.status);
    const result = await response.json() as { result?: string; code?: number };
    if (result.code === 0 && result.result !== "ok") return undefined;
    return result.code;
  }

  async function dispatch(job: PushJob): Promise<Outcome> {
    const provider = job.provider;
    const title = notifications[job.kind];
    if (typeof title !== "string" || !providers.includes(provider)) {
      reportFailure("claim", "invalid_job");
      return "retry";
    }

    let stage: FailureStage = "vendor_auth";
    try {
      const authToken = provider === "vivo" ? await getVivoToken() : "";
      stage = "confirm_route";
      const ttl = await confirmRoute(job);
      if (ttl === null) {
        reportFailure(stage, "route_unavailable", provider);
        return "retry";
      }
      if (!Number.isInteger(ttl) || ttl < 60 || ttl > 3600) {
        throw new Error("Invalid route lifetime");
      }

      stage = "vendor_send";
      const code = provider === "vivo"
        ? await sendVivo(job, title, ttl, authToken)
        : await sendXiaomi(job, title, ttl);
      if (code === 0) return "sent";
      const invalidRegistration =
        code === (provider === "vivo" ? 10302 : 66007);
      reportFailure(
        stage,
        invalidRegistration ? "invalid_registration" : "vendor_rejected",
        provider,
        new VendorResponseError(code),
      );
      return invalidRegistration ? "invalid_registration" : "retry";
    } catch (error) {
      reportFailure(
        stage,
        error instanceof VendorResponseError
          ? "vendor_rejected"
          : "request_failed",
        provider,
        error,
      );
      return "retry";
    }
  }

  return async (request: Request): Promise<Response> => {
    if (request.method !== "POST") return new Response(null, { status: 405 });
    if (!dispatchSecret || !isAuthorizedWake(request, dispatchSecret)) {
      return new Response(null, { status: 401 });
    }
    if (!supabaseUrl || !serviceRole || providers.length === 0) {
      reportFailure("configuration", "missing_configuration");
      return new Response(null, { status: 503 });
    }

    try {
      const jobs = await rpc<PushJob[]>("claim_interaction_push_jobs", {
        p_providers: providers,
      });
      const outcomes = await Promise.allSettled(jobs.map(async (job) => {
        const result = await dispatch(job);
        const provider = providers.includes(job.provider)
          ? job.provider
          : undefined;
        try {
          const finished = await rpc<boolean>("finish_interaction_push_job", {
            p_id: job.id,
            p_lease: job.lease_token,
            p_result: result,
            p_registration_token: result === "invalid_registration"
              ? job.registration_token
              : null,
          });
          if (!finished && result === "sent") {
            reportFailure("finish", "lease_revoked_after_send", provider);
          }
          return finished ? result : "retry";
        } catch (error) {
          reportFailure("finish", "request_failed", provider, error);
          throw error;
        }
      }));
      return Response.json({
        claimed: jobs.length,
        accepted: outcomes.filter((outcome) =>
          outcome.status === "fulfilled" && outcome.value === "sent"
        ).length,
        failed: outcomes.filter((outcome) =>
          outcome.status === "rejected"
        ).length,
      });
    } catch (error) {
      reportFailure("claim", "request_failed", undefined, error);
      return new Response(null, { status: 502 });
    }
  };
}
