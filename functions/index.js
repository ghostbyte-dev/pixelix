// Entry point for running the proxy as a standalone Cloudflare Worker.
// Cloudflare Pages ignores this file and uses _middleware.js directly.
import { onRequest } from "./_middleware.js";

export default {
    fetch(request, env) {
        return onRequest({
            request,
            env,
            next: () => new Response("Pixelix proxy is running"),
        });
    },
};
