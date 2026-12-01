import { createHash, timingSafeEqual } from "node:crypto";

type PushJob = {
  id: string;
  event_id: string;
  lease_token: string;
  registration_token: string;
  kind: "mood" | "goodnight" | "miss_you" | "hug";
  ttl_seconds: number;
};

type Outcome = "sent" | "retry" | "invalid_registration";

const vivoOrigin = "https://api-push.vivo.com.cn";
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

export function createHandler(
  env: (name: string) => string | undefined,
  transport: typeof fetch = fetch,
) {
  const dispatchSecret = env("INTERACTION_PUSH_SECRET");
  const supabaseUrl = env("SUPABASE_URL")?.replace(/\/$/, "");
  const serviceRole = getAdminKey(env);
  const vivoAppId = Number(env("VIVO_PUSH_APP_ID"));
  const vivoAppKey = env("VIVO_PUSH_APP_KEY");
  const vivoAppSecret = env("VIVO_PUSH_APP_SECRET");
  const testMode = env("VIVO_PUSH_TEST_MODE") === "1";
  let token: { value: string; refreshAt: number } | undefined;
  let inFlightToken: Promise<string> | undefined;

  const configured = Boolean(
    supabaseUrl && serviceRole && Number.isSafeInteger(vivoAppId) &&
      vivoAppId > 0 && vivoAppKey && vivoAppSecret,
  );

  async function post<T>(
    url: string,
    body: unknown,
    headers: Record<string, string>,
  ): Promise<T> {
    const response = await transport(url, {
      method: "POST",
      redirect: "error",
      headers: { "content-type": "application/json", ...headers },
      signal: AbortSignal.timeout(8_000),
      body: JSON.stringify(body),
    });
    if (!response.ok) throw new Error("Push HTTP request failed");
    return await response.json() as T;
  }

  function rpc<T>(name: string, body: unknown): Promise<T> {
    const headers: Record<string, string> = { apikey: serviceRole! };
    if (!serviceRole!.startsWith("sb_secret_")) {
      headers.Authorization = `Bearer ${serviceRole}`;
    }
    return post<T>(`${supabaseUrl}/rest/v1/rpc/${name}`, body, headers);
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
    );
    if (result.result !== 0 || !result.authToken) {
      throw new Error("vivo push auth failed");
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

  async function send(job: PushJob): Promise<Outcome> {
    const title = notifications[job.kind];
    if (!title) return "retry";
    const authToken = await getVivoToken();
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
        timeToLive: Math.max(60, Math.min(3600, job.ttl_seconds)),
        skipType: 4,
        skipContent:
          `intent://interaction/${job.event_id}#Intent;scheme=coupleworld;package=com.coupleworld.app;end`,
        pushMode: testMode ? 1 : 0,
        foregroundShow: false,
      },
      { authToken },
    );
    if (response.result === 0) return "sent";
    if (response.result === 10302) return "invalid_registration";
    return "retry";
  }

  return async (request: Request): Promise<Response> => {
    if (request.method !== "POST") return new Response(null, { status: 405 });
    const provided = request.headers.get("x-push-dispatch-secret") ?? "";
    if (
      !dispatchSecret || !timingSafeEqual(
        createHash("sha256").update(dispatchSecret).digest(),
        createHash("sha256").update(provided).digest(),
      )
    ) return new Response(null, { status: 401 });
    if (!configured) return new Response(null, { status: 503 });

    try {
      const jobs = await rpc<PushJob[]>("claim_interaction_push_jobs", {});
      const outcomes = await Promise.allSettled(jobs.map(async (job) => {
        const result = await send(job).catch((): Outcome => "retry");
        const finished = await rpc<boolean>("finish_interaction_push_job", {
          p_id: job.id,
          p_lease: job.lease_token,
          p_result: result,
          p_registration_token: result === "invalid_registration"
            ? job.registration_token
            : null,
        });
        return finished ? result : "retry";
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
    } catch {
      return new Response(null, { status: 502 });
    }
  };
}
