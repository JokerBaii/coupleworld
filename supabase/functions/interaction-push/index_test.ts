import { createHash, createHmac } from "node:crypto";
import { deepStrictEqual, equal, ok } from "node:assert/strict";
import { createHandler } from "./handler.ts";

const fixture: Record<string, string> = {
  INTERACTION_PUSH_SECRET: "handler-test-secret",
  SUPABASE_URL: "https://backend.example",
  SUPABASE_SERVICE_ROLE_KEY: "service-fixture",
  VIVO_PUSH_APP_ID: "10004",
  VIVO_PUSH_APP_KEY: "test-key",
  VIVO_PUSH_APP_SECRET: "test-app-secret",
  VIVO_PUSH_TEST_MODE: "1",
};

const job = {
  provider: "vivo",
  id: "287a2000-33a1-4566-8c79-a9d596003501",
  event_id: "287a2000-33a1-4566-8c79-a9d596003511",
  lease_token: "287a2000-33a1-4566-8c79-a9d596003512",
  registration_token: "vendor-test-registration",
  kind: "goodnight",
  ttl_seconds: 90,
};

function wake(
  secret = fixture.INTERACTION_PUSH_SECRET,
  timestamp = String(Math.floor(Date.now() / 1000)),
) {
  return new Request("https://worker.example", {
    method: "POST",
    headers: {
      "x-push-dispatch-timestamp": timestamp,
      "x-push-dispatch-signature": createHmac("sha256", secret)
        .update(`interaction-push:v1:${timestamp}`).digest("hex"),
    },
  });
}

Deno.test("requires a valid, recent scheduler signature before claiming jobs", async () => {
  let claims = 0;
  const handler = createHandler((key) => fixture[key], () => {
    claims++;
    return Promise.resolve(Response.json([]));
  });
  const now = Math.floor(Date.now() / 1000);
  const legacy = new Request("https://worker.example", {
    method: "POST",
    headers: { "x-push-dispatch-secret": fixture.INTERACTION_PUSH_SECRET },
  });
  const tampered = wake();
  tampered.headers.set("x-push-dispatch-timestamp", String(now - 1));
  const malformed = wake();
  malformed.headers.set("x-push-dispatch-signature", "not-hex");

  for (
    const request of [
      legacy,
      tampered,
      malformed,
      wake("wrong-key"),
      wake(undefined, String(now - 65)),
      wake(undefined, String(now + 15)),
    ]
  ) {
    equal((await handler(request)).status, 401);
  }
  equal(claims, 0);
  equal((await handler(wake())).status, 200);
  equal(claims, 1);
});

Deno.test("generates a vendor request with a stable ID and without private message data", async () => {
  let finish: unknown;
  let authenticated = false;
  const handler = createHandler((key) => fixture[key], (input, init) => {
    const url = String(input);
    const body = JSON.parse(String(init?.body));
    const headers = new Headers(init?.headers);
    if (url.endsWith("/claim_interaction_push_jobs")) {
      equal(headers.get("authorization"), "Bearer service-fixture");
      return Promise.resolve(
        Response.json([{ ...job, note: "private content" }]),
      );
    }
    if (url === "https://api-push.vivo.com.cn/message/auth") {
      equal(body.appId, 10004);
      equal(
        body.sign,
        createHash("md5").update(
          `10004test-key${body.timestamp}test-app-secret`,
        ).digest("hex"),
      );
      authenticated = true;
      return Promise.resolve(
        Response.json({ result: 0, authToken: "vendor-fixture" }),
      );
    }
    if (url.endsWith("/confirm_interaction_push_job")) {
      ok(authenticated);
      deepStrictEqual(body, {
        p_id: job.id,
        p_lease: job.lease_token,
        p_registration_token: job.registration_token,
      });
      return Promise.resolve(Response.json(80));
    }
    if (url === "https://api-push.vivo.com.cn/message/send") {
      equal(headers.get("authToken"), "vendor-fixture");
      equal(body.requestId, job.id);
      equal(body.regId, job.registration_token);
      equal(body.timeToLive, 80);
      equal(body.category, "IM");
      equal(body.pushMode, 1);
      equal(body.skipType, 4);
      ok(
        body.skipContent.startsWith(
          `intent://interaction/${job.event_id}#Intent;`,
        ),
      );
      ok(!JSON.stringify(body).includes("private content"));
      return Promise.resolve(Response.json({ result: 0 }));
    }
    if (url.endsWith("/finish_interaction_push_job")) {
      finish = body;
      return Promise.resolve(Response.json(true));
    }
    throw new Error("Unexpected request");
  });
  equal((await handler(wake("invalid-secret"))).status, 401);
  deepStrictEqual(await (await handler(wake())).json(), {
    claimed: 1,
    accepted: 1,
    failed: 0,
  });
  deepStrictEqual(finish, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "sent",
    p_registration_token: null,
  });
});

