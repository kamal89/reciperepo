// Builds www/, the copy of the web app that goes inside the Android app.
// The website itself needs no build: GitHub Pages serves the repo root as-is.
//
// The only difference: firebase-store.js loads the Firebase SDK from gstatic.com
// on the web. Here those imports are bundled from the npm "firebase" package, so
// the app opens with no connection (there is no service worker inside the app).
import { build } from "esbuild";
import { cp, mkdir, readFile, rm } from "node:fs/promises";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("..", import.meta.url));
const out = root + "www/";

// The website and the app must run the same Firebase SDK against the same data.
const store = await readFile(root + "firebase-store.js", "utf8");
const webVersions = [...new Set([...store.matchAll(/firebasejs\/([\d.]+)\//g)].map((m) => m[1]))];
const npmVersion = JSON.parse(await readFile(root + "node_modules/firebase/package.json", "utf8")).version;
if (webVersions.length !== 1 || webVersions[0] !== npmVersion) {
  console.error(`Firebase versions differ: firebase-store.js loads ${webVersions.join(", ")} from gstatic, ` +
    `but npm has ${npmVersion}. Make them match (package.json "firebase" is pinned to an exact version).`);
  process.exit(1);
}

await rm(out, { recursive: true, force: true });
await mkdir(out, { recursive: true });
for (const f of ["index.html", "manifest.webmanifest", "icons"]) {
  await cp(root + f, out + f, { recursive: true });
}

// https://www.gstatic.com/firebasejs/<version>/firebase-auth.js -> firebase/auth
const gstaticToNpm = {
  name: "gstatic-to-npm",
  setup(b) {
    b.onResolve({ filter: /^https:\/\/www\.gstatic\.com\/firebasejs\// }, async (args) => {
      const mod = args.path.match(/firebase-([a-z-]+)\.js$/)[1];
      return b.resolve("firebase/" + mod, { kind: args.kind, resolveDir: root });
    });
  },
};

await build({
  entryPoints: [root + "firebase-store.js"],
  outfile: out + "firebase-store.js",
  bundle: true,
  format: "esm",
  platform: "browser",
  target: "es2020",
  minify: true,
  plugins: [gstaticToNpm],
  logLevel: "warning",
});

console.log("Built www/ for the Android app.");
