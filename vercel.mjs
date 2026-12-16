const configuredBackendUrl = process.env.BACKEND_API_URL;

if (!configuredBackendUrl) {
  throw new Error("Set BACKEND_API_URL to the HTTPS origin of the deployed Java API.");
}

const backendUrl = new URL(configuredBackendUrl);
if (
  backendUrl.protocol !== "https:" ||
  backendUrl.username ||
  backendUrl.password ||
  backendUrl.pathname !== "/" ||
  backendUrl.search ||
  backendUrl.hash
) {
  throw new Error("BACKEND_API_URL must be an HTTPS origin without credentials, path, query, or fragment.");
}

export const config = {
  framework: null,
  buildCommand: "npm run build:vercel",
  outputDirectory: "dist",
  rewrites: [
    {
      source: "/api/v1/(.*)",
      destination: `${backendUrl.origin}/api/v1/$1`,
    },
    {
      source: "/frontend.html.html",
      destination: "/index.html",
    },
  ],
};