Deno.test("preserves unconfigured jobs and safely handles temporary and invalid-token responses", async () => {
  const unavailable = createHandler(
    (key) => ({ ...fixture, VIVO_PUSH_APP_SECRET: undefined })[key],
    () => {
      throw new Error("Unconfigured handler should not claim jobs");
    },
  );
  equal((await unavailable(wake())).status, 503);

  const outcomes: unknown[] = [];
  let authCount = 0;
  const handler = createHandler((key) => fixture[key], (input, init) => {
    const url = String(input);
    if (url.endsWith("/claim_interaction_push_jobs")) {
      return Promise.resolve(
        Response.json([job, {
          ...job,
          id: "second-fixture-id",
          registration_token: "invalid-registration",
        }]),
      );
    }
    if (url.endsWith("/message/auth")) {
      authCount++;
      return Promise.resolve(
        Response.json({ result: 0, authToken: "vendor-fixture" }),
      );
    }
    const body = JSON.parse(String(init?.body));
    if (url.endsWith("/confirm_interaction_push_job")) {
      return Promise.resolve(Response.json(80));
    }
    if (url.endsWith("/message/send")) {
      return Promise.resolve(
        body.regId === "invalid-registration"
          ? Response.json({ result: 10302 })
          : new Response(null, { status: 503 }),
      );
    }
    if (url.endsWith("/finish_interaction_push_job")) {
      outcomes.push([body.p_result, body.p_registration_token]);
      return Promise.resolve(Response.json(true));
    }
    throw new Error("Unexpected request");
  });
  deepStrictEqual(await (await handler(wake())).json(), {
    claimed: 2,
    accepted: 0,
    failed: 0,
  });
  equal(authCount, 1);
  deepStrictEqual(outcomes.sort(), [[
    "invalid_registration",
    "invalid-registration",
  ], ["retry", null]]);
});

Deno.test("uses the managed opaque secret only as an API key", async () => {
  const keys: Record<string, string> = {
    ...fixture,
    SUPABASE_SECRET_KEYS: JSON.stringify({
      default: "sb_secret_local_fixture",
    }),
  };
  const handler = createHandler((key) => keys[key], (input, init) => {
    equal(
      String(input),
      "https://backend.example/rest/v1/rpc/claim_interaction_push_jobs",
    );
    const headers = new Headers(init?.headers);
    equal(headers.get("apikey"), "sb_secret_local_fixture");
    equal(headers.get("authorization"), null);
    return Promise.resolve(Response.json([]));
  });
  equal((await handler(wake())).status, 200);
});

