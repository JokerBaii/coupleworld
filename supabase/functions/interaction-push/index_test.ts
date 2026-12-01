import { createHash } from "node:crypto";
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
  id: "287a2000-33a1-4566-8c79-a9d596003501",
  event_id: "287a2000-33a1-4566-8c79-a9d596003511",
  lease_token: "287a2000-33a1-4566-8c79-a9d596003512",
  registration_token: "vendor-test-registration",
  kind: "goodnight",
  ttl_seconds: 90,
};

function wake(secret = fixture.INTERACTION_PUSH_SECRET) {
  return new Request("https://worker.example", {
    method: "POST",
    headers: { "x-push-dispatch-secret": secret },
  });
}

Deno.test("generates a vendor request with a stable ID and without private message data", async () => {
  let finish: unknown;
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
      return Promise.resolve(
        Response.json({ result: 0, authToken: "vendor-fixture" }),
      );
    }
    if (url === "https://api-push.vivo.com.cn/message/send") {
      equal(headers.get("authToken"), "vendor-fixture");
      equal(body.requestId, job.id);
      equal(body.regId, job.registration_token);
      equal(body.timeToLive, 90);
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
