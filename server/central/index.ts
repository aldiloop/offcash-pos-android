import { createHandler } from "./edge.mjs";
const handler = createHandler({
  url: Deno.env.get("SUPABASE_URL"),
  serviceKey: Deno.env.get("SUPABASE_SERVICE_ROLE_KEY"),
  publicLicenseKey: "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEeeLGl0VywSGK0YzEdhyr63LJY1yYgIyjytINF7WERZbAac+OuU6/Awdkl51dqff/2p6BS7fCGLw5P7GwD1nWcA==",
});
Deno.serve(handler);