Deno.test("a stalled route check times out and leaves the job eligible for retry", async () => {
  const logs: unknown[] = [];
  const urlPrefix = "https://backend.example/rest/v1/rpc/";
  let finish: unknown;
  const handler = createHandler((key) => fixture[key], (input, init) => {
    const url = String(input);
    if (url === urlPrefix + "claim_interaction_push_jobs") {
      return Promise.resolve(Response.json([job]));
    }
    if (url.endsWith("/message/auth")) {
      return Promise.resolve(
        Response.json({ result: 0, authToken: "vendor-fixture" }),
      );
    }
    if (url === urlPrefix + "confirm_interaction_push_job") {
      const signal = init?.signal;
      ok(signal);
      const body = new ReadableStream({
        start(controller) {
          signal.addEventListener(
            "abort",
            () => controller.error(signal.reason),
            { once: true },
          );
        },
      });
      return Promise.resolve(new Response(body));
    }
    if (url === urlPrefix + "finish_interaction_push_job") {
      finish = JSON.parse(String(init?.body));
      return Promise.resolve(Response.json(true));
    }
    throw new Error("Unexpected vendor send");
  }, (failure) => logs.push(failure));

  deepStrictEqual(await (await handler(wake())).json(), {
    claimed: 1,
    accepted: 0,
    failed: 0,
  });
  deepStrictEqual(finish, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "retry",
    p_registration_token: null,
  });
  deepStrictEqual(logs, [{
    event: "interaction_push_failure",
    stage: "confirm_route",
    provider: "vivo",
    reason: "request_timeout",
  }]);
});

Deno.test("reports delivery failures by stage without logging remote text or identifiers", async () => {
  const logs: unknown[] = [];
  let scenario = "claim";
  let vendorCalls = 0;
  const sensitive = "private-remote-response";
  const handler = createHandler((key) => fixture[key], (input) => {
    const url = String(input);
    if (url.endsWith("/claim_interaction_push_jobs")) {
      return Promise.resolve(
        scenario === "claim"
          ? new Response(sensitive, { status: 502 })
          : Response.json([job]),
      );
    }
    if (url.endsWith("/message/auth")) {
      return Promise.resolve(
        scenario === "auth"
          ? Response.json({ result: 901, desc: sensitive })
          : Response.json({ result: 0, authToken: sensitive }),
      );
    }
    if (url.endsWith("/confirm_interaction_push_job")) {
      if (scenario === "confirm") return Promise.reject(new Error(sensitive));
      return Promise.resolve(
        Response.json(scenario === "invalid_lifetime" ? 0 : 70),
      );
    }
    if (url.endsWith("/message/send")) {
      vendorCalls++;
      return Promise.resolve(
        Response.json({
          result: scenario === "send" ? 950 : 0,
          desc: sensitive,
        }),
      );
    }
    if (url.endsWith("/finish_interaction_push_job")) {
      return Promise.resolve(
        scenario === "finish"
          ? new Response(sensitive, { status: 503 })
          : Response.json(scenario !== "revoked"),
      );
    }
    throw new Error("Unexpected request");
  }, (failure) => logs.push(failure));

  equal((await handler(wake())).status, 502);
  for (
    scenario of [
      "auth",
      "confirm",
      "invalid_lifetime",
      "send",
      "finish",
      "revoked",
    ]
  ) {
    const result = await (await handler(wake())).json();
    equal(result.accepted, 0);
    equal(result.failed, scenario === "finish" ? 1 : 0);
  }
  equal(vendorCalls, 3);
  deepStrictEqual(logs, [
    {
      event: "interaction_push_failure",
      stage: "claim",
      reason: "request_failed",
      http_status: 502,
    },
    {
      event: "interaction_push_failure",
      stage: "vendor_auth",
      reason: "vendor_rejected",
      provider: "vivo",
      vendor_code: 901,
    },
    {
      event: "interaction_push_failure",
      stage: "confirm_route",
      reason: "request_failed",
      provider: "vivo",
    },
    {
      event: "interaction_push_failure",
      stage: "confirm_route",
      reason: "request_failed",
      provider: "vivo",
    },
    {
      event: "interaction_push_failure",
      stage: "vendor_send",
      reason: "vendor_rejected",
      provider: "vivo",
      vendor_code: 950,
    },
    {
      event: "interaction_push_failure",
      stage: "finish",
      reason: "request_failed",
      provider: "vivo",
      http_status: 503,
    },
    {
      event: "interaction_push_failure",
      stage: "finish",
      reason: "lease_revoked_after_send",
      provider: "vivo",
    },
  ]);
});

