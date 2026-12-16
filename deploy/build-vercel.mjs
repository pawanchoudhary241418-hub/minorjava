import { cp, mkdir, readdir, rm, copyFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const outputDirectory = path.join(projectRoot, "dist");
const frontendDirectory = path.join(projectRoot, "frontend");
const staticDirectory = path.join(outputDirectory, "frontend");

await rm(outputDirectory, { recursive: true, force: true });
await mkdir(staticDirectory, { recursive: true });
await copyFile(
  path.join(projectRoot, "frontend.html.html"),
  path.join(outputDirectory, "index.html"),
);
await cp(
  path.join(frontendDirectory, "assets"),
  path.join(outputDirectory, "assets"),
  { recursive: true },
);

const frontendFiles = await readdir(frontendDirectory, { withFileTypes: true });
for (const file of frontendFiles) {
  if (file.isFile() && file.name.endsWith(".js")) {
    await copyFile(
      path.join(frontendDirectory, file.name),
      path.join(staticDirectory, file.name),
    );
  }
}