Deno.test("dispatches only Xiaomi jobs when only Xiaomi is configured", async () => {
  const keys: Record<string, string> = {
    ...fixture,
    MIPUSH_APP_SECRET: "mipush-fixture",
    MIPUSH_CHANNEL_ID: "123",
    MIPUSH_TEMPLATE_ID: "456",
    MIPUSH_TEMPLATE_KIND_VARIABLE: "interaction",
  };
  delete keys.VIVO_PUSH_APP_SECRET;
  const xiaomiJob = {
    ...job,
    provider: "xiaomi",
    private_note: "not for the lock screen",
  };
  let finished: unknown;
  let nextCode = 0;
  let confirmedTtl: number | null = 80;
  let vendorCalls = 0;
  let firstKey: string | null = null;
  const handler = createHandler((key) => keys[key], (input, init) => {
    const url = String(input);
    if (url.endsWith("/claim_interaction_push_jobs")) {
      deepStrictEqual(JSON.parse(String(init?.body)), {
        p_providers: ["xiaomi"],
      });
      return Promise.resolve(Response.json([xiaomiJob]));
    }
    if (url.endsWith("/confirm_interaction_push_job")) {
      return Promise.resolve(Response.json(confirmedTtl));
    }
    if (url === "https://api.xmpush.xiaomi.com/v3/message/regid") {
      vendorCalls++;
      const headers = new Headers(init?.headers);
      equal(headers.get("authorization"), "key=mipush-fixture");
      const form = new URLSearchParams(String(init?.body));
      equal(form.get("restricted_package_name"), "com.coupleworld.app");
      equal(form.get("registration_id"), job.registration_token);
      equal(form.get("time_to_live"), "80000");
      equal(form.get("extra.channel_id"), "123");
      equal(form.get("extra.template_id"), "456");
      deepStrictEqual(JSON.parse(form.get("extra.template_param")!), {
        interaction: "TA 向你说了晚安",
      });
      equal(form.get("extra.notify_effect"), "2");
      ok(form.get("extra.intent_uri")?.includes(`interaction/${job.event_id}`));
      ok(!form.has("payload"));
      ok(
        !decodeURIComponent(form.toString()).includes(
          "not for the lock screen",
        ),
      );
      const currentKey = form.get("extra.jobkey");
      ok(/^[a-f0-9]{20}$/.test(currentKey ?? ""));
      if (firstKey === null) firstKey = currentKey;
      else equal(currentKey, firstKey);
      return Promise.resolve(
        Response.json({
          code: nextCode,
          result: nextCode === 0 ? "ok" : "error",
        }),
      );
    }
    if (url.endsWith("/finish_interaction_push_job")) {
      finished = JSON.parse(String(init?.body));
      return Promise.resolve(Response.json(true));
    }
    throw new Error("Unexpected request");
  });
  equal((await (await handler(wake())).json()).accepted, 1);
  deepStrictEqual(finished, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "sent",
    p_registration_token: null,
  });
  nextCode = 65003;
  await handler(wake());
  deepStrictEqual(finished, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "retry",
    p_registration_token: null,
  });
  nextCode = 66007;
  await handler(wake());
  deepStrictEqual(finished, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "invalid_registration",
    p_registration_token: job.registration_token,
  });
  confirmedTtl = null;
  equal((await (await handler(wake())).json()).accepted, 0);
  equal(vendorCalls, 3);
  deepStrictEqual(finished, {
    p_id: job.id,
    p_lease: job.lease_token,
    p_result: "retry",
    p_registration_token: null,
  });
});
